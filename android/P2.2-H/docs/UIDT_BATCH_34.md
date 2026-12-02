# Run 32 / Batch 34 — Resumable partial payloads included in cache quota (2026-12-02 UTC)

## Scope
The shared cache quota previously counted completed `.bin` entries but ignored the actual bytes held by `.resume.part` files. A process death or Task Manager stop can leave a valid resumable partial on disk after the in-memory reservation is lost. Subsequent unrelated downloads could therefore plan against a cache total that omitted those bytes.

## Changes
- `DownloadCacheQuota.plan` now recognizes app-private `.<target>.resume.part` payloads and includes their actual lengths and file slots in the shared 100 MiB / 10-file quota.
- A partial file belonging to the requested target shares that target's replacement slot; the incoming maximum is counted once rather than double-counting its already persisted prefix.
- Partial payloads are never automatic eviction candidates. A completed `.bin` with a sibling partial is also protected, preserving a possible resumable replacement.
- Only completed `.bin` entries without a partial sibling can be selected for least-recently-used eviction.
- Symbolic links are excluded from cache accounting, including links that resolve outside the app-private directory.
- No partial or resume metadata is deleted by quota planning. If orphan partials exhaust the quota, a new reservation fails closed; explicit user discard remains available through the existing discard path.
- App version bumped to `0.5.0-alpha.12` / versionCode 16.

## Local validation
- `DownloadCacheQuotaTestRunner`: **11/11 PASS** (Kotlin/JVM).
- `DownloadCacheCoordinatorTestRunner`: **10/10 PASS** (Kotlin/JVM), including rejection when four orphan 25 MiB partials exhaust the 100 MiB quota.
- Tests also cover same-target partial slot accounting, preservation of a completed file with a partial sibling, LRU behavior and exclusion of an external partial symlink.
- JUnit regression `orphanPartialPayloadsCountAgainstSharedQuota` added to the Android test suite; authoritative JUnit execution and Android Gradle build await GitHub Actions.
- Source verifier now requires the partial suffix, symlink exclusion, partial sibling protection and the new regression cases.
- Local Gradle/Android SDK/ADB are not available in this runtime; no local APK or device validation is claimed.

## Policy and limitations
- Quota counts payload bytes in completed files and persisted partial payloads. Small `.resume.meta` sidecars are not counted as payload bytes.
- Partial files are deliberately not evicted automatically, even when stale. This avoids destroying a valid strong-ETag resume state; an explicit discard or a future separately reviewed age/validity cleanup policy is required.
- The coordinator remains process-local. This batch does not claim inter-process locking or durable reservation state.
- No network switching, private scanning, captive-portal bypass, proxy bypass, TLS weakening, operator-plan bypass or new radio capability was added.
- Original ProxySafe ZIP (113 regular files, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) remains unavailable for exact source path/hash reconciliation. Repository blob counts are not a substitute.
- No physical device/ADB: Android 14/16 UIDT, Task Manager stop/retry, notification, captive portal and live Wi-Fi/cellular acceptance remain pending.

## CI gates
1. Model/adapters workflow: quota runner, coordinator runner, persistent stores, pinned HTTP adapter and Worker/transport stubs.
2. Android workflow: `verify_source.sh`, `testDebugUnitTest`, `assembleDebug`, APK SHA-256 and artifact upload.
3. Download the resulting artifact and independently verify embedded SHA-256 and APK ZIP integrity before publishing any new APK link.

No CI success or new APK is claimed until both workflows finish and the artifact is checked.

## Physical-storage caveat and next backlog

The 100 MiB / 10-file policy is a logical cache-payload quota. During replacement of an existing completed `.bin`, the old file can remain present while the new `.resume.part` grows, until the final atomic move replaces it. The current reservation plan treats that target as one logical replacement slot; it is not a strict upper bound on transient filesystem bytes. `StatFs` low-storage checks remain a separate guard, not a reservation of disk blocks.

Next P2 task: model the old completed file plus the remaining bytes of a target partial explicitly when calculating transient peak disk use, while avoiding double-counting the partial prefix. Add tests for target replacement with old `.bin` + partial at several prefix sizes. Do not delete a valid partial to make a reservation fit.
