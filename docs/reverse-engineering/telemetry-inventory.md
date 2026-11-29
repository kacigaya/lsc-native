# LSC Smart Connect 2.0.7 telemetry inventory

OBSERVED means the package, configuration, component, or call is present in the offline artifacts. INFERRED means execution or data transfer depends on runtime conditions. No traffic was captured. Paths in this table start at `analysis/jadx-src/sources/` unless they begin with `analysis/`. Startup entries use `com/smart/app/SmartApplication.java`, named by the decoded manifest. Module registrations are in `analysis/jadx-res/resources/assets/module_app.json`.

## 12 packaged telemetry and privacy-relevant components

The count includes eight telemetry, diagnostics, and advertising components and four Google push, transport, and measurement-related components. It includes first-party modules and local diagnostics engines. It excludes unconfirmed SDKs and the separate integration inventory below.

| Package | Vendor and version | Data or capability | Endpoint evidence | Startup and activation evidence |
|---|---|---|---|---|
| `com.thingclips.smart.statsdk`, `com.thingclips.smart.stat` | ThingClips, version unknown | OBSERVED event batching, brand, board, CPU architecture, available memory and disk, startup time. Push registration can add the FCM token as event data. | `com/thingclips/smart/statsdk/StatBusiness.java` — `m.hades.app.real.time.log` on regional API. | OBSERVED `StatUploadInitPipeline` in launcher-start registry, `AnalysisManager.java` calls `UploadCoreImpl.t().init()`. Live batch delivery INFERRED. |
| `com.thingclips.smart.crashcaught.report` and `.thing` | ThingClips, version unknown | OBSERVED Java/native failures and ANRs, tombstones and page lifecycle support. | `com/thingclips/smart/crashcaught/report/ReportCrashLogService.java` and `ReportService.java`; uploader host depends on configuration, no independent crash domain proven. | OBSERVED application calls `SmartCrashReportInit.startInitApp` and `endInitApp`. `com/thingclips/smart/crashcaught/thing/SmartCrashReportInit.java` enables all three capture types, with `appendLogcat(false)` in this builder. |
| `com.thingclips.smart.crashcaught` native engine | iQIYI xCrash, 2.4.9 per bundled OSS notice | OBSERVED native tombstones and ANR traces. | Local capture engine. ThingClips owns the report path. | OBSERVED `com/thingclips/smart/crashcaught/NativeHandler.java` calls `System.loadLibrary("xcrash")`. The application starts the ThingClips wrapper above. |
| `com.thingclips.loguploader`, `com.thingclips.smart.logupload` | ThingClips DotDog, version unknown | OBSERVED page, click, network, crash, Logcat and custom log builders, local files and upload support. Each stream's active setting is unknown. | `com/thingclips/loguploader/upload/business/StorageBusiness.java` — `thing.open.iot.upload.sign.get` and `m.hades.app.real.time.log`. Signed storage URL is dynamic. | OBSERVED `LogUploadModuleApp`, `LogUploadPipeLine`, `AppStartPipeLine` in module registry. `com/thingclips/loguploader/init/DotDogInit.java` schedules initialization. |
| `com.thingclips.apm.memoryfly`, `com.thingclips.apm.nativethreadstackwalker` | ThingClips APM, version unknown | OBSERVED Java heap/leak and native thread stack capabilities. Heap snapshots can contain live application data. | `com/thingclips/apm/memoryfly/MemoryFlyInit$initJavaLeakCheck$config$1.java` implements `OOMHprofUploader`. No fixed collection hostname established. | OBSERVED `MemoryFlyServiceImpl` and `ThreadStackServiceImpl` in registry. `com/thingclips/apm/memoryfly/MemoryFlyInit.java` configures a monitor. Runtime enablement/upload INFERRED. |
| `com.kwai.koom`, `kshark` | Kuaishou KOOM and Shark heap analysis, versions unknown | OBSERVED packaged JVM heap and OOM analysis. `analysis/natives/arm64/lib/arm64-v8a/` includes `libkoom-fast-dump.so` and `libkoom-strip-dump.so`. | Local diagnostic engines. ThingClips MemoryFly provides the upload integration. | OBSERVED `com/thingclips/apm/memoryfly/MemoryFlyInit.java` constructs monitor configuration. No independent application initializer established. |
| `com.thingclips.netaudit`, `com.thingclips.netdiagnosis` | ThingClips, version unknown | OBSERVED cloud-provided domain lists and network diagnosis capability. Probe results can reveal reachable destinations and network conditions. | `com/thingclips/netaudit/business/DomainListBusiness.java` — `thing.m.client.domain.compliance.get`, `thing.m.client.domain.monitor.get`. Probe targets may be supplied at runtime. | Packaged code OBSERVED. Automatic probes and their schedule INFERRED. |
| `com.thingclips.smart.advertisement`, `.activitypush` | ThingClips ads and experiments, version unknown | OBSERVED ad activity, banner retrieval, tracking helper and experiment metadata `experimentId`, `layered`, `variation`. | `com/thingclips/smart/advertisement/business/AdvertisementBusiness.java` — `thing.m.activity.info.get`, `m.iot.skye.activity.info.close`. Creative and click hosts can be dynamic. | OBSERVED advertisement launch/login/logout pipelines in registry. `com/thingclips/smart/advertisement/util/StaticEventUtils.java` references `AdExperiment`. Delivery and cohorts INFERRED. |
| `com.google.firebase.messaging`, `com.google.firebase.iid`, `com.thingclips.smart.fcmpush` | Google FCM and ThingClips bridge, messaging version unverified | OBSERVED registration token and incoming push handling. The token refresh callback logs the token and passes it to ThingClips registration and statistics. | ThingClips regional API and Play services IPC. Exact Google-operated push socket host UNKNOWN. | OBSERVED manifest `FirebaseInitProvider`, `FirebaseInstanceIdReceiver` and `ThingFcmListenerService`; module registry `FcmApp`. `com/thingclips/smart/fcmpush/service/ThingFcmListenerService.java` calls `registerDevice(str, "fcm", ...)`. |
| `com.google.firebase.installations` | Google Firebase Installations, runtime version unverified | OBSERVED installation registration and authentication support. | `com/google/firebase/installations/remote/FirebaseInstallationServiceClient.java` — `firebaseinstallations.googleapis.com/v1/`. | OBSERVED manifest `FirebaseInstallationsRegistrar` and packaged Firebase app configuration. Requests INFERRED from registration flow. |
| `com.google.android.datatransport`, `com.google.firebase.datatransport` | Google DataTransport/CCT | OBSERVED batched upload backend and client/messaging event schemas in resources. Which producers export data is conditional. | `com/google/android/datatransport/cct/CCTDestination.java` — `StringMerger.a` yields `firebaselogging.googleapis.com` and `firebaselogging-pa.googleapis.com`. | OBSERVED registrar/backend and manifest scheduler. FCM delivery metrics are a capability. Export in this build is unverified. |
| `com.google.firebase.analytics.connector` | Google Firebase Measurement Connector 19.0.0 | OBSERVED connector artifact. Full Google Analytics collection and ad measurement unconfirmed. | No Analytics ingestion host tied to this connector in the reviewed code. | `analysis/jadx-res/resources/firebase-measurement-connector.properties` — `version=19.0.0`. Connector alone does not establish a measurement backend or activation. |

