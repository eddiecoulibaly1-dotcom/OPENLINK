# OPENLINK P2.2-H — Android integration scaffold

Date: 2026-12-02

## Purpose

This integration scaffold makes the imported P2.2-H Kotlin modules buildable as an Android application without claiming that the original 113-file source archive has been fully imported.

The following Gradle, manifest, activity and workflow files are newly authored integration files. They are not counted as byte-exact archive imports.

## Build matrix

- JDK: 17
- Gradle: 8.9
- Android Gradle Plugin: 8.7.3
- Kotlin Gradle Plugin: 2.0.21
- compileSdk / Build Tools: 35 / 35.0.0
- minSdk: 29
- targetSdk: 35
- WorkManager: 2.12.0 (stable release, September 23, 2026)
- OkHttp: 4.12.0

AGP 8.7 requires Gradle 8.9. WorkManager 2.12.0 raises its own minSdk to API 24; OPENLINK's minSdk 29 is above that floor.

## Integrated behavior

- MainActivity observes only the app's Android default network with registerDefaultNetworkCallback.
- Network selection remains user-mediated through Settings.Panel.ACTION_INTERNET_CONNECTIVITY.
- The activity displays Android's VALIDATED, captive-portal, metered, roaming and first-hop bandwidth-estimate state. It does not present first-hop estimates as end-to-end speed.
- The user may enter an HTTPS URL and a hard cap from 1 to 25 MiB.
- A confirmation dialog is required before scheduling.
- WorkManager schedules the bounded transfer. Unmetered is the default; a separate explicit checkbox permits metered but still requires non-roaming.
- The existing downloader enforces HTTPS, public-address checks, proxy fail-closed behavior, byte limits, cache/resume validators and daily budget policy.

## Deliberate limitations

- This first integration uses ordinary WorkManager Worker only. It does not yet implement Android 14+ JobScheduler User-Initiated Data Transfer (UIDT). The 25 MiB per-file cap and short worker call timeout remain in place; long-running transfers must not be advertised until UIDT/foreground notification, stop-reason handling and Android 16 quota behavior are implemented and tested.
- A configured system proxy causes the pinned direct transport to fail closed. OPENLINK does not bypass the proxy. A proxy-aware transport preserving DNS/TLS policy is future work.
- No Wi-Fi scan, location permission, forced network selection, captive-portal bypass, traffic interception, TLS bypass or ambient-radio Internet claim is included.
- WorkManager progress is queried on demand in the Activity. The worker is persistent, but this UI is not a complete download manager.

## Validation

The new openlink-p2-2h-android-build.yml workflow performs:

1. JDK 17 setup.
2. Android SDK 35 / Build Tools 35.0.0 installation.
3. Gradle 8.9 setup.
4. scripts/verify_source.sh safety and structure checks.
5. clean testDebugUnitTest assembleDebug.
6. APK SHA-256 calculation and artifact upload.

The first real Android Gradle build must be confirmed by a successful run of this workflow. No Android SDK/ADB or physical phone is available in the current workspace, so no local APK or device acceptance is claimed.
