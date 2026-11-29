# LSC Smart Connect 2.0.7 cloud endpoints

All public endpoints below are **LAN-only required: no**. The replacement can use local sockets for device control. Account access, regional routing, provisioning, firmware, push, and remote device features use separate paths. OBSERVED means found in the bundled configuration or code. Request execution is INFERRED unless stated otherwise.

## Regional device cloud and MQTT

OBSERVED in `analysis/jadx-res/resources/assets/thing_domains_v1/regions`. The app parses this asset in `analysis/jadx-src/sources/com/thingclips/smart/android/base/provider/DomainHelper.java` using `parseDomainsConfig` and `AESCTRUtil.decrypt`. The table preserves configured URL schemes. Bare broker names use the configured port fields. EU is marked `defaultConfig: true`.

| Purpose / exact config key | AZ (US) | EU (default) | IN | RU |
|---|---|---|---|---|
| Mobile device/account API / `mobileApiUrl` | `https://a1-us.iotbing.com` | `https://a1.tuyaeu.com` | `https://a1-in.iotbing.com` | `https://a1.iot334.com` |
| Fusion API gateway / `fusionUrl` | `https://apigw-us.iotbing.com` | `https://apigw-eu.iotbing.com` | `https://apigw-in.iotbing.com` | — |
| Gateway API / `gwApiUrl` | `http://a.gw.tuyaus.com/gw.json` | `http://a.gw.tuyaeu.com/gw.json` | `http://a1-in.iotbing.com/gw.json` | — |
| Device HTTPS PSK / `deviceHttpsPskUrl` | `https://a3-us.iotbing.com` | `https://a3.tuyaeu.com` | `https://a3-in.iotbing.com` | — |
| Mobile QUIC API / `mobileQuicUrl` | `https://u1.tuyaus.com` | `https://u1.tuyaeu.com` | `https://u1.tuyain.com` | — |
| Proxy API / `pxApiUrl` | `http://px1-us.iotbing.com` | `http://px.tuyaeu.com` | `http://px1-in.iotbing.com` | — |
| Mobile MQTT / `mobileMqttUrl` | `mq.mb.tuyaus.com` | `mq.mb.tuyaeu.com` | `m1-in.iotbing.com` | — |
| Mobile MQTTS / `mobileMqttsUrl` | `m1-us.iotbing.com` | `m1.tuyaeu.com` | `m1-in.iotbing.com` | — |
| Gateway MQTT / `gwMqttUrl` | `mq.gw.tuyaus.com` | `mq.gw.tuyaeu.com` | `m2.tuyain.com` | — |
| Media MQTT / `mobileMediaMqttUrl` | `s.tuyaus.com` | `s.tuyaeu.com` | `m2.tuyain.com` | — |
| MQTT over QUIC / `mqttQuicUrl` | `q1.tuyaus.com` | `q1.tuyaeu.com` | `q1.tuyain.com` | — |
| AI speech HTTPS / `aispeechHttpsUrl` | `https://aispeech.tuyaus.com` | `https://aispeech.tuyaeu.com` | — | — |
| AI speech QUIC / `aispeechQuicUrl` | `https://i1.tuyaus.com` | `https://i1.tuyaeu.com` | `https://i1.tuyain.com` | — |
| Support web app / `thingAppUrl` | `app-h5-us.iotbing.com/8iUSv8/developerapp/support` | `app-support.tuyaeu.com` | `app-h5-in.iotbing.com/8iUSv8/developerapp/support` | — |
| Image CDN / `thingImagesUrl` | `d1448c85ulz2o4.cdn5th.com` | `images.tuyaeu.com` | `d1448c85ulz2o4.cdn5th.com` | — |
| HTTPS DNS / `dnsUrl` | `https://h1-us.iot-dns.com` | `https://h1-eu.iot-dns.com` | `https://h1-in.iot-dns.com` | `https://h1-eu.iot-dns.com` |
| Secondary HTTPS DNS / `dns2Url` | `https://h2-us.iot-dns.com` | `https://h2-eu.iot-dns.com` | `https://h2-in.iot-dns.com` | `https://h2-eu.iot-dns.com` |
| DNS bootstrap IPs / `dnsIps` | `52.27.85.79`, `35.167.213.203` | `52.29.0.171`, `35.156.160.91` | `13.234.164.70`, `13.234.89.49` | `52.29.0.171`, `35.156.160.91` |

