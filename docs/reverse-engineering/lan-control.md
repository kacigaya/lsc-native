# LSC Smart Connect — LAN TCP control protocol

OBSERVED = in decompiled code/native binary; VERIFIED = confirmed by executing the native crypto in a JNI lab; INFERRED = combined from public Tuya protocol knowledge where the app evidence is consistent but not byte-exact.

## 1. Transport and connection setup

- TCP port **6668** (`dbppbbp.qpppdqb = 6668`, com/thingclips/sdk/hardware/dbppbbp.java).
- Connect: `com/thingclips/smart/android/hardware/service/DevTransferService.java` (~line 1595):
```java
int r = checkHgwVersion(hgwBean.version, 3.5f)
    ? ThingNetworkInterface.connectDeviceWithKey(gwId, str, ProtocolVersion.LAN_PROTOCOL_VERSION_3_5, j)
    : ThingNetworkInterface.connectDeviceWithKey(gwId, str, j);
if (checkConnectResult(hgwBean, r)) {
    L.i(TAG, "start swap rand key ");
    ThingNetworkInterface.startSwapKey(gwId, str);
}
```
  - `str` = the device **localKey**. For < 3.5 firmware the default overload is used.
- **Session/handshake**: after a successful TCP connect the app calls `startSwapKey(gwId, localKey)` ("swap rand key") — a random session-key exchange over the established channel (native `startSwapKey` JNI + `"GetSessionKey"` / `"startSwapKey"` strings in libnetwork-android.so). Details of the swap messages not extracted (see UNKNOWNs). There is no challenge/response gate before commands otherwise: `sendCMD(ip, port, cmd, seq, len)` / `sendBytes(data, len, cmd, ip, timeout)` send immediately after connect.
- Version selection: `ProtocolVersion` enum (com/thingclips/smart/android/device/ThingNetworkInterface.java): `DEFAULT(4), LAN_PROTOCOL_VERSION_3_2(2), 3_3(3), 3_4(4)/BEFORE_3_5(4), 3_5(5), 3_5_1(6)`.
- Firmware version strings checked via `ThingUtil.checkPvVersion(hgwBean.getVersion(), 3.5f)` (e.g. com/thingclips/smart/config/ThingWiredConfig.java:189-195).
- Online check: `checkOnline(ip)`; per-device close: `closeDevice(devId)`; global: `closeAllConnection()`.

## 2. Frame header — classic versions (3.1 – 3.4)

Java model `com/thingclips/smart/android/hardware/bean/ThingFrame.java` (OBSERVED):
```java
public static final int footer = 43605;  // 0xAA55
public static final int header = 21930;  // 0x55AA
public int code; public int crc32; public byte[] data; public int length; public int seq; public int type;
```

Native decoder (libnetwork-android.so @ 0x188900-0x188a20, OBSERVED in disassembly):
1. reads 2-byte prefix, accepts `0x55AA` (a second parser @0x189634 also accepts 4-byte prefixes `00 00 55 AA` / `00 00 66 99`);
2. then five **4-byte big-endian** fields: `version` (compared against the expected version), `seq`, `cmd`, `length`, `code` (retCode);
3. payload size = `length − 40`; `length == 40` ⇔ empty payload (heartbeat) — `sub w27, w8, #0x24; cmp w27, #0x4` branch;
4. payload, then 4-byte CRC (lib imports `crc32` from libz → zlib CRC-32), then `0xAA55` suffix ("footer check failed" string in lib).

Combined layout (classic versions) — OBSERVED fields, INFERRED byte-for-byte assembly:

