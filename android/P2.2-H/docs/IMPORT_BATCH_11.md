# P2.2-H source import — Batch 11 (download resume)

Date: 2026-12-01 UTC

## Files imported

Exact archive files (4):
- `app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt`
- `app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt`
- `scripts/DownloadResumeProtocolTestRunner.kt`
- `scripts/run_resume_protocol_tests.sh`

Additional test helpers outside the source archive (2):
- `scripts/DownloadResumeStoreTestRunner.kt`
- `scripts/run_resume_store_tests.sh`

## Exact-source read-back verification

Reference ZIP SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

All four original archive files read back from GitHub with matching Git blob hashes:

| File | Git blob SHA |
|---|---|
| DownloadResumeProtocol.kt | `853d16457dd99bfe4f67df3bf2b2390d45a91d32` |
| DownloadResumeStore.kt | `b133325efa6ba63c0be067823f740bf3fbb3a8b0` |
| DownloadResumeProtocolTestRunner.kt | `9a9350cc41172314a6516476f243dc037b6680f2` |
| run_resume_protocol_tests.sh | `22eb44cdce277a3a3910209bd155b8cde3ebb48f` |

Additional store helper hashes:
| File | Git blob SHA |
|---|---|
| DownloadResumeStoreTestRunner.kt | `2614a12a50c4e255a72c9a295dfee01a31f93e66` |
| run_resume_store_tests.sh | `6292bb31839631576de12efe671e45bf41e8a072` |

An initial read-back hash mismatch exposed a copied test-runner syntax typo. It was corrected, and the final read-back SHA now matches the archive runner exactly. The source import is verified.

## Validation

- Protocol runner: **12/12 PASS**.
- New persistent-store runner: **8/8 PASS**.
- Full archive `scripts/run_all_model_tests.sh`: **200 checks PASS**, script exit successful.
- Batch 10 patched local-content-cache suite: **19/19 PASS** separately.
- These are Kotlin/JVM model tests, not Android Gradle/JUnit or device tests.

## Safety and protocol review

- Resume only with strong ETag and validated byte-range response (206, exact offset, final segment, matching ETag and length).
- 200 (server ignored Range) and 416 (unsatisfiable range) request a fresh restart; they must not append blindly.
- Weak/missing/changed validators and malformed Content-Range are rejected.
- Partial metadata binds source URL, effective URL, ETag, bounded total, and current partial size.
- Store does not start transfers or choose networks.

## Privacy finding — signed URL metadata

The store persists full source and effective URLs, including query strings. Signed download URLs may contain bearer-like tokens. The files are intended for app-private storage, but before release the metadata should be excluded from backups and preferably protected/encrypted or the URL tokens should be handled with a narrowly bounded retention policy. No credentials are printed in tests/reports.

## Import count

Batch 11 adds **4/113 exact archive files**, advancing the archive ledger from 34 to **38/113 (33.6%)**, 75 remaining. The two store test helpers are additional files and do not count toward archive progress. Full Gradle project remains incomplete.
