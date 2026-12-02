# OPENLINK RF Mobile — Batch 23: Android UIDT integration

Date: 2026-12-02 (UTC)

## Scope

Implemented a real Android 14+ JobScheduler User-Initiated Data Transfer path for long downloads explicitly confirmed by the user while the Activity is visible. Short transfers and unsupported/notification-disabled cases continue through WorkManager.

## Implementation

- UidtTransferEligibilityPolicy.kt selects UIDT only for a confirmed transfer with a 5 MiB+ user-selected cap, API 34+, a visible Activity and enabled notifications. Invalid/unconfirmed requests are rejected; all other supported cases use WorkManager.
- UidtDownloadScheduler.kt schedules JobInfo.Builder.setUserInitiated(true), supplies a conservative upper-bound byte estimate from the user's hard cap, applies an unmetered or non-roaming network constraint, battery/storage constraints and exponential backoff.
- OpenLinkUidtDownloadJobService.kt declares the real JobService lifecycle, posts setNotification() immediately, runs work asynchronously, updates transferred bytes and notification progress, calls jobFinished(), and records JobParameters.stopReason in onStopJob().
- UidtDownloadRunner.kt reuses the same DownloadEngine, strict HTTPS/public-address validation, proxy policy, ETag resume store, daily byte-budget ledger and cache quota as WorkManager. It does not create a separate weaker HTTP path.
- MainActivity.kt requests POST_NOTIFICATIONS only when a long UIDT transfer is explicitly confirmed; denial falls back to WorkManager. The user can inspect the persisted UIDT state in the app.
- Manifest declares RUN_USER_INITIATED_JOBS, POST_NOTIFICATIONS and a non-exported service protected by BIND_JOB_SERVICE.
- App version bumped to 0.5.0-alpha.2 (versionCode 6).

## Network and privacy policy

- UIDT is never scheduled at app launch or from a background timer. It is scheduled only after the user confirms a specific HTTPS URL and cap from the visible Activity.
- Default UIDT network constraint is unmetered. If the user explicitly permits metered data, the job constraint is NOT_ROAMING; the runner still rechecks Android VALIDATED, roaming, Data Saver, battery, storage, DNS, public-address and system-proxy policies before and during transfer.
- The user-selected maximum is passed to JobScheduler as a conservative upper-bound estimate, not claimed as an observed Content-Length or measurement. The HTTP engine enforces the same hard byte cap.
- UIDT notification is mandatory; if notification permission/settings are unavailable, WorkManager fallback is used and disclosed.
- System stops are recorded with stop-reason codes; safe partial state is retained only when the existing strong-ETag resume protocol validates it. A user stop through Android Task Manager can kill the process without onStopJob(), so resume state is persisted independently.
- No Wi-Fi scan, private network discovery, forced routing, captive portal bypass, TLS/proxy bypass or ambient-radio Internet claim is introduced.

## Tests

- Added seven JUnit cases for eligibility routing: confirmed long transfer, missing consent, invalid caps, API <34, short transfer, invisible Activity and disabled notifications.
- Android Gradle CI is triggered by this commit and must pass testDebugUnitTest plus assembleDebug before an APK is declared available.
- Device validation of Android 14/16 UIDT Task Manager, notification, system stop/retry, notification denial and Data Saver remains pending because no physical device/ADB is available in this environment.

## Official Android references

- UIDT guide (updated 2026-11-20): https://developer.android.com/develop/background-work/background-tasks/uidt
- JobService API reference: https://developer.android.com/reference/android/app/job/JobService
- Android 16 JobScheduler quota changes: https://developer.android.com/about/versions/16/behavior-changes-all

## Remaining

- Full 113-file ProxySafe archive import remains incomplete; current Git tree census is tracked separately and is not equated to archive path count.
- Run the Android build and inspect the new alpha APK.
- Validate UIDT on real Android 14+ and Android 16 devices, including Task Manager user-stop behavior.


## Follow-up hardening — persistent last-job status and terminal notification

