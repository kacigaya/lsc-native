# LSC Smart Connect 2.0.7 — vendor account API and the t_s.bmp signing key

Scope: the one-time device export used by the app's account import screen and
by `tools/export_devices.py`. Apart from this deliberate flow the app performs
no non-LAN network access.

## Transport and request format

- Endpoint: `POST https://a1.tuyaeu.com/api.json` (EU default region), body is
  `application/x-www-form-urlencoded`.
- Business data travels only in the `postData` form field: with `et=3`,
  `cp=gzip` it is `base64(nonce(12) || AES-128-GCM(ciphertext))` of the JSON
  payload.
- Per-request AES key: ASCII of
  `HMAC_SHA256(key=requestId, msg=G [+ "_" + ecode]).hex()[0:16]`.
- Global key material:
  `G = package + "_" + colonHex(certSha256) + "_" + bmpKey + "_" + appSecret`
  where `bmpKey` is the key hidden in the `t_s.bmp` asset (extraction below).
- Signature: whitelisted parameters are sorted and joined as `key=value` with
  `||`; `postData` is replaced by `swap(MD5(postDataHex))` where
  `swap = d[8:16] + d[0:8] + d[24:32] + d[16:24]`; then
  `sign = HMAC_SHA256(SHA256(G), canonical).hex()` (64 lowercase hex chars).
- `chKey = HMAC_SHA256(appId, package + "_" + colonHex(certSha256)).hex()[8:16]`.
- Form fields: `a`, `v`, `clientId` (= appId), `os=Android`, `appVersion`,
  `channel`, `osSystem`, `sdkVersion`, `deviceCoreVersion`, `platform`,
  `timeZoneId`, `cp=gzip`, `et=3`, `lang`, `ttid`, `requestId`, `deviceId`,
  `time`, `postData`, `chKey`, `sid` (authorized calls), `sign`.
- Headers: `User-Agent: Thing-UA=APP/Android/<appVersion>/SDK/<sdkVersion>`,
  `Connection: keep-alive`, `x-client-trace-id: <requestId>`.

Sources: `ThingApiParams.getRequestBody`/`initUrlParams`
(`ThingApiParams.java:1457-2106`), `ThingApiSignManager.generateSignatureSdk`
(`ThingApiSignManager.java:74-87,416,445`), native HMAC-SHA256 in
`libthing_security.so` (JNI `doCommandNative`, command 1), region table in the
`thing_domains_v1` asset.

## LSC Smart Connect profile (verified live)

| Constant | Value | Source |
|---|---|---|
| app_id / clientId | `ufhnhpkh9np8t3rs9qda` | `BuildConfig.THING_SMART_APPKEY` |
| app_secret | `4c93vt3cm87a4wdgwas8hgvnhcdtt8xy` | `BuildConfig.THING_SMART_SECRET` |
| package | `com.lscsmartconnection.smart` | `BuildConfig.APPLICATION_ID` |
| certSha256 | `28:23:66:B3:FD:B7:55:81:63:B8:FD:71:02:DA:3F:3E:F4:8D:E9:BC:66:06:93:FB:19:C7:8B:CF:5D:1A:3B:26` | APK signing certificate; cross-checked against the `tecrkcehc` asset |
| bmpKey (app_key) | `qmcy7pp5kafkdgq8cp3n45eqcrpwu5ng` | extracted from `assets/t_s.bmp` (below) |
| app_version | `2.0.7` | `BuildConfig.VERSION_NAME` |
| ttid | `sdk_international@ufhnhpkh9np8t3rs9qda` | `AppInitializer.g`, `UMENG_CHANNEL=international` |
| channel | `oem` | `ThingSmartNetWork.CHANNEL_OEM` |
| et | `3` | modern build (`SECURITY_OPEN=true`) |

## Actions

- `thing.m.user.username.token.get` v2.0 — unauthenticated pre-login token with
  RSA public key and exponent. **Verified live**: a request signed with the
  profile above returns a valid encrypted envelope, proving endpoint, sign
  derivation, chKey, and the postData encryption for this app.
