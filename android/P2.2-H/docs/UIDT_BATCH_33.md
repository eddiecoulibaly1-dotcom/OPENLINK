# Run 17 / Batch 33 — Shared cache quota reservations (2026-12-02 UTC)

## Scope
WorkManager and Android 14+ UIDT share a canonical-path destination lock, but quota planning across different destinations was independent. Concurrent jobs could each plan against the same free cache capacity and collectively exceed the 100 MiB / 10-file bound.

## Changes
- Added `DownloadCacheCoordinator`, a process-wide reservation ledger keyed by canonical cache directory and destination.
- Both WorkManager and UIDT reserve capacity before invoking `DownloadEngine` and release reservations in `finally` on all exits.
- Reservations account for each active transfer's maximum payload and file-count effect. Existing target replacement reserves only additional bytes; active target paths are protected from eviction.
- Successful downloads commit actual file size under the same coordinator lock. Eligible entries are evicted only after the new file is complete; resume and download metadata are cleared with each eviction.
- HTTP 304 reuse validates the existing file against the user cap and commits its cache accounting before reporting success.
- `DownloadCacheQuota` accepts outstanding reservation totals and protected destinations. It excludes `.bin` symlinks resolving outside the app-private cache directory.
- Added nine standalone concurrency/quota scenarios and nine JUnit tests. Included the coordinator in the combined model suite and Worker stub compilation; source verifier checks reservation ordering.
- App version bumped to `0.5.0-alpha.11` / versionCode 15.

## Local validation
- `DownloadCacheQuotaTestRunner`: **7/7 PASS**.
- `DownloadCacheCoordinatorTestRunner`: **9/9 PASS**, including four simultaneous 25 MiB reservations, fifth-reservation rejection, eviction protecting another active destination, release after failed work, thread exclusivity, path confinement and external symlink exclusion.
- JUnit source syntax compiled against a minimal local JUnit API stub; this is a syntax check, not JUnit execution.
- Worker and UIDT runner sources compiled against minimal local Android/WorkManager/domain stubs; this is a type-shape check, not an Android SDK build.
- `bash -n` passed for the three modified shell scripts.
- Local Kotlin compiler is 1.9.0. Kotlin 2.0.21 model CI, real Android Gradle/JUnit build, APK generation and artifact verification remain CI gates.

## Safety and limitations
- The coordinator is process-local, matching the current default-process manifest. It is not an inter-process or cross-device lock.
- Reservations are not persisted; after process death, the next job recomputes capacity from app-private completed files. Partial transfer recovery remains with the existing resume store.
- No new network permissions, private-network access, scanning, routing changes, captive-portal bypass or operator-plan bypass were added.
- The original ProxySafe archive (113 files, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) remains unavailable for full path/hash reconciliation. Repository tree counts are not a substitute.
- No ADB or physical Android device is available. Wi-Fi/mobile, Android 14/16 UIDT, Task Manager stop/retry, notification, captive portal and real-network acceptance remain untested.

## CI gates
1. Model CI: combined models, persistent stores, pinned HTTP adapter, Worker/transport stubs.
2. Android build: source verifier, `testDebugUnitTest`, `assembleDebug`, APK SHA-256 and artifact upload.

No CI success or new APK is claimed until the runs complete and artifacts are independently checked.
