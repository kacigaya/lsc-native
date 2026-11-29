# LSC Smart Connect — provisioning & pairing (EZ / AP / BLE) and the localKey

## 1. Provisioning entry points

`com/thingclips/smart/config/` contains all Wi-Fi provisioning implementations: `ThingEZConfig` (SmartConfig/EZ), `ThingAPConfig` (AP/SoftAP), `ThingApDirectlyConfig` ("AP directly", used for IPC), `ThingApSLConfig` (AP Secure-Link, v3.5 devices), `ThingBroadConfig`, `ThingBroadConnectConfig`, `ThingOptimizedConfig`, `ThingWiredConfig` (wired gateway), `ThingApDirectlyReduceConfig`.

Before any of these run, the app installs the LAN security content:
```java
ThingNetworkInterface.setSecurityContent(ThingUtil.getAssetsData(context, "fixed_key.bmp", "soisiwoejre".getBytes()));
```
(`ThingAPConfig.java:3943`, `ThingOptimizedConfig.java:363`, `ThingApDirectlyConfig.java:809`, `ThingBroadConfig.java:636` — some pass `"woeijrweir"` as fallback). This sets the AES key used for UDP 6667 traffic **and** the AP-config GCM frames (see lan-discovery.md §4; verified key for this build: `c6f23aef1cafb170b8d812d7509c8e6d`).

## 2. EZ / SmartConfig mode

`ThingEZConfig.java` → `ThingSmartLink.smartLink(ssid, password, token, 5, 2, 1000, 1, 1)` (whole flow native):

```java
// ThingEZConfig.java
ThingSmartLink.smartLink(str /*ssid*/, str2 /*password*/, str3 /*token*/, 5, 2, 1000, 1, 1);
// ThingSmartLink.java
static { System.loadLibrary("ThingSmartLink"); }
public static native int smartLink(String ssid, String pwd, String token, int, int, int, int, int);
```

Native `libThingSmartLink.so` exports/strings (OBSERVED): `broadcast_encode`, `broadcast_head_encode`, `broadcast_body_encode`, `broadcast_link_info`, `multicast_encode`, `multicast_head_encode`, `multicast_body_encode`, `multicast_link_info`, `AES128_ECB_encrypt/decrypt`, `AES128_CBC_encrypt_buffer/decrypt_buffer`, `crc8`, `crc32`, `xmitState`, `send_data`, `pkt_delay`.
- Classic EZ: the SSID/password/token are encoded (encrypted with AES, CRC-protected) and transmitted by modulating either multicast group addresses (239.x.y.z carrying data bytes) or UDP broadcast packet lengths/addresses; the device sniffs these off-air.
- Exact bit layout of head/body encode is UNKNOWN (native, not disassembled in depth).
- Result feedback: the app simultaneously listens (UDP 6666/6667/7000) for the device's success announcement → device obtains Wi-Fi credentials, connects to cloud, gets bound with the activation token.

## 3. AP / SoftAP mode

Two transports on the device's softAP network, both to TCP **port 6668** (`dbppbbp.qpppdqb`):

### 3.1 Plain TCP with v3.5 GCM frames (current LSC products)
`ThingAPConfig.java:4954/4998`:
```java
byte[] frame = ThingNetworkInterface.encryptGcmDataForApConfig(
    ThingNetworkInterface.ProtocolVersion.getProtocolVersion(this.i), this.f49981b.data);
int r = ThingNetworkInterface.connectApDevice(str /*device ip*/, dbppbbp.qpppdqb /*6668*/, frame, frame.length, C0());
```
- `encryptGcmDataForApConfig(version, json)` builds the `00 00 66 99` frame (see lan-control.md §4) with command **AP_CONFIG_NEW (20)** and **encrypts with the security-content key** — VERIFIED in the native lab (frame decrypted with `c6f23aef…`).
- Business types carried in this channel (ThingNetworkInterface constants, lines 30-33): `BIZ_AP_CONFIG_DEVICE_REPORT_TYPE = 17`, `BIZ_AP_CONFIG_CLIENT_CONFIG_TYPE = 20`, `BIZ_AP_CONFIG_CLIENT_RESPONSE_TYPE = 21` (== `BIZ_AP_CONFIG_DEVICE_RESPONSE_TYPE`).
- `ThingApDirectlyConfig.java:507-543` sends: empty payload with **LAN_REQUEST_DEVICE_TYPE (22)**, time with **LAN_REQUEST_SCHOOL_TIME_TYPE (24)**, and schema with **LAN_REQUEST_SCHEMA_TYPE (23)**:
```java
encryptGcmDataForApConfigWithType(protocolVersion, new byte[0], FrameTypeEnum.LAN_REQUEST_DEVICE_TYPE.getType());
encryptGcmDataForApConfigWithType(protocolVersion, n(), FrameTypeEnum.LAN_REQUEST_SCHOOL_TIME_TYPE.getType());
encryptGcmDataForApConfigWithType(protocolVersion, this.f50012c.getBytes(), FrameTypeEnum.LAN_REQUEST_SCHEMA_TYPE.getType());
```

### 3.2 TLS channel ("secure link")
`ThingApDirectlyConfig.java:497`: `ThingNetworkInterface.createTlsChannel(str, dbppbbp.qpppdqb /*6668*/, v())` — TLS over the same port 6668 (mbedTLS inside libnetwork-android.so; strings: `"TLS handshake completed|version:%s|ciphersuite:%s"`). A PSK variant exists: `createSecurityTlsChannel(pin, uuid, ip, port, timeout)` (TlsConnectHelper.b, log `"[thingApConfigTag] connectHelperWithKey ip = …, pin:…, uuid:…"`); native strings show PSK configuration (`"Failed to configure PSK"`) — the TLS session is keyed with a PIN/UUID established from the device (QR/manual).
- Data over TLS is still GCM-framed: `TlsConnectHelper.c()`: `asyncSendOverTlsChannel(encryptGcmDataForApConfigWithType(LAN_PROTOCOL_VERSION_3_5, data, type), len)`.