```
55 AA                 2   prefix
vv vv vv vv           4   protocol version (BE; 0x00000000 for 3.1/3.2, "3.3"→0x33 for 3.3, 0x34 for 3.4)
ss ss ss ss           4   sequence number (BE)
cc cc cc cc           4   command id (BE)
ll ll ll ll           4   length (BE)
<payload>             N   (see §3; length counts code+random+data+crc = N+40)
crc32                 4   CRC-32 of everything from version through payload (BE)
AA 55                 2   suffix
```
For ≥3.3 the payload begins with a 4-byte return-code field, and (3.4+) a 32-byte random prefix is included before the ciphertext — that composition is INFERRED from the `length − 40` arithmetic (4 + 32 + 4 = 40).

## 3. Payload encryption per version

| Version | Framing | Payload crypto | Key |
|---|---|---|---|
| 3.1 / 3.2 | `00 00 55 AA` + seq + cmd + len + data + crc + `00 00 AA 55` (INFERRED classic) | AES-128-ECB, PKCS#7, or plaintext depending on `encrypt` flag | localKey |
| 3.3 | 0x55AA layout, version field `0x33` | **AES-128-ECB, PKCS#7** of the JSON payload (`ThingNetworkApi.encryptAesData(json, key)`; caller: `ThingBroadConfig.java:220` `encryptAesData(jSONString, null)` for pv ≥ 3.3 < 3.5) | localKey (16 chars) |
| 3.4 / BEFORE_3_5 | 0x55AA layout, version `0x34` | AES (GCM-class; see strings) with 32-byte random prefix | localKey |
| 3.5 / 3.5.1 | **`00 00 66 99`** frame, see §4 | **AES-128-GCM** (VERIFIED) | hex-decode(initKey.substring(0,32)) or session key |

Evidence for the crypto column:
- VERIFIED in lab: `encryptAesData(String, String)` = AES-128-ECB PKCS#7 with the 16-char key; `parseAesData(data, key)` is the exact inverse (round-trip verified). `ppqqqpb.java:1077`: responses are decrypted with `ThingNetworkApi.parseAesData(hResponse.getDataBinary(), this.bpbbqdb.getLocalKey(hResponse.getDevId()))` — **the localKey is the response decryption key**.
- VERIFIED: `encryptGcmData(version, cmd, data, key)` returns null for version args 2/3/4 (native `cmp w26, #0x5`), i.e. 3.2/3.3/3.4 payload encryption does NOT use the GCM path — it uses the AES-ECB path.
- Native strings in libnetwork-android.so: `"[TCP] ChaCha20 encrypt failed, error=%d"`, `"[TCP] AES-GCM encrypt failed, error=%d"`, `"Expanded 16-byte key to 32-byte for ChaCha20"`, `"Using 32-byte key directly for ChaCha20"` — both AES-GCM and ChaCha20-Poly1305 exist; AES-GCM is the verified 3.5 LAN cipher, ChaCha20-Poly1305 is used by the stream/IPC channel.
- `encryptAesData(json, null)` works with an internal fallback key (not the security-content key — tested; UNKNOWN which).

## 4. Frame layout — versions 3.5 / 3.5.1 (VERIFIED end-to-end)

Produced by native `encryptGcmData(int version, int cmd, byte[] data, String key)` (JNI) → `ThingFrameV3_5` builder (libnetwork-android.so @0x1a0674). Verified by decrypting lab output with AES-128-GCM (AAD = bytes [4:18]):

