# Batch 37 — durable cross-process daily data budget

Date: 2026-12-02 UTC  
Branch: `import/full-p2-2-h`

## Delivered

- Replaced the mutable SharedPreferences budget ledger with an app-private durable file ledger.
- Every read-modify-write transaction is serialized by a stable OS-backed `FileChannel.lock()` file. State is written to a temporary file, flushed with `fd.sync()`, then atomically renamed.
- The legacy SharedPreferences values are read only when the new ledger does not yet exist; migration preserves the current day, configured limit, consumed payload bytes and live reservations.
- Existing reservation IDs are idempotent when the requested cap is unchanged. This is important for WorkManager retries after process death: the same WorkRequest UUID can resume its existing reservation rather than fail or reserve twice.
- Updated WorkManager's budget preflight to distinguish an existing reservation for its own work ID from capacity available to a new transfer.
- Corrupt, unsupported-version, symlinked or otherwise unsafe ledger state fails closed (zero available budget / reservation rejected); it is not silently reset.
- The 12-hour stale-reservation TTL remains. Each successful charge or same-ID retry refreshes the reservation timestamp.
- Budget semantics remain limited to OPENLINK transfer payload bytes; this is not a counter of all Android/mobile-network traffic.

## Validation

- Standalone Kotlin/JVM 1.9.0 runner: **22/22 PASS**.
- Includes persistence across new store/context instances, legacy migration, same-ID retry idempotency, day rollover, stale cleanup, corrupt-state refusal, symlink refusal and a barrier-synchronized three-process reservation race. With a 10,000-byte shared limit, exactly two 4,000-byte reservations succeed and the third is rejected.
- Added two JUnit regression tests for durable reload and corrupt-state fail-closed behavior.
- Android Gradle/JUnit CI and APK build are triggered by this commit; final run IDs and artifact details will be recorded after GitHub Actions completes.
- No physical Android device or ADB is available; no on-device process-kill, Android 14/16, Task Manager or network acceptance is claimed.

## Remaining limits / backlog

- The daily budget ledger is now cross-process and durable. The aggregate cache reservation coordinator remains process-local; it needs a corresponding durable/atomic ledger before any multi-process downloader deployment.
- The 12-hour TTL is a conservative cleanup policy, not proof that a transfer is still active. A later refinement should reconcile persisted reservations against WorkManager/JobScheduler state before expiry.
- The original ProxySafe ZIP (113 paths; SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) is still absent from the accessible Library/workspace; full import remains unproven.
- Physical Android installation and real Wi-Fi/mobile/captive-portal/Data Saver/roaming/proxy tests remain pending.

## Safety

No network switching, private scanning, captive-portal bypass, TLS weakening, radio interception, operator circumvention, production changes, signing changes, secret changes or main-branch changes.