## Named SDKs checked and other integrations

| Package or search target | Vendor and purpose | Evidence and endpoint |
|---|---|---|
| `com.tencent.bugly`, `com.tencent` | Tencent crash/other | INFERRED absent from inspected named paths and startup. Tencent ncnn 20211208 is listed as a local model engine in `analysis/jadx-res/resources/assets/open_source_description.html`, separate from Bugly. No Bugly endpoint established. |
| `com.appsflyer` | AppsFlyer attribution | OBSERVED only the ThingClips wrapper at `com/thingclips/smart/appsflyer/api/AppsFlyerService.java` with abstract methods. No AppsFlyer implementation, registered service, init, or endpoint confirmed. |
| `com.sensorsdata` | Sensors Data Analytics | INFERRED absent from inspected artifacts. `com/thingclips/smart/sensors/ThingSensorManager.java` is a device-sensor implementation. It does not identify a Sensors Data SDK. |
| `com.facebook.fresco`, `com.facebook.react` and supporting Meta packages | Meta rendering, image pipeline and React Native | OBSERVED `com/facebook/react/ReactApplication.java` and Fresco packages. Manifest `com.facebook.katana` is a package query. No Meta App Events SDK or telemetry endpoint established. Image URLs can come from vendor features. |
| `com.google.android.gms.ads`, DoubleClick | Google advertising | No named Ads SDK, AdActivity, or ad-network host confirmed. The ad pipeline above uses ThingClips APIs. |
| `com.umeng` | Umeng analytics | OBSERVED application reads `UMENG_CHANNEL`. Named SDK and live endpoint unconfirmed. |
| `com.amap` | AutoNavi maps | Named package unconfirmed. Google Maps and Places code is present. |
| `com.google.android.gms.maps`, `com.google.android.libraries.places`, `com.google.android.gms.location` | Google Maps 19.0.0, Places 3.5.0 and location | OBSERVED resource version files and `com/google/android/libraries/places/internal/zziw.java` — `https://maps.googleapis.com/`. Map or geofence activity is feature-dependent. |
| `com.google.android.gms.auth`, `com.google.android.libraries.identity.googleid` | Google sign-in / identity, Auth 21.1.1 and Google ID 1.1.1 | OBSERVED resource version files and `com/google/android/gms/auth/api/signin/internal/zbb.java` — `accounts.google.com/o/oauth2/revoke`. Actual login availability unverified. |
| `com.amazon.identity.auth.device` | Amazon Identity / Alexa linking | OBSERVED `com/amazon/identity/auth/device/env/ProdEndpointDomainBuilder.java` — regional and sandbox `api.amazon.*` and `*.account.amazon.com` hosts. |
| `com.tiktok.open`, `com.tiktok.sdk` | TikTok sharing / identity | OBSERVED package trees, share strings, and empty `tiktokClientKey` and `tiktokClientSecret` in `analysis/jadx-res/resources/res/values/strings.xml`. No direct telemetry endpoint confirmed. |
| `com.bytedance.android`, `com.bytedance.shadowhook` | ByteDance native instrumentation libraries | OBSERVED `libbytehook.so`, `libshadowhook.so`, and bytehook 1.1.1 in bundled OSS notice. No collector endpoint established. |
| `com.google.mlkit`, `com.google.android.libraries.barhopper` / Google vision dependencies | ML Kit barcode 17.3.0 and related image-processing code | OBSERVED `MlKitInitProvider` and bundled barcode models. Engine presence does not establish camera-image upload. |
| `com.google.android.play.core` | Google Play delivery | OBSERVED split compatibility and asset-pack classes. Play Store IPC dependency. No licensing transaction or direct host shown. |