- The last UIDT Job ID is now stored separately from the Activity saved-state bundle, so a cold app relaunch can still display the last UIDT status.
- Scheduling a newer WorkManager transfer clears the last UIDT pointer to avoid showing a stale UIDT job as the current transfer.
- Completed/failed terminal UIDT notifications are detached as dismissible notifications rather than left marked ongoing.
- MainActivity documentation now distinguishes WorkManager short work from eligible Android 14+ UIDT transfers.
- App version: 0.5.0-alpha.3 (versionCode 7).


## Follow-up — notification Stop action and stricter JobScheduler network request

- The UIDT progress notification now includes an explicit Stop action. A private, non-exported BroadcastReceiver cancels only the corresponding OPENLINK job, records the user cancellation and dismisses its notification.
- onStopJob distinguishes a user-requested cancellation from a system stop: user cancellation is not rescheduled; system stops remain retryable and retain a safe strong-ETag partial.
- JobInfo now uses setRequiredNetwork(NetworkRequest) with NET_CAPABILITY_INTERNET and NET_CAPABILITY_NOT_ROAMING; NET_CAPABILITY_NOT_METERED is added unless the user explicitly allows metered data. The runner still requires VALIDATED and rechecks all transfer policies.
- App version bumped to 0.5.0-alpha.4 (versionCode 8).


## Batch 24 — UIDT network binding and proxy fail-closed

- The JobService passes JobParameters.network to the runner; if JobScheduler supplies no Network, the transfer is not started and OPENLINK does not silently substitute the default network.
- UIDT policy snapshots use ConnectivityManager.getNetworkCapabilities(jobNetwork) and getLinkProperties(jobNetwork), not activeNetwork.
- OkHttp uses Network.getSocketFactory() and Network.getAllByName() for the exact JobScheduler-selected Network. DownloadEngine receives the same network-bound StrictPublicHostResolver, so DNS validation and the TCP socket use one constrained network while HTTPS hostname/SNI validation remains unchanged.
- LinkProperties.httpProxy is checked on the UIDT-selected network. A configured network proxy is rejected before direct transport; the app does not bypass it.
- verify_source.sh now enforces UIDT network-binding and stop-control invariants.
- Added a JUnit regression test proving a configured network proxy is rejected fail-closed.
- App version bumped to 0.5.0-alpha.5 (versionCode 9).


## Batch 25 — Network-bound adapter stub compatibility

- Corrected the SocketFactory import to javax.net.SocketFactory (the JDK package).
- Extended the isolated model-CI Android Network stub with getAllByName() and socketFactory, and the OkHttp stub with Builder.socketFactory().
- This changes only the CI compile stubs; production uses the Android Network API from the Android SDK.
- App version bumped to 0.5.0-alpha.6 (versionCode 10).


## Batch 26 — WorkManager proxy parity and pinned-client test stubs

- WorkManager policy snapshots now inspect LinkProperties.httpProxy on the active default Network and reject a configured proxy before direct transport, matching the UIDT fail-closed rule.
- The isolated OkHttp adapter test script now includes the Android Network stub; the dedicated test OkHttp stub exposes Builder.socketFactory().
- The ConnectivityManager stub now exposes LinkProperties.httpProxy for Worker compilation.
- verify_source.sh checks these invariants.
- App version bumped to 0.5.0-alpha.7 (versionCode 11).


## Batch 27 — Preserve pinned-client constructor compatibility

- Restored the original first positional constructor argument (StrictPublicHostResolver) and added the optional bound Android Network as the second parameter. Existing WorkManager and adapter-test call sites remain source-compatible; UIDT continues to use named boundNetwork/strictResolver arguments.
- App version bumped to 0.5.0-alpha.8 (versionCode 12).


## Batch 28 — UIDT start preflight and notification leak prevention

- Fixed the early-return path that could publish an ongoing UIDT progress notification before confirming that JobScheduler supplied the constrained `JobParameters.network`.
- Added `UidtJobStartPolicy`: notification permission and the JobScheduler-bound Network must both be present before the service registers the job as active or calls `setNotification()`.
- Missing/blank/overlong URL and invalid transfer cap now record a failure status before any progress notification is created.
- Added four JUnit cases and a standalone Kotlin/JVM runner.
- `verify_source.sh` now checks source ordering: network availability and start policy must precede the first progress notification.
- App version bumped to 0.5.0-alpha.9 (versionCode 13).
