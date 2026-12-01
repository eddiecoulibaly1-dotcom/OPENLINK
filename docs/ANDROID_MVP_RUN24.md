# OPENLINK RF Mobile — Run 24

Date: 2026-12-01

## CI diagnosis

The first Android CI run for PR #5 was:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46682438051

The project structure check and JDK 17 setup passed. The job failed before Gradle, during `android-actions/setup-android@v3`: the action attempted to install the removed SDK package named `tools` and sdkmanager returned `Failed to find package 'tools'`.

This is an SDK setup failure, not an application compilation failure. No APK was produced.

## Workflow correction

The default-branch workflow `.github/workflows/android-ci.yml` was updated on main (commit `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`) to configure the Android setup action with only `platform-tools`. Android platform 35 and build-tools 35.0.0 are installed explicitly in the following step.

This avoids the obsolete `tools` package while retaining the required platform tools.

## MVP UX improvement

The diagnostic MVP now includes a button that opens Android's system Internet connectivity panel via `Settings.Panel.ACTION_INTERNET_CONNECTIVITY`, with a fallback to Wi-Fi settings. The user chooses and authorizes any network in Android's own interface; OPENLINK does not force network changes or bypass captive portals.

## Validation status

- PR #5 structure gate: PASS.
- JDK 17 setup: PASS.
- Android SDK setup: FAILED due to obsolete `tools` package in setup action.
- Gradle setup: not reached.
- Unit tests: not reached.
- `assembleDebug`: not reached.
- APK artifact and checksum: not produced.
- Physical-device test: not performed.

The next PR synchronization is intended to rerun the corrected workflow. A successful APK is not claimed until the new run passes and its artifact is downloaded and checksum-verified.

## Safety and technical boundaries

The app reads the Android-selected default network, displays Android's Internet validation and metering capabilities, and offers a user-mediated route to Android's connectivity panel. It does not scan private Wi-Fi, connect without consent, evade network access controls, decrypt traffic, or generate Internet from ambient radio signals.