### 3.3 Secure-link config payload ("SL" flow, v3.5 devices)
`ThingApSLConfig.java:781-791`:
```java
public void h(String str /*initKey*/, String str2 /*config json*/, String str3 /*token*/) {
    L.i("ThingApSLConfig", "[sendApSecurityConfig] initKey:" + str);
    JSONObject object = JSON.parseObject(str2);
    object.put2("token", (Object) str3);
    String json = JSON.toJSONString(object, SerializerFeature.WriteMapNullValue);
    String strSubstring = str.substring(0, 32);
    int type = FrameTypeEnum.AP_CONFIG_SEND_SECURITY_INFO.getType(); // 36
    byte[] enc = ThingNetworkInterface.encryptGcmData(
        ThingNetworkInterface.ProtocolVersion.LAN_PROTOCOL_VERSION_3_5, type, json.getBytes(), strSubstring);
    dpppdpq.bdpdqbp().bdpdqbp(this.f50035c, type, enc, callback);
}
```
- The **initKey** (a 32-hex-char key the device provides during the secure-link handshake — `f50035c` is set from the handshake, line 872) is used as `initKey.substring(0, 32)` for AES-128-GCM (key = hex-decoded initKey — VERIFIED, lan-control.md §4).
- AP-config ACK/result traffic also flows on UDP 6669 (broadcast with AP_CONFIG_ACK=21, source port 500 — `ThingAPConfig.java:6103`) and UDP 7000.

## 4. BLE provisioning

- BLE stack: `com/thingclips/sdk/ble*`, native `libBleLib.so`; standard Tuya BLE pairing (GATT; the device advertises a service/UUID derived from its productKey/uuid; the app writes Wi-Fi credentials encrypted with a session key negotiated over GATT — ECDH-style; classes in `com/thingclips/sdk/ble/core`). Mesh variants (`sigmesh`, `thingmesh`, `beaconmesh`) exist for LSC's BLE-mesh bulbs.
- BLE details are out of scope for LAN control; the Wi-Fi credentials handoff ends with the same cloud activation as EZ/AP.

## 5. The localKey — CRITICAL for clean-room implementation

### 5.1 What the app does
- The localKey is **delivered by the vendor cloud**, stored in the device model beans: `com/thingclips/smart/interior/device/bean/DeviceRespBean.java:54` `private String localKey;` (+ `GwDevResp`, `ActiveDmDeviceBean`, group beans). It arrives in the device-list / activation API responses from the mobile API hosts (`a1.tuyaeu.com` etc., see cloud-endpoints.md) and can be **pushed** later: `com/thingclips/sdk/device/ddbdpqb.java:8058` handles `"local_key_update"` reqType (MQTT/cloud push).
- It is then used for:
  1. `connectDeviceWithKey(devId, localKey, version, timeout)` — LAN TCP session (DevTransferService.java:1596);
  2. `startSwapKey(devId, localKey)` — post-connect session-key negotiation;
  3. `parseAesData(dataBinary, localKey)` — decrypting device responses (`ppqqqpb.java:1077`);
  4. `bqpdqdp.pdqppqb(devId, pv, localKey, json, …)` — encrypting outgoing commands (e.g. `dbqbbpb.java:1027`).

### 5.2 Can it be obtained without the vendor cloud?
- **Via LAN only: no, in the observed code.** The device never transmits its localKey in any plaintext/protocol message the app parses; discovery JSON (`HgwBean`) has no key field. The AP/SL provisioning yields an **initKey** for the pairing session (used for the AP-config GCM frames), and after provisioning the app fetches the localKey from the cloud binding/activation APIs (token-based bind: TOKEN_BIND command 12 / cloud token handoff).
- The localKey is a factory/device-random AES key shared between the firmware and the Tuya cloud; the vendor app is merely a courier.
- **Practical options for the replacement app** (not observed in vendor code — strategy notes):
  1. Pair once with the vendor app (or vendor cloud account) and read the localKey from the vendor cloud API/device list, then store it locally — the key does not change (except via `local_key_update` cloud pushes, e.g. after re-pairing).
  2. The AP-config channel does not expose the localKey; device-firmware requirements: the token from the cloud pairing session must match for the device to accept binding (TOKEN_BIND / `object.put2("token", str3)` in the SL flow).
- UNKNOWN: whether any firmware accepts a locally-chosen key via AP_CONFIG_SEND_SECURITY_INFO (the payload is `{...config..., "token": token}` — the token comes from the cloud activation request, `ThingApSLConfig` — so no local-only binding was found).

## 6. UNKNOWNs

- EZ-mode exact packet encoding (native `broadcast/multicast_*_encode` not fully reversed).
- BLE GATT service/characteristic UUIDs and session-key negotiation (out of scope, not analyzed).
- The wire format of `startSwapKey` / `GetSessionKey` messages.
- Where the AP SL `initKey` originates (device-side handshake message — received via the TLS/GCM channel, the parse site is obfuscated `dqddqdp`/`bdqqqbp` interfaces; it is NOT the cloud localKey).
- Whether `t_s.bmp` is used by any provisioning flow (only `fixed_key.bmp` callers were found).
- Whether 4G-gateway AP_CONFIG_4G_GATEWAY (31) flow applies to any LSC product.
