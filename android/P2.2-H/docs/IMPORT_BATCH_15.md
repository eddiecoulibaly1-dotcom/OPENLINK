# P2.2-H source import — Batch 15 (bounded download engine)

Date: 2026-12-01 UTC

## Files imported

Exact archive files (3):
- `app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt`
- `scripts/DownloadEngineTestRunner.kt`
- `scripts/run_download_engine_tests.sh`

## Exact-source verification

Reference ZIP SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

GitHub read-back blob SHA values match the exact archive files:
| File | Git blob SHA |
|---|---|
| DownloadEngine.kt | `8c84f7da7acf7988ee7695182b100680920827ed` |
| DownloadEngineTestRunner.kt | `ad326567d8f61b6808c09321d1bfa7902698e745` |
| run_download_engine_tests.sh | `1546b17e090f4b9bf85412e0426f9e8348ba99d2` |

The test runner initially had two small copy deviations (one line wrapping and a test name). Read-back comparison detected them; both were corrected. The final runner blob matches the archive exactly.

## Validation

- DownloadEngine fake-client runner: **37/37 PASS**.
- Public DNS/address policy runner: **25/25 PASS** after engine import.
- System proxy runner: **7/7 PASS** in its separate run.
- Full model suite **241/241** was the last full-suite success before Batches14/15; these newly imported modules were validated with their focused runners. A combined rerun exceeded the execution timeout after the engine and DNS runners had passed; proxy was then rerun separately and passed.
- No live HTTP download, Android SDK build, or phone test was performed.

## Engine behavior verified

- HTTPS only, no userinfo, non-standard ports or fragments; validates DNS/address policy before requests and every redirect.
- Refuses private/loopback/special IPs and mixed DNS answers; redirect downgrade to HTTP refused.
- Conditional cache validators only with existing cache, no validator/range forwarded to another redirect host.
- 25 MiB request cap and stricter per-item cap; streaming hard cap with no overread; old destination preserved on failures.
- Network-policy recheck while streaming, cancellation/stop and retry classification.
- Resume only with strong ETag, strict Content-Range and final segment; safe fresh restart for 200/416; validates source binding and keeps only safe partials.
- Test runner uses injected fake HTTP/resolver; tests do not contact Internet.

## Integration gaps

- `OkHttpPinnedDownloadHttpClient.kt` and `OpenLinkDownloadWorker.kt` are not yet imported; the engine is not wired into Android.
- The system proxy policy is imported but transport integration must enforce it.
- Resume metadata still stores full source/effective URLs (possibly signed query tokens); protect from backups and encrypt/minimize before release.
- No Android Gradle or device validation.

## Import count

Batch15 adds **3/113 archive files**, advancing the ledger from 51 to **54/113 (47.8%)**, 59 remaining. Full Gradle project remains incomplete.
