# P2.2-H cache hardening — Batch 19

Date: 2026-12-01 UTC

## Defect hardening

Batch 10 prevented pinning expired unpinned entries after a prune attempt, but pruning can fail to persist the index (for example, storage I/O errors). Previously, the in-memory expired record could still be returned by `read()` or `list()` or rescued by `pin()`.

The latest branch patch:
- filters expired, unpinned records from `list()`;
- returns no content from `read()` when TTL has passed even if pruning could not persist;
- checks expiry in `pin()` after pruning, rejecting rescue of an expired unpinned record.

The expired record and payload may remain on disk if persistence/deletion fails; the fail-closed behavior is visibility and pinning, not a claim of physical erasure.

## Files patched and GitHub read-back hashes

- `LocalContentCache.kt`: `acd8eb716f84ea9cceebf03f531f59514769a242`
- `LocalContentCacheTestRunner.kt`: `27ef2d32ed335bab8d96f02d881e27efe729498b`

Regression test: deliberately make `index.tsv` a directory so index replacement fails, then confirm expired content cannot be pinned, read or listed.

## Local validation

- Reproduced the failed-index scenario against a local extracted-source patch.
- Local cache regression suite: **20/20 PASS**.
- GitHub read-back confirms both patched files are present. The local test copy was patched from the archive; its bytes were not independently compared with the current GitHub blobs in this run, so this is behavioral regression evidence rather than an exact-source execution claim.
- No Android storage/device test or Gradle build.

## Import ledger

No new archive paths. The cumulative ledger remains **57/113 paths present** (54 byte-exact archive files and 3 modified archive files: LocalContentCache source/runner and guarded OkHttp adapter). This is a batch ledger, not a fresh full-tree census.

## Storage integration note

The extracted ZIP's `MainActivity.kt` initializes this cache under app-private `filesDir` (not Android's purgeable `cacheDir`). That MainActivity is not yet imported, so the storage path is not verified in the branch. Android recommends private app-specific internal storage for app-owned files without broad storage permissions; cache directories may be removed by the OS. See https://developer.android.com/training/data-storage/app-specific . When integrating offline/pinned text, retain explicit TTL/quotas and handle missing or failed files; do not promise permanent retention.
