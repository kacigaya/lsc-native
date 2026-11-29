# LSC Smart Connect 2.0.7 privacy risks

OBSERVED marks static evidence. INFERRED marks likely use. UNKNOWN marks missing evidence. Java paths below start at `analysis/jadx-src/sources/`.

## Manifest permissions

The 41 declarations come from `analysis/findings/manifest-tree.txt`, `analysis/findings/permissions.txt`, and `analysis/jadx-res/resources/AndroidManifest.xml`. The count includes the app-defined signature permission and trailing-space sensor entry. Unlabelled usage descriptions are INFERRED.

| Permission | Use and evidence |
|---|---|
| `android.permission.BLUETOOTH_ADMIN` | Legacy Bluetooth discovery and pairing. Manifest: BeaconScanFilterReceiver. |
| `android.permission.WAKE_LOCK` | Background work and push. Manifest: FirebaseMessagingService and WorkManager SystemAlarmService. |
| `android.permission.HIGH_SAMPLING_RATE_SENSORS` | High-rate motion input. Source: com/thingclips/smart/sensors/ThingSensorManager.java. Requested rate unknown. |
| `android.permission.CHANGE_WIFI_STATE` | OBSERVED Wi-Fi provisioning modifies Wi-Fi configurations. Source: com/thingclips/smart/android/common/utils/WiFiUtil.java. |
| `android.permission.CHANGE_NETWORK_STATE` | Provisioning and network selection. Source: com/thingclips/smart/android/common/utils/WiFiUtil.java. |
| `android.permission.BLUETOOTH_ADVERTISE` | Nearby-device BLE advertising. Manifest: optional Bluetooth LE feature. Specific advertising caller unknown. |
| `android.permission.BLUETOOTH` | Legacy Bluetooth control. Manifest: BeaconScanFilterReceiver and optional Bluetooth feature. |
| `android.permission.ACCESS_WIFI_STATE` | OBSERVED Wi-Fi SSID/BSSID reads. Source: com/thingclips/smart/android/common/utils/WiFiUtil.java. |
| `android.permission.ACCESS_NETWORK_STATE` | Connection checks for cloud and onboarding. Source: com/thingclips/loguploader/core/util/NetworkUtils.java. |
| `com.android.launcher.permission.INSTALL_SHORTCUT` | OBSERVED shortcut implementation. Source: com/thingclips/smart/commonbiz/shortcut/device/domain/business/ShortcutBizModel.java. |
| `android.permission.BLUETOOTH_CONNECT` | Paired BLE connections. Manifest: CdmBleCompanionService. |
| `android.permission.ACCESS_COARSE_LOCATION` | Location and discovery. Source: com/thingclips/smart/activator/ui/kit/utils/PermissionUtil.java. |
| `android.permission.RECORD_AUDIO` | Talkback and audio capture. Source: com/thingclips/smart/rnplugin/trctaudiospectrumanager/TRCTAudioSpectruManager.java. |
| `android.permission.WRITE_EXTERNAL_STORAGE` | Legacy media export. Manifest: requestLegacyExternalStorage and file providers. Exact caller and OS grant unknown. |
| `android.permission.ACCESS_FINE_LOCATION` | Onboarding scan prerequisites and location features. Source: com/thingclips/smart/activator/ui/kit/utils/PermissionUtil.java. |
| `android.permission.BLUETOOTH_SCAN` | OBSERVED manifest says neverForLocation. INFERRED nearby BLE discovery. Manifest: BeaconScanFilterReceiver. |
| `android.permission.SYSTEM_ALERT_WINDOW` | UNKNOWN overlay caller. Manifest has keepalive and camera call UI. An activity declaration alone does not establish system overlay use. |
| `android.permission.CHANGE_WIFI_MULTICAST_STATE` | OBSERVED multicast lock for LAN gateway monitoring. Source: com/thingclips/smart/android/hardware/service/GwBroadcastMonitorService.java. |
| `android.permission.FOREGROUND_SERVICE` | OBSERVED manifest foreground services include KeepAliverService with mediaPlayback and services with dataSync and mediaProjection. |
| `com.google.android.c2dm.permission.RECEIVE` | OBSERVED FCM receiver and message service. Manifest: FirebaseInstanceIdReceiver and ThingFcmListenerService. |
| `android.permission.POST_NOTIFICATIONS` | Visible push, alarms and doorbell notifications. Manifest: ThingFcmListenerService and DoorbellCallBroadcastReceiver. |
| `android.permission.READ_EXTERNAL_STORAGE` | Legacy media import. Manifest: FileProvider, GET_CONTENT and legacy storage flags. |
| `android.permission.CAMERA` | QR scanning and photo/video capture. Manifest: DeviceMobileScanConfigActivity and IMAGE_CAPTURE query. |
| `android.permission.MODIFY_AUDIO_SETTINGS` | Call/talkback audio routing. Manifest: DoorbellCallBroadcastReceiver. Exact privileged audio operation unknown. |
| `android.permission.INTERNET` | OBSERVED cloud startup and LAN sockets. Sources: com/smart/app/SmartApplication.java and com/thingclips/smart/android/hardware/service/GwBroadcastMonitorService.java. |
| `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | OBSERVED intent android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS. Source: com/thingclips/smart/push/keeplive/data/source/local/LocalDataSource.java. |
| `android.permission.USE_BIOMETRIC` | Local biometric authentication. Source tree: com/thingclips/smart/login_finger_login/. |
| `android.permission.USE_FINGERPRINT` | Legacy fingerprint authentication. Source tree: com/thingclips/smart/login_finger_login/. No evidence of biometric template access. |
| `android.permission.USE_FULL_SCREEN_INTENT` | OBSERVED full-screen call notification. Source: com/thingclips/smart/camera/push/DoorBellCallHandler.java. |
| `android.permission.VIBRATE` | Tactile feedback. Source: com/thingclips/smart/take/photo/util/VibratorUtils.java. |
| `com.lscsmartconnection.smart.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | OBSERVED permission defined at signature level. INFERRED internal dynamic-receiver protection. |
| `android.permission.NFC` | NFC lock or setup UI. Manifest: Nfc.Lock.Theme. |
| `android.permission.SET_WALLPAPER` | UNKNOWN. No concrete wallpaper setter traced. |
| `android.permission.NEARBY_WIFI_DEVICES` | OBSERVED nearby Wi-Fi permission helper. Source: com/thingclips/smart/android/common/cdmwifi/CdmWifiPermissionHelper.java. |
| `com.android.vending.CHECK_LICENSE` | UNKNOWN runtime licensing check. Manifest requests the permission. |
| `android.permission.FLASHLIGHT` | Camera or QR-scanner torch. Manifest: optional android.hardware.camera.flash and scan activity. |
| `android.permission.REQUEST_COMPANION_USE_DATA_IN_BACKGROUND` | Background companion device data. Manifest: CdmBleCompanionService. |
| `android.permission.REQUEST_OBSERVE_COMPANION_DEVICE_PRESENCE` | Companion presence detection. Manifest: CdmBleCompanionService and ThingBleKeepAliveReceiver. |
| `android.permission.REORDER_TASKS` | UNKNOWN. No concrete task-reordering caller traced. |
| `android.permission.SCHEDULE_EXACT_ALARM` | Local alarms. Manifest: com.thingclips.smart.rnplugin.trctlocalalarmmanager.alarm.receiver.LocalAlarmReceiver. Exact alarm call and grant unverified. |
| `android.permission.HIGH_SAMPLING_RATE_SENSORS ` | OBSERVED separate trailing-space spelling. INFERRED ineffective if the literal survives manifest parsing. |