The same asset includes `thingImagesUrl` / `tuyaImagesUrl` and `thingAppUrl` / `tuyaAppUrl` aliases. Port fields for AZ, EU and IN include MQTT 1883, MQTTS 8883, MQTTS PSK 8886, HTTP 80 and HTTPS/PSK 443. The fallback secondary DNS URL in `DomainHelper.java` decodes to `https://h2-eu.iot-dns.com`.

## Additional pinned hosts

OBSERVED in `analysis/jadx-res/resources/assets/thing_domains_v1/pins`, field `domain`. Loader evidence is `analysis/jadx-src/sources/com/thingclips/smart/android/network/http/pin/ThingCertificatePinner.java`, string `thing_domains_v1/pins`. Pin-only hosts are candidates. A pin alone does not establish a request.

- `a1-eu.iotbing.com`
- `a1-eu.lifeaiot.com`
- `a1-in.lifeaiot.com`
- `a1-us.lifeaiot.com`
- `a1.tuyacn.com`
- `a1.tuyain.com`
- `a1.tuyaus.com`
- `h1-cn.iot-dns.com`
- `h1-ue.iot-dns.com`
- `h1-we.iot-dns.com`
- `h1.iot-dns.com`
- `h2-cn.iot-dns.com`
- `h2-ue.iot-dns.com`
- `h2-we.iot-dns.com`
- `h2.iot-dns.com`

## Other configured URLs and SDK endpoints

Source paths below start at `analysis/jadx-src/sources/` unless prefixed with `analysis/`.

- **Firebase installation and token infrastructure** — `https://firebaseinstallations.googleapis.com/v1/`. OBSERVED `com/google/firebase/installations/remote/FirebaseInstallationServiceClient.java`, `https://%s/%s/%s`. FCM uses Play services IPC. The device push socket is outside the observed app HTTP paths.
- **Google DataTransport logging** — `https://firebaselogging.googleapis.com/v0cc/log/batch?format=json_proto3`, `https://firebaselogging-pa.googleapis.com/v1/firelog/legacy/batchlog`. OBSERVED decoded `StringMerger.a` constants in `com/google/android/datatransport/cct/CCTDestination.java`. Actual export INFERRED.
- **Google sign-in token revocation** — `https://accounts.google.com/o/oauth2/revoke`. OBSERVED `com/google/android/gms/auth/api/signin/internal/zbb.java`, `/o/oauth2/revoke?token=`.
- **Google Places and map navigation** — `https://maps.googleapis.com/`, `https://www.google.com/maps/dir/`. OBSERVED `com/google/android/libraries/places/internal/zziw.java` and `com/thingclips/smart/plugin/tunilocationmanager/utils/MapNavigationUtils.java`. Map navigation can hand off externally.
- **Alexa and Amazon Identity** — `https://alexa.na.gateway.devices.a2z.com`, `https://apac.account.amazon.com`, `https://eu.account.amazon.com`, `https://na.account.amazon.com`, `https://api.amazon.com`, `https://api.amazon.co.uk`, `https://api.amazon.co.jp`, `https://api.sandbox.amazon.com`, `https://api.sandbox.amazon.co.uk`, `https://api-sandbox.amazon.co.jp`. OBSERVED strings in `com/amazon/identity/auth/device/env/ProdEndpointDomainBuilder.java` and `analysis/jadx-res/resources/res/values/strings.xml`. Sandbox use is unverified.
- **Support, privacy and web content** — `https://app-support.smart321.com`, `https://help.calex.eu/hc/requests/new?ticket_form_id=31042058552861`, `https://images.tuyacn.com/app/smart/Calex-EN-MARC.html`. OBSERVED in `analysis/jadx-res/resources/res/values/strings.xml`. User navigation and applicability to this brand are INFERRED.
- **LINE authorization** — `https://notify-bot.line.me/oauth/authorize`. OBSERVED in `analysis/jadx-res/resources/res/values/strings.xml`. Current integration enablement unknown.
- **Mini-app WebView origin** — `https://thing.miniapp.com/__webview__/`. OBSERVED in `com/thingclips/smart/plugin/tunidlwebviewmanager/view/DiffLayerWebView.java`. It can serve as a virtual origin. DNS or connection is unverified.

