# P2.2-H source import — Batch 09

Date: 2026-12-01 UTC

## Files imported

Exact archive files:
- `app/src/main/java/com/openlinkrf/mobile/LocalContentCache.kt`
- `scripts/LocalContentCacheTestRunner.kt`

Repository helper added outside the 113-file source archive:
- `scripts/run_local_content_cache_tests.sh`

The cache is local-only: it stores caller-selected text; this module does not fetch content, connect to networks, or change network settings.

## Exact-source verification

Reference archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

GitHub read-back blob SHA values match the archive files:
| File | Git blob SHA |
|---|---|
| LocalContentCache.kt | `7c540751c194d4d963291bf05a099697acaaef84` |
| LocalContentCacheTestRunner.kt | `8860e8cfaf11dced0a36bb52775727e166d14eb5` |
| run_local_content_cache_tests.sh (extra helper, not archive source) | `0d8a17f52498e2e1d8089fb8b74f9e3f1aa79eb6` |

## Validation

- Kotlin/JVM standalone runner: **18/18 PASS**.
- Shell helper rerun: **18/18 PASS**.
- These are local Kotlin/JVM checks, not Android Gradle/JUnit or on-device tests.

## Cache behavior reviewed

- Default private text cache: 5 MiB total, 40 entries, 1 MiB per entry, 30-day TTL.
- Content IDs use SHA-256 of normalized title + NUL + body; reads verify content hash and remove corrupted payloads.
- Metadata index uses atomic replace when supported; fallback is a normal replace.
- LRU-like ordering uses recorded access timestamps from read/save; pinned entries are exempt from expiry/eviction.
- No networking, SSID/IP/MAC/location collection or network-selection actions in this module.

## Review finding — follow-up fix required

A deterministic regression reproducer found that `pin(id, true)` does not prune expired entries before pinning. If called after TTL expiry but before another pruning operation, it can rescue an expired entry indefinitely. Reproducer: entry saved at 1000 with TTL 100; pin at 1101; `pruneExpired(1101)` removes 0 and the entry remains. Batch 10 will patch `pin()` to prune at the supplied/current clock before looking up the record and add regression coverage.

## Import count

Batch 09 adds **2/113 exact archive source files**, advancing the archive ledger from 32 to **34/113 (30.1%)**, 79 remaining. The test helper is an extra repository file and does not count toward archive progress. Full Gradle project remains incomplete.
