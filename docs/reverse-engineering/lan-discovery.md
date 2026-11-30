# LSC Smart Connect — LAN discovery protocol (UDP)

All protocol claims below are OBSERVED in the vendor app's decompiled code or verified by running the app's native `libnetwork-android.so` in a JNI lab on this host, unless marked INFERRED. Lab notes: `/tmp/nativelab`, crypto verification scripts `/tmp/nativelab/crypto*.py`.

## 1. Ports

From `analysis/jadx-src/sources/com/thingclips/sdk/hardware/dbppbbp.java`:

| Constant | Value | Meaning (evidence) |
|---|---|---|
| `bdpdqbp` | 6666 | UDP, legacy plaintext discovery broadcast (listen + device announcements) |
| `pdqppqb` | 6667 | UDP, AES-encrypted discovery broadcast |
| `qpppdqb` | 6668 | TCP, device control channel |
| `pppbppp` | 6669 | UDP, AP-config ACK broadcast — `ThingAPConfig.java:6103` |
| `qddqppb` | 6670 | defined but no usage found — UNKNOWN (see §7) |
| `bppdpdq` / `pbbppqb` | 7000 | UDP, new-generation discovery + AP-config traffic |

```java
// dbppbbp.java (verbatim)
public static final int bdpdqbp = 6666;
public static final int pdqppqb = 6667;
public static final int qpppdqb = 6668;
public static final int pppbppp = 6669;
public static final int qddqppb = 6670;
public static final int bppdpdq = 7000;
```

## 2. App-side listener (scan behavior)

`com/thingclips/smart/android/hardware/service/GwBroadcastMonitorService.java` is a foreground service that:

- acquires `WifiManager.MulticastLock("localWifi")` (line 1083-1086) — required to receive broadcast/multicast UDP;
- `listenUDPPort()` (line 1821-1826):
```java
ThingNetworkInterface.shutDownAllUDPListen();
ThingNetworkInterface.listenUDP(dbppbbp.bdpdqbp);   // 6666
ThingNetworkInterface.listenUDP(6667);
ThingNetworkInterface.listenUDP(7000, SendCallbackImpl.INSTANCE.getHandle());
sendBroadcastForDiscovery();
```
- On destroy: `releaseUDPReceiver()` → `shutDownUDPListen(6666)`, `shutDownUDPListen(6667)`, `stopSendBroadcastForDiscovery()` (line 1337-1343).
- On Android ≥ 29 the service can bind the process to a specific `Network` first (`listenUDPPortWithNetwork`, line 404, `ConnectivityManager.bindProcessToNetwork`).

### 2.1 Active discovery request (new generation)

`sendBroadcastForDiscovery()` (line 1397):

```java
JSONObject jSONObject = new JSONObject();
jSONObject.put2(DeviceInfoBean.S_DEV_IP, (Object) WiFiUtil.getIpAddress(...)); // "ip"
jSONObject.put2(NotificationBundleKeyDef.FROM, (Object) NotificationBundleKeyDef.SOURCE_APP); // "from":"app"
final byte[] bytes = jSONObject.toJSONString().getBytes(StandardCharsets.UTF_8);
this.broadcastToken = ThingNetworkInterface.sendBroadcast(
    "255.255.255.255", 7000, 6000, bytes,
    FrameTypeEnum.APP_SEND_BROADCAST.type /*37*/,
    ThingNetworkInterface.ProtocolVersion.LAN_PROTOCOL_VERSION_3_5.getVersion() /*5*/, 0L);
```
(line 1481)

