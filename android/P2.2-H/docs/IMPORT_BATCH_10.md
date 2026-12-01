# P2.2-H cache fix — Batch 10

Date: 2026-12-01 UTC

## Defect reproduced and fixed

Batch 09 review demonstrated that an expired, unpinned entry could be pinned before another pruning call, bypassing its TTL. The fix calls `pruneExpired(clock())` in `pin()` before looking up the record, so expired entries are deleted and cannot be rescued.

## Files patched

- `app/src/main/java/com/openlinkrf/mobile/LocalContentCache.kt`
- `scripts/LocalContentCacheTestRunner.kt`

This is a follow-up patch to the exact archive files imported in Batch 09; the archive source hashes remain recorded in that report. The updated read-back Git blob SHA values match the locally patched files:

| File | Patched Git blob SHA |
|---|---|
| LocalContentCache.kt | `3bbefdd6db02a765114abfd56a9282c145c4c866` |
| LocalContentCacheTestRunner.kt | `d64b7de0b48bf817cca41e92ad3b6657c45a875f` |

## Regression coverage

New deterministic test: create an item with TTL 100 at time 1000; use cache clock 1101; attempt pin. It must return false, remove the entry from the index, and remove the payload.

- Local Kotlin/JVM cache suite: **19/19 PASS**.
- Local shell helper: **19/19 PASS**.
- The test is not Android Gradle/JUnit and not an on-device storage test.

## Limitations

- No Android Gradle project integration or storage-device test yet.
- Cache methods are not synchronized; Android integration must serialize cache operations (e.g., one worker/mutex) before concurrent use.
- Failed delete/clear operations can leave orphan files; quota and disk accounting should be reconciled when integrating with real storage.
- No network fetching in this module.
