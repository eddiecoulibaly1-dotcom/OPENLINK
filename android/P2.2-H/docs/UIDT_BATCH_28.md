# OPENLINK RF Mobile — Batch 28: UIDT start preflight

Date: 2026-12-02 (UTC)

## Finding

The alpha.8 JobService posted its UIDT progress notification before checking that JobScheduler had supplied the exact constrained `JobParameters.network`. If that network was unexpectedly null, `onStartJob()` returned `false` after publishing an ongoing notification. That could leave a misleading progress notification for a transfer that never started.

## Change

- Added the pure `UidtJobStartPolicy` to make notification permission and the presence of the JobScheduler-provided network explicit prerequisites.
- Moved both checks ahead of `setNotification()` and ahead of registering the job as active.
- The UIDT service still refuses to substitute `ConnectivityManager.activeNetwork` when `params.network` is absent.
- Missing/blank/overlong URL and invalid size metadata now fail with a persisted status before a notification is created.
- The transfer uses the exact non-null `boundNetwork` returned by JobScheduler.
- Added four JUnit cases and a standalone model runner.
- Extended `verify_source.sh` to enforce that network/notification preflight precedes the first progress notification.

## Validation

- CI standalone Kotlin/JVM policy runner: 4/4 PASS.
- CI shell-script syntax validation: PASS.
- Android Gradle `testDebugUnitTest` and `assembleDebug`: PASS in Run 14 (`46798796529`) with JDK 17, SDK 35 / Build Tools 35.0.0 and Gradle 8.9.
- Model/adapters Run 14 (`46798796841`): SUCCESS, 281 PASS output lines including the new 4/4 UIDT preflight runner; pinned OkHttp tests and Worker/transport stub compilation also passed.
- Artifact `15566040729`, ZIP SHA-256 `6ef7b77dfd63ab281f0da0c7c07d9f9bbabf3be133256c4de5112bb58739912d`. Downloaded ZIP integrity PASS.
- APK size 9,211,312 bytes; embedded and independently calculated SHA-256 `7633524701c36cbf9eb1aed7c071c7f47b5a5cf87f112270dbd9e01e449ab5f0`; APK ZIP integrity PASS; manifest, DEX and resources present.
- Verified delivery: `OPENLINK_RF_Mobile_P2.2-H_0.5.0-alpha.9_Run14.apk` and adjacent `.sha256`.
- No physical Android device/ADB was available; notification behavior and Task Manager stop/retry still need Android 14+ / Android 16 device acceptance.

## Safety

No network selection, routing, proxy, TLS, DNS, permission, or data-budget policy was weakened. The service still requires the exact JobScheduler-selected Network, and all transfers remain user-confirmed, HTTPS-only and capped.