- Destination: `255.255.255.255:7000`, **source port 6000**. Payload = plaintext JSON `{"ip":"<phone ip>","from":"app"}` wrapped as a LAN frame with command **37 (APP_SEND_BROADCAST)** in **v3.5 framing** (`00 00 66 99 … 00 00 99 66`, see lan-control.md §4; the broadcast builder is the same `LanProtocolBuilder` used for AP-config UDP, cmd 37, GCM with the security-content key — INFERRED from builder reuse; not byte-captured because `sendBroadcast` needs native singletons that don't initialize off-device).
- A second, **subnet-directed broadcast** to the Wi-Fi subnet broadcast address is posted with a **3000 ms delay** (line 1483-1498): `sendBroadcast(hostAddress, 7000, 6000, bytes, 37, v3.5, 0L)`.
- The whole broadcast is gated on foreground state: `"sendBroadcastForDiscovery skipped: app in background"` (line 1455) via `discoveryBroadcastAllowed` / `AppForegroundProcessIpc.readPersistedForeground`.
- A response timeout timer runs while the broadcast token is active: `SendCallbackImpl.TIMEOUT_PERIOD = 150000` ms (`SendCallbackImpl.java:20`).
- Dedup: received device records go into `gwMap`; an entry with the same `ip` but different `gwId` replaces an older one (`getGWBean()` in GwBroadcastMonitorService).

### 2.2 Who answers

- Devices answer to the sender port (6000) and/or announce periodically on 6666/6667. The native listener (`listenUDP(6666/6667)`) parses datagrams: frames with command `0x11` (17, AP_CONFIG_DEVICE_REPORT) or `0x15` (21, AP_CONFIG_ACK) go to the AP-config callback; anything else is parsed as a discovery JSON and delivered as `HgwBean` (native string: `"listen udp, NOT (0x11 or 0x15), going to call gwBean callback..."` in `libnetwork-android.so`).
- New-generation devices also reply with a JSON containing `udpport` / `udpport_backup` (strings in `libnetwork-android.so`), telling the app which UDP port to use for further exchanges; PSK-related handling exists (`"psk broadcast received: %s, handle: %ld"`).

## 3. Discovery JSON schema (device → app)

Parsed natively into `com/thingclips/smart/android/hardware/bean/HgwBean.java` (fields, line 30-47) and confirmed as literal JSON keys by the native parser at `libnetwork-android.so` 0x1a1240-0x1a2200 (ADR references to: `ip, gwId, active, mode, encrypt, productKey, version, token, extend, ssid, devConfigAttribute, apConfigType, sl, uuid, pro_ability`):

```json
{
  "ip": "192.168.1.23",
  "gwId": "062000415cfac1f3d2a4",
  "active": 1,
  "ability": 0,          // HgwBean field "ablilty" (vendor typo)
  "mode": 0,
  "encrypt": true,        // device broadcasts encrypted on 6667 when true
  "productKey": "keyqqwmenykfnttw",
  "version": "3.4",       // LAN protocol version string
  "token": false,
  "wf_cfg": false,
  "extend": "",
  "ssid": "...",          // reported when in AP/pairing mode
  "devConfigAttribute": 0,
  "apConfigType": 0,
  "sl": -1,
  "uuid": "062000415cfac1f3d2a4",
  "pro_ability": 0
}
```
- `gwId` == `uuid` for Wi-Fi devices (single MCU); `devId` equals `gwId` in the old SDK naming.
- `bv` (broadcast version) was NOT found in this app's parser — it is part of the older 6666 announcement format documented publicly; the native parser here reads `sl` instead (see UNKNOWNs).

## 4. Encryption of port 6667 payloads

OBSERVED + VERIFIED (native lab):

- Cipher: **AES-128-ECB**, PKCS#7 padding (pad byte value = pad count). Implementation: `AES128_ECB_Encode` inside `libnetwork-android.so` (JNI `encryptAesDataForUDP([B)[B`, name string at strings-line 3891). Padding loop verified in disassembly (0x1a71d0-0x1a71f4: `pad = 16 - (len mod 16)`, `memset(dst+len, pad, pad)`).
- Key: 16 raw bytes held in a static global string that is installed by `setSecurityContent(byte[])`.
  - If `setSecurityContent` is never called, the key is **16 zero bytes** (`00000000000000000000000000000000`) — VERIFIED: `encryptAesDataForUDP(b'{"devId":"test",...}')` in the lab produced ciphertext that AES-128-ECB-decrypts with the zero key.
  - The app always installs a key before discovery/provisioning: `ThingNetworkInterface.setSecurityContent(ThingUtil.getAssetsData(context, "fixed_key.bmp", "soisiwoejre".getBytes()))` — `com/thingclips/smart/config/ThingAPConfig.java:3943`, `ThingOptimizedConfig.java:363`, `ThingApDirectlyConfig.java:809`, `ThingBroadConfig.java:636`, `ThingWiredConfig.java:464` (some flows pass fallback `"woeijrweir"` instead of `"soisiwoejre"`).
  - `ThingUtil.getAssetsData` (com/thingclips/smart/android/common/utils/ThingUtil.java:1193) simply reads the asset file — **no Java-side decryption**; the fallback bytes are only returned if the asset read throws.
  - The key material file is `analysis/jadx-res/resources/assets/fixed_key.bmp` (22554 bytes, 100×75 24-bit BMP whose pixel data is random bytes). The native **`read_keys_from_content`** function (exported symbol, 0x19c8c0 in libnetwork-android.so) validates the BMP header (`'B','M'`, size, data offset == 0x36, bpp ∈ {24,32}, compression == 0), then extracts key bytes from the pixel data indexed by a hash of an internal password string (steganographic extraction).
  - **Key extracted for this app build (2.0.7): `c6f23aef1cafb170b8d812d7509c8e6d`** (captured from the live process via a `__memcpy_chk` hook and verified by decrypting `encryptAesDataForUDP` output with AES-128-ECB). A second asset `t_s.bmp` (same dimensions) exists — used by a different flow, not observed being loaded.
- Example (lab, security content set): plaintext `{"gwId":"GW1","dps":{"1":true}}` (25 B) → 32 B ciphertext `0d340a2d0325f5b9f978dec0f97b96d4db5e191072c44a190fdfed2b4460e789` (deterministic — ECB).
- Decryption of responses: `gcmDecryptData([B)[B` handles the new-generation (0x6699-framed GCM) datagrams; `parseAesData([B, String)[B` handles AES-ECB with an explicit key.

### 4.1 Device-side announcement key (v0.1.1 finding)

The key extracted from the app (`c6f23aef1cafb170b8d812d7509c8e6d`) is the app's own security content. Field reports with real devices (v0.1.0 shipped with only this key and discovered nothing) show that device firmware encrypts its own 6667 announcements with the long-documented Tuya UDP broadcast key `MD5("yGAdlopoPVldABfn")` = `6c1ec8e2bb9bb59ab50b0daf649b410a`, the same key used by open-source scanners. The vendor app does not depend on decrypting these announcements (its device list comes from the cloud), which is why both keys coexist. The clean-room scanner therefore tries, in order: the firmware announcement key, the app security content, and the 16 zero bytes fallback, for both AES-ECB and 0x6699 GCM datagrams.

## 5. Port 6669 — AP-config ACK broadcast

`com/thingclips/smart/config/ThingAPConfig.java:6103`:
```java
this.r = ThingNetworkInterface.sendBroadcast("255.255.255.255", dbppbbp.pppbppp /*6669*/, 500,
    jSONString.getBytes(StandardCharsets.UTF_8), FrameTypeEnum.AP_CONFIG_ACK.type /*21*/, i2, C0());
```
During AP provisioning the app broadcasts the bind result/ACK to UDP **6669** with **source port 500**, using AP_CONFIG_ACK (21) framing. Other AP-config UDP traffic (device reports, client config) flows over port 7000 with business types 17/20/21 (see pairing.md).

## 6. Port 6670

Defined (`dbppbbp.qddqppb = 6670`) but **no Java or native usage found**. UNKNOWN purpose; likely reserved for a newer generation channel (adjacent to 6669 in the constant table).

## 7. UNKNOWNs

- Exact byte composition of the v3.5 APP_SEND_BROADCAST(37) request frame (the builder needs native singletons that only initialize on-device; the JSON payload and framing family are known, the GCM key for cmd 37 not byte-verified — presumed the security-content key as for other AP-config UDP frames).
- The internal password string hashed by `read_keys_from_content` (embedded in native code, not extracted; irrelevant if the extracted key bytes are used directly).
- Whether `t_s.bmp` is ever loaded and what key it yields.
- Purpose of port 6670.
- Whether `bv`/`t` fields exist in the 6666 announcement of older firmware — this app's parser does not read them.
- Multicast group addresses for EZ-mode (see pairing.md §2) — encoded in native lib, not extracted.
