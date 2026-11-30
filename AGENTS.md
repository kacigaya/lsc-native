# lsc-native

Native, privacy-focused Android replacement for the LSC Smart Connect app.
Kotlin, Jetpack Compose, Material 3. Local network control only. No account, no
telemetry. One approved exception to "no cloud": the optional vendor-account
import in `core/export/` contacts `https://a1.tuyaeu.com/api.json` once, when
the user enters credentials and presses sign-in (v0.3.0, user-approved).

## Environment facts (verified on this host)

- Java: OpenJDK 21 (`/usr/bin/java`). Gradle JVM toolchain 21; app targets JVM 17.
- Gradle: use the committed wrapper only (`./gradlew`, 9.6.1). AGP 9.5.3 requires Gradle 9.6+; the system Gradle at `~/gradle/latest` (8.13) is too old for this project.
- AGP 9.5.3 with built-in Kotlin (`org.jetbrains.kotlin.android` removed); Kotlin 2.2.20 through the compose, serialization, and jvm plugins; compileSdk 37, targetSdk 36; Compose BOM 2026.09.00 with an explicit material3 1.5.0 pin.
- Android SDK: `~/android-sdk` with `platforms;android-36`, `platforms;android-37.0`, `platforms;android-37.2`, `build-tools;35.0.0`, `build-tools;36.0.0`, `platform-tools`.
- `LD_LIBRARY_PATH` on this host carries an incompatible `libstdc++`. Prefix every Gradle, aapt2, and SDK tool invocation with `env -u LD_LIBRARY_PATH`. Without it, `aapt2` crashes with `GLIBCXX_3.4.29 not found`.
- Build: `env -u LD_LIBRARY_PATH ANDROID_HOME=$HOME/android-sdk ./gradlew assembleDebug`
- Unit tests + lint: `env -u LD_LIBRARY_PATH ANDROID_HOME=$HOME/android-sdk ./gradlew test :app:lintDebug`
- No adb/emulator: platform-tools binaries are x86_64 on this aarch64 host. Validation is JVM unit tests plus lint and APK build only.
- Google's Android CLI: `~/.local/bin/android` (v1.1.16919734), always with `--no-metrics` (without it the CLI uploads usage data to Google). `preview list` works when run from the `app/` directory. `preview render` FAILS on this host: the preview pack's layoutlib natives (`~/.android/cli/packs/.../preview/layoutlib`) are x86-64 only. `@Preview` images render in Android Studio, not here.
- Git commits: Conventional Commits, no AI attribution.

## Layout

- `core/` — pure Kotlin JVM module. Tuya/ThingClips LAN protocol, discovery, DPS models, crypto. No Android imports. All protocol logic is unit-tested here.
- `app/` — Android application. Compose UI, DataStore persistence, Android Keystore for secret wrapping, scheduling.
- `analysis/` — reverse-engineering workspace (gitignored). Decompiled sources of the vendor XAPK live under `analysis/jadx-src/`, findings under `analysis/findings/`. Never copy vendor code into `core/` or `app/`: the implementation is written from scratch against documented protocol behavior.

## Conventions

- No comments in source code. Self-explanatory names, small functions.
- No speculative abstractions. Standard library and AndroidX platform APIs first.
- Dependencies are curated in `gradle/libs.versions.toml`. Ask before adding any dependency.
- Secrets (device local keys) are stored wrapped by an Android Keystore AES-GCM key. Never log them, never write them outside `app/` storage.
- Permissions allowed: `INTERNET`, `CHANGE_WIFI_MULTICAST_STATE`, and `RECEIVE_BOOT_COMPLETED` (scene schedule restore after reboot). All three are required and documented in README.md; nothing else may be added without a recorded justification.
- Every outbound network request in this app goes to a LAN address, except the single approved vendor-account import endpoint above. Any other non-LAN endpoint is a defect. `PrivacyGuardTest` enforces this.