`utakes` and `ThingAnalytics` were not confirmed as separate SDKs. ThingClips statistics and APM are independently supported by the evidence above. For the vendor's declared general-purpose dependencies and versions, see `analysis/jadx-res/resources/assets/open_source_description.html`; its project and license URLs are document links.

## Bundled open-source notices

OBSERVED 92 entries in `analysis/jadx-res/resources/assets/open_source_description.html`. These are vendor-declared dependencies and assets. Versions below are notice versions. A notice alone does not establish packaging, a runtime role, or an endpoint. Source and license links are document links.

- Gson 2.10.
- recyclerview-swipe 1.1.3.
- recyclerview-animators 3.0.0.
- SwitchButton 1.4.2?.
- Flexbox 1.1.1.
- OpenSSL 1.1.1w.
- Fastjson 1.1.67.android.
- Eventbus 2.4.0.
- OKHttp 5.0.0-alpha.12.
- OKIO 3.7.0.
- RxJava 2.2.9.
- lottie 5.0.3.
- systembartint 1.0.3.
- adapterdelegates3 4.3.0.
- MPAndroidChart v3.1.0.
- TextLayoutBuilder 1.5.0.
- android-jsc r174650.
- mqttv3 1.2.2.
- Fresco 3.6.0.
- React-native 0.59.11.
- DSBridge-Android 3.0.0.
- grpc 1.4.0.
- libevent release-2.2.1-alpha.
- Mars 1.2.1.
- MMKV 1.0.13.
- Matter 1.0.0.
- LDNetDiagnoService_Android 1.1.2.
- LoopView 0.1.1.
- grpc-java 1.4.0.
- react-native-svg 9.9.4.
- react-native-image-picker 1.1.0.
- FastDDS 2.6.0.
- commons-compress 1.19.
- soloader 0.10.5.
- bouncycastle 1.62.
- Android-BluetoothKit 1.4.0.
- Android-nRF-Mesh-Library 1.2.1.
- Kotlin 1.8.10.
- androidx unknown.
- Matrix 0.6.0.
- mbedtls 3.5.2.
- libuv 1.23.2.
- libsrtp 2.2.0.
- cjson 1.7.8.
- kcp 1.4.
- curl 8.5.0.
- FFmpeg 4.4.2.
- rapidjson 1.1.0.
- restring 1.0.0.
- commons-text 1.8.
- Cronet 80.0.3949.0.
- xCrash 2.4.9.
- v8 7.5.288.23.
- SQLCipher 4.8.0.
- react-native-screens 2.9.0.android.
- react-native-gesture-handler 1.3.0.android.
- react-native-safe-area-context 3.0.7.android.
- react-native-reanimated 1.9.0.android.
- react-native-masked-view 0.1.10.android.
- exoplayer 2.12.0.
- react-native-blur 3.3.1.
- BlurView 1.6.3.
- retrofit 2.9.0.
- aspectjx 2.0.8.
- Manrope unknown.
- react-native-linear-gradient 2.8.3.
- libyuv 1789.
- xhook 1.2.0.
- openH264 2.1.1.
- BaseRecyclerViewAdapterHelper 2.9.30.
- opus 1.3.1.
- sbc utils-3.36.
- Hilt 2.50.
- spdlog 1.x.
- ncnn 20211208.
- Room 2.4.3.
- protobuf 3.19.1.
- Java-WebSocket 1.5.2.
- slf4j-simple 1.7.25.
- immersionbar 3.0.0.
- CameraX 1.4.2.
- zxing 3.3.0.
- WorkManager 2.8.0.
- apache-common-compress 1.26.0.
- apache-common-io 2.15.1.
- litert 1.4.0.
- litert-gpu 1.4.0.
- litert-support 1.4.0.
- bytehook 1.1.1.
- kissfft 131.1.0.
- tasks-vision 0.10.26.
- gpuimage 2.0.4.

## UNKNOWNs

Actual event volumes, consent timing for each path, ad and experiment flags for this brand, transport settings, diagnostic retention, and production upload destinations were not measured. Static absence checks cannot exclude renamed code, encrypted strings, native or remotely loaded modules, or SDKs in other app versions.
