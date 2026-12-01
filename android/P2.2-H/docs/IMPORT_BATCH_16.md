# P2.2-H source verification — Batch 16

Date: 2026-12-01 UTC

## Existing source paths verified on the import branch

Two archive source files are present and read back in this cycle:

- `app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt`
- `app/src/main/java/com/openlinkrf/mobile/OkHttpPinnedDownloadHttpClient.kt`

Batch 15 reported these as integration gaps; they have since appeared in the staging tree, but no Batch 16 ledger entry existed. This report records the observed state without inventing a commit or claiming the original archive bytes for the patched adapter.

## Source integrity

Archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

| File | Archive Git blob | Branch read-back Git blob | Status |
|---|---|---|---|
| OpenLinkDownloadWorker.kt | `5e076ae0781c2d8a56aa06ab873e9218698e9d3f` | `5e076ae0781c2d8a56aa06ab873e9218698e9d3f` | Exact |
| OkHttpPinnedDownloadHttpClient.kt | `599a5c2c7b1c6a0463958da1fbd617b3666ab5d0` | `fdb936c77003ad65c2f961caef386a550246ccb1` | Modified after import |

The adapter's branch version includes a guarded system ProxySelector: direct transport is allowed only when the platform selector explicitly returns DIRECT; configured HTTP/SOCKS proxy routes fail closed. It also disables redirects, cookies, HTTP/2 and automatic retry, and limits forwarding to conditional-cache/range headers. No proxy bypass is added.

## Extra test infrastructure (not archive files)

- `scripts/OkHttpPinnedClientTestRunner.kt` — 7 deterministic adapter checks (Git blob `ea6d846ef0659f03e15ad1f2ff5dc10a50d10843`)
- `scripts/run_okhttp_pinned_client_tests.sh` — test launcher (Git blob `9222fffd54d143b7bf582d73c8294cbacc03678e`)
- `scripts/test-stubs/okhttp3/Http.kt` — fake OkHttp API (Git blob `41521e76d399c77a73280f71f7d7d3c1cc9dd0ed`)

The runner covers 200/206/304/redirect responses, allow-listed headers, private DNS rejection and configured-proxy fail-closed behavior. Its branch-specific execution was not available locally in this cycle; it is added to CI in the next batch.

## Import ledger

Batch 15 ended at 54/113. These two archive paths are present, advancing the path-presence ledger to **56/113 (49.6%)**. Of those, **53/113 are byte-exact archive files** and three (the cache source, cache runner and OkHttp adapter) are documented modified sources. The full Gradle project and full-engine APK remain incomplete.