- `thing.m.user.email.password.login` v3.0 — fields `countryCode`, `email`,
  `passwd` (= RSA/PKCS1v15 of the MD5 hex of the password, using the token's
  public key), `options` = `{"group":1,"mfaCode":""}`, `token`, `ifencrypt=1`
  (`LoginBusiness.java:659-717`, `ThingDefaultPasswordApi.java:602-610`).
- `thing.m.user.mobile.passwd.login` v4.0 — phone-number variant.
- `m.life.home.space.list` — home list (extract `gid` values).
- `m.life.my.group.device.list` v2.2 — device list per `gid` including
  `localKey` (walk used by the `tuya-mobile` package).
- `m.life.location.get` v3.4 — home detail; `deviceRespBeen[]` carries
  `devId`, `localKey`, `name`, `productId` per device (the walk the vendor app
  itself uses; `o00O0O.java:44,320-324`, `ThingListDataBean.java:19`).
  The export script uses this as fallback walk.
- Session: `sid` and `ecode` from the login result; `sid` is carried in the
  body of authorized calls and `ecode` feeds the per-request key derivation.

## t_s.bmp key extraction

`read_keys_from_content(appId, char*** outKeys, int* outCount, bmpContent)` in
`libthing_security_algorithm.so` (`0x4a4c`) reads the key hidden in the BMP:

1. Validate the BMP (24/32-bit, uncompressed, size window).
2. `pos = (abs(javaStringHash(appId)) % pixelLen) >> 1` over the pixel data.
3. `pixels[pos]` is a marker (0/1/2; for this asset it is 1, selecting the
   encoded variant at `0x536c`).
4. `pixels[pos+1]` = number of keys, `pixels[pos+2]` = length units.
5. Walk the image with a cursor seeded by
   `(u32be(pixels @ pos+3) ^ pos) % pixelLen`, reseeded after each unit as
   `(u32be(pixels @ cursor) ^ unitStartCursor) % pixelLen`, reading
   length-prefixed, hex-encoded fragments (reader at `0x5f14`, `"%02x"`).
6. The fragments are merged by a rational-interpolation routine over
   LibTomMath (combiner at `0x6594`) into the final key strings.

Reproduction on an aarch64 Linux host (this project's verification setup):

1. Copy `libthing_security_algorithm.so` (arm64-v8a from the XAPK).
2. `patchelf --clear-symbol-version` every `@LIBC` import; `--replace-needed
   libc.so libc.so.6`, likewise `libm.so → libm.so.6`, `libdl.so → libdl.so.2`.
3. Zero the `DT_VERSYM`, `DT_VERNEED`, `DT_VERNEEDNUM` entries in `.dynamic`.
4. Build a two-symbol shim (`__strlen_chk`, `__strchr_chk`) as `LD_PRELOAD`.
5. Call the export via ctypes:
   `read_keys_from_content(b"ufhnhpkh9np8t3rs9qda", &keys, &count, bmpBytes)`.
6. The call returns one 64-hex-char value, whose ASCII decoding is the 32-char
   key `qmcy7pp5kafkdgq8cp3n45eqcrpwu5ng`.

The vendor app passes the same seed: the JNI init
(`doCommandNative(ctx, 0, appSecret, appId, …)`) feeds `appId` =
`THING_SMART_APPKEY` into `read_keys_from_content`.

## Verification status

- Verified live: token request accepted with this profile (sign, chKey, AES-GCM
  postData, endpoint, region).
- Verified live: the extracted bmpKey is the only unknown in `G`; the accepted
  signature confirms it end to end.
- Not exercised here: a full account login and device walk with real
  credentials (no test account exists on this host). The login and both device
  walks implement the same actions and request shapes the vendor app uses.

## Privacy

The account import is the single deliberate cloud contact in this app: it
calls `https://a1.tuyaeu.com/api.json` (see `core/export/`), with credentials
the user types into the import screen, and only after the user presses the
sign-in button. The email is kept in memory for the flow; the password is used
once and cleared from the screen state after the request completes. Neither is
written to storage. Only the returned device keys are stored, wrapped by the
Android Keystore. `PrivacyGuardTest` fails the build if any other outbound URL
appears in app or core source. `tools/export_devices.py` performs the same
export on a computer instead.
