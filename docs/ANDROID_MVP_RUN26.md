# OPENLINK RF Mobile — Run 26

Date: 2026-12-01

## Current branch and CI

- PR #5 remains draft, base `main`.
- Version 0.3.0 code is staged in `feature/android-diagnostic-mvp`.
- Latest source commit for this feature: `d50467144abb8f5bf42c5f7bba9691e95a286cce` (probe disclosure correction).
- Documentation commit: `b0074f7db71686ce780d79f7dfc4364448dff6e9`.
- Android CI Run 38 `46709517258` started for the source commit; project detection passed, build job is in progress. Verified v0.3 artifact:
- Artifact ID `15522440283`, name `OPENLINK-RF-Mobile-diagnostic-debug-apk`.
- Artifact ZIP SHA-256 `2f61c4200e783502a1fbf8c24965473600387d3aae99940c00cf2c9adb8a6ec9`; expires 2026-12-31T18:01:13Z.
- APK size 2,389,665 bytes; SHA-256 `f6e7d3b438f50ded0135ee71ef9f5e33ffcc5719be8592cf1cb7bb55a53a9286`.
- Artifact was downloaded, internal SHA-256 matched, and APK ZIP structure (manifest, DEX, resources) inspected.
- Local delivery file `/mnt/data/OPENLINK_RF_Mobile_0.3.0.apk` plus checksum created.
- Run 29 `46708412315` v0.2.0 succeeded and its APK is verified; it remains available as the previous version.

## Implemented in 0.3.0: user-consented HTTPS reachability probe

New `HttpsConnectivityProbe.kt`:
- Fixed endpoint: `https://connectivitycheck.gstatic.com/generate_204`.
- Runs only after user presses the button and confirms the disclosure dialog; never runs on launch or in the background.
- GET request, 8-second connect/read timeouts.
- TLS certificate validation remains enabled; no proxy/TLS bypass.
- Redirects are not followed; 3xx response is reported as portal/filter suspect.
- HTTP 204 is reported only as reachability to this specific test endpoint, not as a speed test or proof every website works.
- Unexpected HTTP response, timeout, TLS error, and network error are separated.
- `INTERNET` permission added; no runtime prompt is needed for this normal permission. `ACCESS_NETWORK_STATE` retained. No scan/location permission.

Privacy disclosure in the UI and README now states that the endpoint may receive the device's public IP and ordinary request metadata. OPENLINK sends no user content deliberately. This endpoint is hosted by Google and the probe may fail if a network blocks it; the user may cancel.

## Validation

- 12/12 local Kotlin policy/classification harness checks passed: 7 NetworkAdvisor cases and 5 HTTPS response classification/endpoint cases.
- This is a standalone Kotlin logic harness, not a Gradle/JUnit or Android-device test.
- Run 38 completed successfully: JUnit, assembleDebug, APK checksum and artifact upload all PASS.
- No physical phone/ADB accessible; installation and live network behavior remain unverified.

## Fresh official research

- Android's platform connectivity monitor uses 204 probes and includes the Google connectivity-check endpoints in its source; this supports the chosen lightweight pattern but is not a guarantee that the endpoint is always reachable: https://android.googlesource.com/platform/frameworks/base/+/a1474266bf1d563cc9fbc42ca875a8fba2140ed9/services/core/java/com/android/server/connectivity/NetworkMonitor.java
- Samsung Knox documents the same connectivity-check endpoint family for Android validation: https://docs.samsungknox.com/admin/fundamentals/kbas/kba-1202-how-to-disable-the-internet-connectivity-check/
- Android app network-state guidance: https://developer.android.com/develop/connectivity/network-ops/reading-network-state

## Remaining priorities

1. Verify Run 38; fix CI if needed; obtain, checksum and inspect v0.3.0 APK.
2. P0.1: physical install and validation on phone (device unavailable here).
3. P0 full engine: import 113-file ProxySafe archive to GitHub and run full-engine CI. Still blocked by connector binary-upload limitation and container DNS failure for GitHub. Issue #3 remains open.
4. P0.2: authorized-network test matrix (portal, Wi-Fi/cellular, metered, roaming, proxy, HTTPS, interruptions).

Safety: the probe is user-initiated and consented, uses ordinary HTTPS with certificate checks, and does not force network selection, bypass portals, decrypt, or create Internet.
