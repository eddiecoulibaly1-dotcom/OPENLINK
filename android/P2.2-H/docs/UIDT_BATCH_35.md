# Run 33 / Batch 35 — transient disk-space preflight for resumable replacements (2026-12-02 UTC)

## Scope
Batch 34 counted completed payloads and persisted partials in the logical cache quota, but did not model physical free-space needed while an old .bin and its replacement .resume.part coexist. Concurrent reservations could also overbook filesystem space because only the logical cache quota was shared.

## Changes
- Added DownloadDiskSpacePolicy with a 16 MiB safety margin and an explicit projection of old target bytes plus the incoming bounded representation.
- The persisted partial prefix is counted exactly once: additional free space is the remaining bytes after the larger of partialPrefix and replacementBytesAlreadyWritten.
- The coordinator now tracks remaining physical bytes for every active reservation. As a partial grows, its remaining reservation shrinks; as a completed replacement is atomically materialized, already-written target bytes are recognized.
- The cache coordinator clamps negative logical growth to zero when an old cached target is larger than a new request cap; a negative reservation can no longer cancel another transfer's quota.
- WorkManager and UIDT pass a fresh StatFs(directory).availableBytes snapshot into the shared reservation coordinator.
- The filesystem check is a preflight, not a durable block reservation. Other apps/processes can still consume storage after the check; the existing per-chunk storage policy and fail-closed transfer handling remain necessary.
- App version bumped to 0.5.0-alpha.13, versionCode 17.

## Local validation
- Disk-space policy and coordinator cases are included in DownloadCacheCoordinatorTestRunner; the runner now expects 19/19 PASS.
- JUnit policy and coordinator regressions are included in DownloadCacheCoordinatorTest.kt.
- The source verifier requires the new preflight and both platform call sites.
- GitHub model/adapters CI and Android build must both pass before a new APK is claimed.
- No physical Android device/ADB is available; storage pressure, UIDT Task Manager stop/retry and live network acceptance remain untested on hardware.

## Disk accounting model
For an old target of 20 MiB, a persisted prefix of 10 MiB, and a 25 MiB maximum replacement:
- old target remains allocated: 20 MiB;
- partial prefix is already allocated: 10 MiB;
- additional bytes needed: 15 MiB;
- projected overlap peak for the target pair: 45 MiB;
- free-space preflight requirement: 15 MiB + 16 MiB safety margin, plus remaining bytes reserved by other active transfers.

The 10 MiB prefix is not added again to required free space. For active reservations, the coordinator subtracts the maximum of observed partial bytes and observed newly materialized target bytes, never their sum.

## Official Android references
- StatFs.getAvailableBytes() reports filesystem bytes available to applications: https://developer.android.com/reference/android/os/StatFs
- StorageManager.getAllocatableBytes() is an app-allocation preflight and can include space Android may reclaim from caches; it does not itself persist a reservation: https://developer.android.com/reference/android/os/storage/StorageManager
- UIDT Task Manager Stop can terminate the process immediately without onStopJob(); resumable state must remain persistent: https://developer.android.com/develop/background-work/background-tasks/uidt

## Limitations and unchanged safeguards
- The 16 MiB margin is a conservative policy value, not a guarantee that the filesystem cannot fill.
- This is process-local reservation accounting. It does not coordinate other processes or applications.
- No cache partial is automatically deleted; no TLS, proxy, captive-portal, Wi-Fi or operator protection is bypassed.
- Original ProxySafe archive (113 regular files, SHA-256 87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a) remains unavailable for exact path/hash reconciliation. Full import is still not proven.
- No phone installation or physical network/storage test is claimed.
