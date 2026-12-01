# OPENLINK RF Mobile — APK bootstrap status

Date: 2026-12-01

## Delivered in this branch

A standalone Android diagnostic MVP was added at `android/OPENLINK-Demo/` to provide a first installable application without waiting for the full P2.2-H source import.

Files:
- `settings.gradle.kts`
- root `build.gradle.kts`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/openlinkrf/mobile/MainActivity.kt`

The MVP uses Android's `ConnectivityManager` and `NetworkCapabilities` to display:
- active transport (Wi-Fi, cellular, Ethernet, other);
- Android-reported Internet capability;
- Android validated-network capability;
- metered / not-metered status;
- roaming status for cellular networks;
- whether a VPN transport is present.

It listens to the default network callback while the activity is started and unregisters it when stopped. It does not scan for private networks, force network selection, bypass captive portals, or claim to create Internet access.

## APK build workflow

`.github/workflows/android-debug-apk.yml` builds this standalone project with:
- JDK 17;
- Android SDK platform 35 / build-tools 35;
- Gradle 8.9;
- `testDebugUnitTest` and `assembleDebug`;
- an uploaded `app-debug.apk` artifact with SHA-256 checksum.

Workflow URL:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/workflows/android-debug-apk.yml

## Current verification status

- Source files and workflow committed to `import/full-p2-2-h`.
- GitHub file API read-back confirms the workflow file exists.
- No Android SDK, Gradle, or ADB is installed in the local execution container.
- No successful GitHub Actions build result or APK artifact has yet been verified in this report.
- Therefore this is an implemented MVP source project, **not yet a delivered APK**.

## Next acceptance criteria

1. GitHub Actions build succeeds.
2. Artifact contains a non-empty `app-debug.apk` and SHA-256 file.
3. APK is downloaded and its checksum verified.
4. APK installs on a physical Android phone.
5. Live Wi-Fi, cellular, metered, roaming and validated-network states are checked on-device.

The full P2.2-H engine remains separate and is not represented as imported into this branch's Android project.
