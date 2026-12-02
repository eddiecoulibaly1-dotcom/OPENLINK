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

- Standalone Kotlin/JVM policy runner: 4/4 PASS (local).
- Shell syntax validation: PASS.
- Android Gradle `testDebugUnitTest` and `assembleDebug`: triggered by the branch commit; results must be checked before declaring the new APK available.
- No physical Android device/ADB was available; notification behavior and Task Manager stop/retry still need Android 14+ / Android 16 device acceptance.

## Safety

No network selection, routing, proxy, TLS, DNS, permission, or data-budget policy was weakened. The service still requires the exact JobScheduler-selected Network, and all transfers remain user-confirmed, HTTPS-only and capped.
