# LSC Native

A native, privacy-focused Android client for LSC Smart Connect devices on your
local network. Kotlin, Jetpack Compose, Material 3. No account, no telemetry, no
cloud.

LSC Smart Connect hardware is built on the ThingClips (Tuya) platform. Devices
are discovered on the LAN and controlled directly with the ThingClips local
protocol. Nothing leaves your network.

## Why

The vendor app (2.0.7) ships with 12 telemetry and diagnostics components, 89
cloud endpoints, 41 permissions, mandatory cloud account login, Google push
registration, and a Google Play licensing check. See
[docs/reverse-engineering/](docs/reverse-engineering/) for the full audit of
the vendor app.

This app is the alternative:

| | Vendor app | LSC Native |
|---|---|---|
| Permissions | 41 | 3 |
| Cloud endpoints | 89 hosts/IPs | 0 |
| Telemetry SDKs | 12 | 0 |
| Account required | Yes | No |
| Crash/report uploads | Yes | No |
| Push subscription | FCM + vendor | None |
| Source | Proprietary | Open, clean-room |

The three permissions are the minimum for local network control:

1. `INTERNET` - raw TCP/UDP sockets to LAN devices.
2. `CHANGE_WIFI_MULTICAST_STATE` - receive UDP device broadcasts.
3. `RECEIVE_BOOT_COMPLETED` - restore scene schedules after reboot.

## Features

- LAN device discovery (UDP broadcast scan, live refresh)
- Add devices by IP/ID or from scan, with per-device local key stored in
  Android Keystore (AES-256-GCM)
- Device control driven by the device's own data points: switches, dimmers,
  colour temperature, colour
- Scenes: one-tap group control
- Schedules: run a scene on chosen weekdays at a set time
- Material You: dynamic color on Android 12+, dark mode, system theme
- Fully offline: works without internet access

## Architecture

- `core/` - pure Kotlin JVM module. ThingClips LAN protocol: framing,
  encryption, data point codec, UDP discovery. No Android dependencies; all
  protocol logic is unit-tested on the JVM.
- `app/` - Android application. Compose Material 3 UI, DataStore persistence,
  Keystore secret wrapping, alarm scheduling. Manual dependency injection, no
  DI framework.

## Building

Requirements: JDK 17+ (built with 21), Android SDK with `platforms;android-36`
and `build-tools;36.0.0`.

```
./gradlew assembleDebug
./gradlew :core:test :app:testDebugUnitTest
```

A `debug.keystore` in the repo root signs debug builds. Release builds use
`release.keystore` if present (see `app/build.gradle.kts`), otherwise add one
with `keytool`.

## Getting a device local key

Devices pair to the vendor cloud when first provisioned; the per-device local
key is issued at that point and is required for local control. Export it once
from the vendor ecosystem (for example with the open-source Tuya tooling used
by Home Assistant integrations) and paste it when adding the device. The key
never leaves the phone and is stored encrypted.

## Limitations

- Cameras and doorbells are not supported (their P2P media path is out of
  scope for the local protocol).
- Initial provisioning of a brand-new device (Wi-Fi setup) still needs the
  vendor app: the device firmware registers with the ThingClips cloud during
  first pairing. This app controls devices already on your network.
- Protocol support covers local device discovery and the classic LAN control
  protocol (3.1, 3.3, 3.4) plus the 3.5 AES-GCM framing. The vendor's
  post-connect session-key negotiation (`startSwapKey`) is not implemented
  (undocumented native format); commands use the stored local key. Firmware
  3.3 follows the interop-proven open-source path; 3.4/3.5 control should be
  validated against a real device before relying on it.
- Scheduled scenes use inexact alarms (no `SCHEDULE_EXACT_ALARM` permission by
  design). In Doze the system may fire them a few minutes late; the alarm
  chain survives boot, app update, and clock or timezone changes.
- The per-device local key never leaves the phone. Devices change their key
  only if they are re-paired with the vendor cloud (documented vendor
  behavior); after re-pairing, update the key in the device screen.

## Verified environment notes

See [AGENTS.md](AGENTS.md) for the toolchain facts recorded on the build host.

## Legal

Clean-room implementation: written from protocol behavior documented in
[docs/reverse-engineering/](docs/reverse-engineering/), not from vendor code.
LSC Smart Connect is a trademark of its owner; this project is not affiliated
with or endorsed by the vendor.