```
00 00 66 99    4   prefix
xx xx          2   flags/reserved (0x0000 in lab captures)
ss ss ss ss    4   sequence number, BE (global counter, starts at 1; "frame seq: %d" log)
cc cc cc cc    4   command id, BE
ll ll ll ll    4   length, BE = 12 + plaintext_len + 16
<nonce>        12  random nonce
<ciphertext>   N   AES-128-GCM ciphertext (N = plaintext_len; GCM is a stream cipher)
<tag>          16  GCM tag
00 00 99 66    4   suffix
```
- **AAD = the 14 bytes at offset [4:18]** (flags+seq+cmd+len) — the builder writes `obj[57]`, `obj[56]`, then `rev32(seq)`, `rev32(cmd)`, `rev32(len)` into the AAD buffer (disasm 0x1a0848-0x1a0874), and the same bytes appear in the wire header.
- **Key = hex-decode(keyString.substring(0, 32))** → 16 raw bytes. Verified: key string `"0123456789abcdef0123456789abcdef"` → key bytes `01 23 45 67 89 ab cd ef 01 23 45 67 89 ab cd ef`, frame decrypts to the original JSON.
- Java caller for the AP/SL flows: `ThingApSLConfig.java:786-791` `String strSubstring = str.substring(0, 32);` → `encryptGcmData(LAN_PROTOCOL_VERSION_3_5, type, json, strSubstring)`.
- The builder copies at most 16 bytes of the key string (disasm `cmp w22, #0x10; csel …; __memcpy_chk(dst, key, min(len,16), 16)`) after hex-decoding, and calls the mbedTLS cipher framework with `keybits = 128`.
- Sequence numbers come from a global counter (disasm 0x23a028: `ldr w8, [x9,#1440]; add w28, w8,#1; str w28, [x9,#1440]`).
- No CRC in v3.5 (integrity = GCM tag).

## 5. Command IDs (business types)

Full table OBSERVED in `com/thingclips/smart/interior/enums/FrameTypeEnum.java` and (identical values) `com/thingclips/sdk/hardware/enums/FrameTypeEnum.java`:

| Command | ID | Command | ID |
|---|---|---|---|
| AP_CONFIG | 1 | LAN_REQUEST_DEVICE_TYPE | 22 |
| ACTIVE | 2 | LAN_REQUEST_SCHEMA_TYPE | 23 |
| BIND | 3 | LAN_REQUEST_SCHOOL_TIME_TYPE | 24 |
| RENAME_GW | 4 | LAN_OTA_BEGIN | 26 |
| RENAME_DEVICE | 5 | LAN_OTA_SEND | 27 |
| UNBIND | 6 | LAN_OTA_SEND_OVER | 28 |
| **CONTROL** | **7** | LAN_REQUEST_ACTIVE_TYPE | 29 |
| **STATUS** | **8** | LAN_QUERY_WIFI_LIST | 30 |
| **HEART_BEAT** | **9** | AP_CONFIG_4G_GATEWAY | 31 |
| **DP_QUERY** | **10** | IPC_LAN_302 | 32 |
| QUERY_WIFI | 11 | IPC_LAN_LOCAL_CONFIG | 33 |
| TOKEN_BIND | 12 | IPC_LAN_LOCAL_CONFIG_WIFI | 34 |
| CONTROL_NEW | 13 | **AP_CONFIG_SEND_SECURITY_INFO** | **36** |
| ENABLE_WIFI | 14 | **APP_SEND_BROADCAST** | **37** |
| DP_QUERY_NEW | 16 | FRM_LAN_EXT_STREAM | 64 |
| SCENE_EXECUTE | 17 | LAN_AP_ROUTER_TYPE | 66 |
| DP_QUERY_GENERAL | 18 | LAN_SUB_DEV_STAUS_REQUEST | 224 |
| SCENE_EXECUTE_NEW | 19 | LAN_SUB_DEV_STAUS | 225 |
| **AP_CONFIG_NEW** | **20** | LAN_REQUEST_SCENE_RULES | 226 |
| **AP_CONFIG_ACK** | **21** | LAN_GW_RESET | 227 |
| LAN_SUB_DEV_RESET | 228 | LAN_CHECK_SUB_DEV_UPDATE | 229 |
| LAN_REQUEST_DEV_UPDATE | 230 | LAN_DOWNLOAD_OTA_PACKAGE | 231 |
| LAN_OTA_PROGRESS_CHANGED | 232 | LAN_DEV_VERSION_REPORT | 233 |
| LAN_GW_ACTIVE | 240 | LAN_SUB_DEV_REQUEST | 241 |
| LAN_DELETE_SUB_DEV | 242 | LAN_REPORT_SUB_DEV | 243 |
| LAN_SCENE | 244 | LAN_PUBLISH_CLOUD_CONFIG | 245 |
| LAN_PUBLISH_APP_CONFIG | 246 | LAN_EXPORT_APP_CONFIG | 247 |
| LAN_PUBLISH_SCENE_PANEL | 248 | LAN_REMOVE_GW | 249 |
| LAN_CHECK_GW_UPDATE | 250 | LAN_GW_UPDATE | 251 |
| LAN_SET_GW_CHANNEL | 252 | LAN_GET_GW_CHANNEL | 253 |
| LAN_REQUEST_GW_LOG | 254 | | |

