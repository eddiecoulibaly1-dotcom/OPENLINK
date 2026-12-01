# OPENLINK RF Mobile — Run 24

Date: 2026-12-01

## CI diagnosis and correction

The first Android CI run for PR #5 was:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46682438051

The project structure check and JDK 17 setup passed. The job failed before Gradle, during `android-actions/setup-android@v3`: the action attempted to install the removed SDK package named `tools` and sdkmanager returned `Failed to find package 'tools'`.

This was an SDK setup failure, not an application compilation failure.

The default-branch workflow `.github/workflows/android-ci.yml` was corrected on main:
- Commit: `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`
- The setup action now installs only `platform-tools`.
- Android platform 35 and build-tools 35.0.0 are installed explicitly afterwards.

## MVP UX improvement

The diagnostic MVP includes a button that opens Android's system Internet connectivity panel via `Settings.Panel.ACTION_INTERNET_CONNECTIVITY`, with a fallback to Wi-Fi settings. The user chooses and authorizes any network in Android's own interface; OPENLINK does not force network changes or bypass captive portals.

## Successful build and APK artifact

The corrected PR validation completed successfully:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46693749882

Run number: 22
Run ID: `46693749882`
Head commit: `6904fa039f42ea0a17f36549b8c8a94b1f739671`

Verified successful steps:
- Project structure gate: PASS.
- JDK 17 setup: PASS.
- Android SDK setup: PASS.
- Android platform 35 / build-tools 35.0.0 installation: PASS.
- Gradle 8.9 setup: PASS.
- `testDebugUnitTest assembleDebug`: PASS.
- APK existence and SHA-256 calculation: PASS.
- Artifact upload: PASS.

Artifact:
- Name: `OPENLINK-RF-Mobile-diagnostic-debug-apk`
- Artifact ID: `15512901872`
- Size: 761,073 bytes (ZIP artifact).
- GitHub artifact digest: `sha256:6e8aa355a93f04e9d56b25da39910504929bf175d96d4f4f46983cab15292942`
- Expiry: 2026-12-31T16:40:57Z.

The artifact was downloaded and independently inspected in the working environment. It contains exactly `app-debug.apk` and `SHA256SUMS.txt`.

APK size: 2,375,697 bytes.
APK SHA-256:
`4a219686cb663f27e4db4bb6a49c53a3ad0ac3f182aa8ca4e62c1c391ef6954c`

The embedded checksum matches the extracted APK byte-for-byte. The APK archive includes `AndroidManifest.xml`, `classes.dex` and `resources.arsc`.

## What is not yet validated

- APK installation on a physical Android device.
- Live Wi-Fi, cellular, metered, roaming and captive-portal behavior on the user's phone.
- Real HTTPS diagnostic or data-transfer features; this build is diagnostic-only and intentionally does not request the INTERNET permission.
- Full P2.2-H engine import/build.

## Safety and scope

The app reads the Android-selected default network, displays Android's Internet validation and metering capabilities, and offers a user-mediated route to Android's connectivity panel. It does not scan private Wi-Fi, connect without consent, evade network access controls, decrypt traffic, or generate Internet from ambient radio signals.

## Next acceptance criteria

1. Install the verified Debug APK on a physical Android phone.
2. Validate the diagnostic display on authorized Wi-Fi and cellular networks.
3. Exercise portal-captive, metered, roaming and VPN states where available.
4. Add HTTPS diagnostics and data optimization only after the user-facing consent and network policy are implemented.
5. Continue the independent P2.2-H source-import blocker; this MVP does not replace the full engine.
