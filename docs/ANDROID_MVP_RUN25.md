# OPENLINK RF Mobile — Run 25

Date: 2026-12-01

## Verified repository / baseline

- PR #5 remains open and draft, branch `feature/android-diagnostic-mvp`, base `main`.
- Last verified PR head before this report: `51b2cac03be90d19022c64432eeee19ff5866e25`.
- Run 23 `46694308842` remains successful for the earlier diagnostic MVP version 0.1.0.
- Verified artifact ID `15513186600`, artifact ZIP digest `b7041633d76598a800b322154a4850acdf8070a230a0176e7b6b91b628ae43a9`, expires 2026-12-31.
- APK SHA-256 `da42af7c99c60ff854327ac7756664d883db3ec66a625d72541bb3cfbfd0453c`, 2,375,697 bytes, checksum matched the extracted file and APK structure inspection passed.
- No device/ADB available; physical installation and live connectivity are still unverified.

## Run 25 implementation: contextual data-saving advice

Version bumped to 0.2.0 (versionCode 2). Added pure Kotlin `NetworkAdvisor` and UI integration. Advice covers:
- no active connection (user chooses authorized network in Android);
- no INTERNET capability / captive portal;
- Internet not validated by Android;
- cellular roaming unknown (check operator costs before large transfer);
- metered or unknown network (prefer small transfers and defer large ones to a confirmed unmetered connection);
- validated and unmetered (favorable for economical use, not a speed guarantee);
- VPN detected (inform user that it may affect route/performance; no automatic disable).

Added `NetworkAdvisorTest` with seven JUnit scenarios.

Commits in this PR branch:
- `e6b30fb653b56e2a25a73b8551d9c31a94084c4d` — advisor model
- `207a2bb8f3c0e33010a5e1bddacf3456ba26d714` — tests
- `713ce8a17b2d99d0f869a0a2b56080e5cd99d2ea` — UI integration (first edit)
- `8b79ff5692606d613e47facaff7153070b5133b2` — version 0.2.0
- `ed9692941051ff34592c208446dcb1cbf6682429` — README
- `51b2cac03be90d19022c64432eeee19ff5866e25` — corrected UI wiring for offline and connected states

A local Kotlin 2.0 harness exercising the recommendation scenarios passed 7/7. It is a separate logic harness and is not a substitute for the Android Gradle/JUnit job.

## CI

Run `46708412315` for head `51b2cac03be90d19022c64432eeee19ff5866e25`:
- project-detection job passed;
- SDK setup and Gradle 8.9 setup passed;
- `testDebugUnitTest assembleDebug`: PASS;
- APK verification/checksum: PASS;
- artifact upload: PASS.

Completed Run 29 artifact:
- Artifact ID: `15519382473`.
- Name: `OPENLINK-RF-Mobile-diagnostic-debug-apk`.
- Artifact ZIP SHA-256: `6064f6f55f70ba9c25804077345f494d22255f29df926e2c95bb20cb89ed7c06`.
- Artifact expires: 2026-12-31T17:55:24Z.
- Extracted APK: 2,379,157 bytes.
- APK SHA-256 (verified against artifact checksum): `d63e231abb8cfe1defed7ceceb39eba1ef3ea796d04ae858de16f93bd333c394`.
- APK archive inspection found AndroidManifest.xml, DEX files and resources.arsc.
- This build was downloaded from the GitHub Actions artifact, checksum verified, and copied to the working runtime as `/mnt/data/OPENLINK_RF_Mobile_0.2.0.apk`.



## Fresh Android guidance reviewed

- Connectivity callbacks and `NetworkCapabilities` are the appropriate way to observe the Android-selected network; `NET_CAPABILITY_NOT_METERED` should drive data-saving decisions rather than assuming Wi-Fi is always unmetered.
- UIDT jobs are appropriate for long, user-initiated transfers on Android 14+; they need explicit constraints and persistent resumable state. WorkManager remains suitable for short, interruptible work, but Android 16 can impose job runtime quota restrictions on long-running WorkManager/foreground-service-backed workers.

Official documentation:
- Connectivity: https://developer.android.com/training/monitoring-device-state/connectivity-status-type
- UIDT: https://developer.android.com/develop/background-work/background-tasks/uidt
- Long-running WorkManager: https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running
- Android 16 behavior: https://developer.android.com/about/versions/16/behavior-changes-all

## Full engine import blocker (P0)

The full P2.2-H source is still not in `main`. Issue #3 was refreshed with the verified 0.1.0 APK milestone and current 0.2.0 CI state. The binary archive cannot be uploaded directly through the GitHub connector, and direct Git push remains blocked by DNS/network resolution. No full-engine import/build is claimed.

## Next acceptance criteria

1. Verify Run `46708412315` and artifact.
2. Download/checksum version 0.2.0 APK if the build succeeds; provide it to the user.
3. Physical phone install and compare displayed states against Android settings.
4. Continue full-engine import attempt and P0.2 authorized-network test plan.