Control/status/query use CONTROL(7)/CONTROL_NEW(13), STATUS(8), DP_QUERY(10)/DP_QUERY_NEW(16)/DP_QUERY_GENERAL(18). (`FrameTypeEnum.java:212-215` etc.)

## 6. Heartbeat

OBSERVED (`DevTransferService.java:3122-3123`):
```java
ThingNetworkInterface.setHeartBeatInterval(10);        // seconds
ThingNetworkInterface.setHeartBeatResponseTimeout(10000); // ms
```
- Command 9 (HEART_BEAT), **empty payload** (v3.5 heartbeat frame = len 40/`00 00 66 99` minimal frame; classic decoder treats `length == 40` as empty heartbeat, see §2).
- Native: `start heartbeat timer|interval:%dms`, `stop heartbeat timer`, `heartbeat try count: %d`, `WAIT_HB_SEND_TIMEOUT`, `HB_SEND_OVER` (strings). Reconnect on missed responses.

## 7. JSON payload formats (control / status / query)

- Control: `{"devId":"<id>","dps":{"<dpId>":<value>},"t":<unix sec>,"uid":...}` — INFERRED standard Tuya shape; the app builds these JSONs in the plugin layer (obfuscated), the wire examples were not captured (TCP lab blocked by native singletons).
- Query: DP_QUERY(10) sends `{"gwId":"<id>","devId":"<id>"}` (classic) — INFERRED; DP_QUERY_NEW(16) adds `{"t":...}` — INFERRED.
- OBSERVED fragments:
  - `dbqbbpb.java:1018-1031` builds `{"reqType":"...","data":{"install_codes":[...],"type":..,"time":..,"all_num":..}}` for sub-device activation over the same channel (`bqpdqdp.pdqppqb(devId, pv, localKey, json, ...)`).
  - `ppqqqpb.java:4268-4276` reports LAN messages as `{"devId":..., "type":4, "time":..., "readModels":[{"type":cmd,"code":retCode,"index":seq,"lpv":version}]}`.
- Send APIs: `bqpdqdp.bdpdqbp(devId, pv, localKey, json, SandO, 64/200, callback)` (com/thingclips/sdk/hardware/bqpdqdp.java:44,157,565) — LAN command send with retry window; native `sendCMD(String ip, int port, int cmd, int seq, int len)` and `sendBytes(byte[], len, cmd, ip, timeout)`.

## 8. UNKNOWNs

- Exact wire bytes for 3.1–3.4 control frames (constants OBSERVED, exact `length`-field composition INFERRED: 4-byte code + 32-byte random + ciphertext + 4-byte CRC for ≥3.4).
- `startSwapKey` message format (session-key negotiation contents) — native only.
- Which of AES-GCM vs ChaCha20-Poly1305 is selected for 3.4 vs 3.5.1 (both present in native; AES-GCM verified for the v3.5/v3.5.1 GCM JNI).
- The JSON for DP_QUERY/CONTROL on the wire (obfuscated caller layer).
- Fallback key used by `encryptAesData(json, null)`.
- Whether the 0x6699-framed TCP stream (v3.5) wraps every command or only config/stream ones (builder reused for both; AP-config UDP verified uses it).
