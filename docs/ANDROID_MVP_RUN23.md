# OPENLINK RF Mobile — Android MVP Run 23

Date: 2026-12-01

## Implemented

A focused Android MVP has been staged on `feature/android-diagnostic-mvp` and proposed in PR #5.

Project: `android/OPENLINK-Demo/`

- Android application, Kotlin
- minSdk 29 (Android 10+), compileSdk 35, targetSdk 34
- JDK 17 / Gradle 8.9 build configuration
- Active default network observation with `ConnectivityManager`
- Transport, INTERNET, VALIDATED, NOT_METERED, NOT_ROAMING and VPN reporting from `NetworkCapabilities`
- Network callback registered in Activity `onStart`, removed in `onStop`
- Callback consumes the `NetworkCapabilities` object supplied to `onCapabilitiesChanged`, avoiding a synchronous re-query race immediately after `onAvailable`
- No Wi-Fi scan, location, INTERNET, or other unnecessary permissions
- No forced network selection, captive-portal bypass or access-control circumvention

The UI treats missing `NOT_METERED` as metered/unknown and missing `NOT_ROAMING` on cellular as roaming/unknown. It does not falsely label missing capability data as safe.

## Tests performed locally

The pure `NetworkSnapshot` model was compiled with the available Kotlin compiler and exercised with a standalone JVM harness:

- Offline state
- Validated unmetered Wi-Fi
- Cellular with unknown roaming/metering state
- Confirmed non-roaming cellular
- Wi-Fi roaming not applicable

Result: 5/5 model checks passed.

This standalone harness is not a substitute for Gradle/JUnit or Android build validation.

## CI wiring

The main-branch `.github/workflows/android-ci.yml` was updated in commit `4893d5eea73aa2ae02846fbccc7250e1a6639009` to detect and build the full engine and diagnostic MVP independently. The workflow uses JDK 17, Android SDK 35 and Gradle 8.9, runs unit tests and `assembleDebug`, then uploads the APK and SHA-256.

PR #5:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/pull/5

## Not yet verified

- The main-branch Android CI workflow was updated to detect the full engine and standalone MVP independently. The PR head has been updated after that workflow change; the available connector still returns no associated workflow run or commit status, so CI completion remains unverified.
- The local container has JDK 21 and Kotlin compiler, but no Gradle, Android SDK, sdkmanager or ADB.
- No APK has been built, downloaded, checksum-verified or installed.
- No physical Android phone test has occurred.

## Additional review note

Android's current network-state guidance warns against synchronously querying a newly available network from inside the callback because of a race. The app was adjusted to use the capabilities delivered by `onCapabilitiesChanged` for live updates; synchronous `activeNetwork` inspection is limited to initial/manual refresh outside callback handling.

## Acceptance gates

1. GitHub Actions reports success for PR #5.
2. Artifact contains a non-empty `app-debug.apk` and SHA-256 checksum.
3. Artifact checksum is verified after download.
4. Install on a physical Android 10+ device.
5. Compare reported Wi-Fi, cellular, metered, roaming and validated states against Android system settings.

The app is a diagnostic MVP only. It does not create Internet access or convert ambient radio energy/signals into Internet.
