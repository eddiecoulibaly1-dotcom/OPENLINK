# P2.2-H source import — Batch 08

Date: 2026-12-01 (UTC)

## Files imported

- `app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt`
- `scripts/DownloadCacheQuotaTestRunner.kt`
- `scripts/run_download_quota_tests.sh`

All paths were confirmed absent before import. The model computes an eviction plan only; it does not delete files or start a transfer.

## Exact-source verification

Original archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

Read-back Git blob SHA values match exactly:

| File | Git blob SHA |
|---|---|
| DownloadCacheQuota.kt | `173ae1c2fc733eff8ae329cee76980dde269128b` |
| DownloadCacheQuotaTestRunner.kt | `8bb4f8e8f553d88339f542620a72ef42f798a877` |
| run_download_quota_tests.sh | `65ad501848d9b595c5685fc0e166d3fd056bad2f` |

## Validation

- Standalone local Kotlin/JVM runner: **7/7 PASS**.
- Not Android Gradle/JUnit, not integrated with a real cache/worker, and not an on-device storage test.

## Policy model

- Maximum total cache: 100 MiB.
- Maximum count: 10 `.bin` files.
- Maximum incoming item: 25 MiB.
- Existing target is excluded from eviction and replacement does not count as an additional file.
- The planner returns candidate eviction files in ascending `lastModified()` order; this is **oldest-modified**, not a true access-time LRU. A follow-up should use explicit access metadata before claiming LRU.
- Actual file deletion, disk accounting race handling and transfer integration remain out of scope.

## Import count

Batch 08 adds 3 files; total is **32/113 files (28.3%)**, 81 remaining. Full Android project still lacks the root Gradle configuration and other required source/resources.

Next: inspect/import LocalContentCache and resume-protocol components as separate batches, review path/atomicity/retention behavior, then integrate only after full-project assembly and CI.