## Accounts, phone numbers and identifiers

- **OBSERVED account paths.** `com/smart/app/SmartApplication.java` installs login guidance and the family home entry points. `com/thingclips/smart/initializer/AppInitializer.java` installs `setOnNeedLoginWithTypeListener`. The user SDK offers email and mobile login. `com/thingclips/smart/login/skt/business/LoginBusiness.java` sends `mobile`, `passwd` and country code on `thing.m.user.mobile.passwd.login`, and email/passwd on the email route. Verification, MFA, email binding and notification preferences also use cloud API actions. Account-free access to individual vendor features is UNKNOWN. Packaged tourist/anonymous modules mean a universal login requirement cannot be proven from startup alone.
- **OBSERVED identity integrations.** Google Auth and Google ID version properties, Amazon identity code, and ThingClips social login registry entries are present. See `analysis/jadx-res/resources/play-services-auth.properties`, `analysis/jadx-res/resources/googleid.properties`, `com/amazon/identity/auth/device/env/ProdEndpointDomainBuilder.java` and `analysis/jadx-res/resources/assets/module_app.json`. Carrier SSO package `com/thingclips/smart/cmccsso/` is present. Their availability in LSC regions, access to a SIM number, and active social provider list remain UNKNOWN.
- **OBSERVED persistent app identifier.** `com/thingclips/smart/android/common/utils/PhoneUtil.java` stores `deviceId` through `SecuredPreferenceStore`. `getRemoteDeviceID` combines hashes over `Build.BRAND + Build.MODEL` and generated values. `com/thingclips/smart/android/network/ThingApiParams.java` defines `deviceId` and other app, device and location fields. `com/thingclips/smart/statsdk/PhoneInfo.java` records brand, board, CPU architecture, available memory and disk, UTC and startup timing. Linkability depends on what the vendor sends together.
- **OBSERVED Wi-Fi identifiers.** `com/thingclips/smart/android/common/utils/WiFiUtil.java` calls `getBSSID()` and `getSSID()`. BSSID identifies the access point. Handset MAC collection and cloud transfer of BSSID were not established. `PhoneUtil.java` returns `"Deprecated"` for both IMEI and IMSI helper methods. The manifest has no `READ_PHONE_STATE` request. Actual `Settings.Secure.ANDROID_ID` collection, Bluetooth address transmission and hardware identifier collection through native or dynamic modules remain UNKNOWN.
- **OBSERVED push association.** `com/thingclips/smart/fcmpush/FcmApp.java` has register/unregister paths. `com/thingclips/smart/fcmpush/service/ThingFcmListenerService.java` logs `onNewToken`, places the token into a statistics event and invokes `registerDevice(str, "fcm", ...)`. `com/thingclips/smart/login/skt/business/LoginBusiness.java` calls `thing.m.notification.subscribe.all.info`. This is evidence for vendor registration and subscription preferences. FCM topic names and production membership are UNKNOWN.
- **OBSERVED Google Play permission.** `com.android.vending.CHECK_LICENSE` appears in `analysis/findings/manifest-tree.txt`. Presence alone does not establish an LVL check, its frequency, the data Google receives, or a launch block outside Play.

A privacy-focused LAN replacement must omit cloud accounts, phone and social sign-in, cross-session analytics identifiers, remote diagnostics uploads, ads and experiment tracking, push registration with external providers, and Play licensing checks. It must keep device commands and credentials on local paths and avoid collecting hardware identifiers or unrelated location, contacts, audio, and media data.

## UNKNOWNs

Actual permission grants and request timing, region-specific login requirements, traffic before and after consent, analytics disablement behavior, dynamic identity inputs, Play licensing execution, FCM subscription scope, and server retention. Static code establishes capabilities, and this offline audit did not exercise the app.
