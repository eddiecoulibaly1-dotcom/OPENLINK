# Batch 38 — durable aggregate cache reservations across processes

Date: 2026-12-02 UTC  
Branch: `import/full-p2-2-h` (batch staged from `work/batch38-ledger-tests` after read-back and local checks)

## Delivered

- Added `DownloadCacheReservationLedger`, an app-private persistent ledger for aggregate cache reservations.
- Production WorkManager and UIDT call sites place the ledger under `applicationContext.filesDir/openlink_cache_reservations`; it is deliberately outside the evictable `cacheDir` payload directory. The coordinator keeps a cache-directory default only for isolated JVM tests.
- A stable global `FileChannel.lock()` serializes read/modify/write transactions across processes.
- Each live reservation holds a second stable per-target OS file lock for the complete lease. The lock is keyed by SHA-256 of the canonical cache-directory + target path.
- The reservation record is persisted with a temporary properties file, `fd.sync()`, and atomic replacement before a lease is returned.
- A new transaction probes every persisted reservation lock. A free lock proves that the prior owner no longer holds the lease; the stale record is then pruned. A live lock remains protected. No time-based TTL is used for cache reservations.
- WorkManager and UIDT continue to use the same `DownloadCacheCoordinator` API; the aggregate 100 MiB / 10-file quota and transient-disk reservations now include live leases from other processes.
- Release removes the persistent record under the global lock, then releases the per-target lock. Commit validates quota and removes the record atomically before releasing its lock.
- Corrupt/unsupported-version state, symlinked ledger paths, invalid canonical paths, or I/O errors fail closed.
- Stable lock files are retained intentionally to avoid inode-split races. They are small and are not payloads counted against the cache quota.

## Validation

- Local Kotlin/JVM 1.9.0 run against the exact implementation and model runner: **24/24 PASS**.
- Existing 19 quota/coordinator cases remain green.
- Added a real child-JVM case: same destination remains BUSY while the child owns its lease; after forcible child-process termination, the next transaction prunes the stale record and reacquires the destination.
- Added a second child-JVM case: one child reserves 25 MiB, three parent-process reservations consume the remaining 75 MiB, and a fifth reservation is rejected by the shared 100 MiB cap. After killing the child, the next transaction recovers the stale 25 MiB capacity.
- Added fail-closed tests for a corrupt/unknown-version ledger and a symlinked ledger directory, plus a check that production can keep ledger state outside the evictable payload directory.
- GitHub Android Gradle/JUnit and model/adapters workflows are triggered by the final fast-forward to `import/full-p2-2-h`; results and APK verification will be recorded in the root import status after they complete.

## Version

- `0.5.0-alpha.16`
- `versionCode = 20`
- `minSdk = 29`, `compileSdk = 35`, Java/Kotlin target 17.

## Remaining limits

- Stale reservations are reconciled on the next ledger transaction by checking OS lock ownership. There is no automatic retry of a UIDT job stopped by the user; Android prevents that job from being rescheduled after Task Manager Stop.
- The 16 MiB `StatFs` safety margin remains a preflight, not a physical disk-block reservation; other applications can consume storage after the check.
- Stable per-target lock files are deliberately not garbage-collected yet.
- The daily payload budget and aggregate cache quota are now separate durable cross-process ledgers. The daily budget counts OPENLINK payload bytes only, not all phone traffic.
- No physical Android device or ADB is available. Android 14/16 runtime, Task Manager Stop, notification, reboot, storage-pressure, Wi-Fi/mobile and carrier acceptance are not claimed.
- The original ProxySafe 113-file ZIP is still absent from the accessible workspace. Expected SHA-256 remains `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`; full archive path/hash reconciliation remains unproven.

## Safety

No automatic network switching, private-network scanning, captive-portal bypass, TLS weakening, radio interception, operator circumvention, or claim that ambient radio waves create Internet access. No changes to `main`, production, signing, release configuration or secrets.


## Final staging-branch integration

- The batch was fast-forwarded into `import/full-p2-2-h` from the isolated work branches; the pre-report branch head was `30c9250ea9ee6adf1c8668856eef19aeeea42e94`. `main` was not modified.
- Production WorkManager and UIDT call sites pass `File(applicationContext.filesDir, "openlink_cache_reservations")` and `File(appContext.filesDir, "openlink_cache_reservations")` respectively, so the ledger itself is outside the evictable payload directory.
- Expanded local model runner: **24/24 PASS**, including corrupt-state refusal, symlinked-ledger refusal and explicit filesDir/payload-directory separation.
- Read-back checks confirm the new source, coordinator, both production call sites, test runner, source verifier, report and `0.5.0-alpha.16` Gradle version are present on the staging branch.
- The GitHub commit-status endpoint currently returns no status contexts and the available commit-workflow lookup returns no push-run records. Therefore no new Android CI result or alpha.16 APK is claimed yet; the last fully verified APK remains alpha.15.