Local only and excluded from the public host count: `http://127.0.0.1/wvcache/photo.jpg` in `com/thingclips/stencil/component/webview/jsbridge/api/Camera.java`. Also excluded are XML namespaces, DRM action identifiers, OAuth scope identifiers, comments, licenses, and documentation URLs.

## Features that use shared or dynamic hosts

| Purpose | Evidence |
|---|---|
| Control, accounts, push registration | OBSERVED `com/thingclips/smart/initializer/AppInitializer.java` calls `ThingSdk.init`; `com/thingclips/smart/login/skt/business/LoginBusiness.java` uses `thing.m.user.mobile.passwd.login`; `com/thingclips/smart/fcmpush/service/ThingFcmListenerService.java` registers via `registerDevice(str, "fcm", ...)`. Regional URLs can change with account environment. |
| Firmware and app updates | OBSERVED `com/thingclips/smart/ota/` and `com/thingclips/smart/upgrade/UpdateBusiness.java`, action `thing.m.app.version.upgrade`. Firmware binary hosts and signed download URLs are UNKNOWN. |
| Event logs, crash and support uploads | OBSERVED `com/thingclips/smart/statsdk/StatBusiness.java` uses `m.hades.app.real.time.log`; `com/thingclips/loguploader/upload/business/StorageBusiness.java` uses `thing.open.iot.upload.sign.get`; `com/thingclips/loguploader/upload/business/CubeFeatBusiness.java` uses `thing.m.storage.upload.sign`. Final object storage hosts are dynamic. |
| Ads, experiments and campaigns | OBSERVED `com/thingclips/smart/advertisement/business/AdvertisementBusiness.java` uses `thing.m.activity.info.get`; PID banner service uses `m.ecm.cvas.service.app.banner.get`. Creative and click hosts UNKNOWN. |
| Remote cameras, P2P, storage, AI and downloadable panels | OBSERVED `libThingP2PSDK.so`, `libThingP2PFileTransSDK.so` under `analysis/natives/` and package trees `com/thingclips/smart/cloudstorage/`, `com/thingclips/smart/android/aistream/`, and `com/thingclips/smart/miniapp/`. Relay and storage destinations can be runtime values. |
| Network diagnosis | OBSERVED `com/thingclips/netaudit/business/DomainListBusiness.java` actions `thing.m.client.domain.compliance.get` and `thing.m.client.domain.monitor.get`. Server can supply additional targets. |
| Time sync | No separate NTP host confirmed. `com/thingclips/smart/statsdk/PhoneInfo.java` populates `utc` from `System.currentTimeMillis()`, which is local evidence only. |

**Count: 89 distinct public hosts/IPs**, comprising 83 DNS names and 6 DNS bootstrap IPs. Pin-only candidates, a virtual origin, and sandbox hosts are included.

## UNKNOWNs

Runtime overrides, DNS answers, FCM service socket addresses, P2P relays, OTA and storage URLs, destinations from downloaded mini-apps and WebViews, and any endpoints concealed in native payloads. No offline inventory can enumerate arbitrary URLs supplied by those paths.
