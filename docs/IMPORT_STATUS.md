# GitHub source import — status (2026-12-01, Run 27)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Default branch: `main`, verified HEAD `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; main still does not contain the Android MVP/full engine (MVP is in draft PR #5).
- Staging branch: `import/full-p2-2-h`, latest verified commit at this report: `f5b96784c0098c8b6f3ddf708a71e1da17497a95`. The full project directory `android/P2.2-H/` is incomplete and lacks root settings/Gradle files.
- Preferred source bundle: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`, 113 regular files, ZIP integrity verified, 432,419 uncompressed bytes, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.
- Partial import: 6 text files in two coherent batches, read-back verified. Batch 01 = scheduler policy/runner/script (12/12 checks); Batch 02 = download policy/runner/script (28/28 checks). Source and runners match archive Git blob hashes byte-for-byte. See `docs/IMPORT_BATCH_01.md` and `docs/IMPORT_BATCH_02.md`. This is 6/113 files only.
- Batch 01 scheduler policy routes eligible long user-initiated visible Android14+ transfers to UIDT; otherwise WorkManager or defer. It respects validated network, metered/Data Saver, roaming and size; no scheduling/network switching code.
- Batch 02 download policy enforces validated network, Wi-Fi-only/metered permission, Data Saver, roaming, size limits, daily budget, battery/storage and conditional-cache policy. It does not perform actual transfers.
- Extracted archive `verify_source.sh`: PASS; static checks, model runners, Worker stub compilation and MainActivity parser passed. Reported model cases: 240. This is local source/model validation, not Android Gradle CI.
- GitHub text connector cannot upload the local ZIP; container cannot resolve GitHub for direct push. Full import remains blocked pending authorized archive transfer or push-capable environment.
- Android MVP PR #5 is open/draft/unmerged. Version 0.4.0 CI Run 47 `46718681055` passed tests, assembleDebug, checksum and upload. APK was downloaded and verified (2,393,269 bytes; SHA-256 `7cef7ebcd1b1bd938bbd5a54a8a08c07d3c103b9244f9d60e9a37a5914d540d4`). Full-engine CI job skipped.
- No physical phone or ADB is available; installation and live network testing remain unverified.

## Next
1. Find a legitimate archive upload/direct-push route; import all remaining 107 files and verify 113-file tree/commit.
2. Build/test the complete Android project using JDK17, SDK35, Gradle8.9; fix failures.
3. APK verification and physical device acceptance tests.
4. Continue safe, independent diagnostic UX and data-saving work in PR #5.


## Run 28 update — 2026-12-01 19:54 UTC

- Verified `main` HEAD: `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; the Android MVP remains in open draft PR #5 and is not merged.
- PR #5 head remains `8b90e5fedafe250d342c1274620229d136f073c2`. Android CI Run 50 `46719532862` succeeded for the diagnostic MVP: detect-projects and build-diagnostic-mvp succeeded; build-full-engine skipped because the full project is not present. JDK17, SDK35/build-tools35.0.0, Gradle8.9, tests, assembleDebug, checksum, artifact upload all succeeded. Run50 artifact ID `15525927682`, ZIP digest `a33484af9430e844549b3d9c8e1764dc586c5444e268c348e2437d6fe446cd62`, expires 2026-12-31 18:53 UTC. This cycle did not download or re-verify the APK inside that artifact.
- Batch 03 added 6 source/test files: CallConnectivityAdvisor, NetworkScore, their standalone runners and JUnit test sources. The Git blob SHA for each source/test file was read back from GitHub and matched the original archive exactly, including trailing newline. Standalone JVM tests: 4/4 call-advisor and 3/3 score cases pass.
- Import total now: 12 of 113 archive files (3 files in Batch01, 3 in Batch02, 6 in Batch03). The full Android engine still lacks Gradle root/settings and many sources; do not treat it as buildable.
- Batch03 commit sequence ended at `7c9f3c013d23fae3d27de2564804a3f855a2ac55` for the last JUnit file; report commit `e52f3d7da6e7346eed123d2575f870cbf6a140f2`.
- The verified source archive remains accessible in this automation container (verified SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`). However, GitHub direct push is still blocked by outbound DNS/network in the container, and GitHub connector cannot upload a binary archive. Import proceeds through small text-file batches only.

### Next tasks
1. Batch 04: import NetworkDiagnostic source, test runner and JUnit tests; compare Git blob hashes to archive and run the standalone harness.
2. Continue model/utility batches and keep an accurate 113-file ledger.
3. Resolve an authorized direct archive upload/push route; until then no full import or full-engine CI.
4. Physical phone install/validation remains blocked by lack of ADB/device.


## Run 29 update — 2026-12-01 20:04 UTC

- Batch 04 added `NetworkDiagnostic.kt`, its standalone test runner, JUnit test source, and a staging-layout test script. The three copied Kotlin source/test files were read back from GitHub and their Git blob SHA values matched the original archive exactly.
- Batch 04 standalone classifier harness: 8/8 cases PASS (204 response classification, redirect/portal suspicion, non-204, Android portal flag, partial, failures, no network, even-sample median). This is a pure model test, not a live HTTPS probe.
- Import total: **16/113 archive files** across Batch01–04. The staged Android source/test files now number 8; scripts/ runners and helpers 8. The project is still incomplete and cannot build the full engine.
- Source archive `verify_source.sh` printed 240/240 model assertions PASS and Python source invariants passed, but the combined script timed out before its final exit. The Worker stub compile and MainActivity syntax parser were rerun separately and both PASS. Do not report the combined verifier as completed.
- Android 17 official guidance was added to `docs/PLATFORM_LIMITS.md`: target SDK 37+ requires handling `ACCESS_LOCAL_NETWORK` for LAN traffic; avoid LAN scanning and prefer privacy-preserving system pickers where discovery is actually needed. This is future compatibility research; current MVP does not scan LAN.
- Run 50 remains SUCCESS for PR #5 diagnostic-only build; full-engine job skipped. The Run50 artifact was not downloaded/verified in this cycle. Existing 0.4.0 APK from Run47 remains the previously verified installable artifact; no phone test.
- Verified branch HEAD at update time: `a3be26782a414c896f714792faa537bd0ea3c4a6` (before status/readme refresh commits).

### Next
1. Batch05: import `DiagnosticHistoryModel.kt` and its runner/JUnit test, with exact source blob checks and standalone tests.
2. Continue imports in coherent model/test groups; track exact 113-file count.
3. Full archive upload/direct push remains blocked; no full Gradle build, full-engine APK or physical-device test until import/access is resolved.


## Run 30 update — 2026-12-01 20:10 UTC

- Batch 05 adds `DiagnosticHistoryModel.kt`, its standalone runner and JUnit tests. All three files were read back from GitHub; Git blob SHA values match the original archive exactly.
- Batch05 local Kotlin/JVM harness passed 8/8: encode/decode, malformed rejection, 7-day retention, future timestamp rejection, 50-record cap, newest-first sorting, versioned JSON and no SSID export.
- Import total is now **19/113 archive files**. The staging Android source/test subtree contains 9 source/test files; scripts contains 10 runners/helpers. Full engine remains incomplete and non-buildable.
- The privacy-minimal history model intentionally excludes SSID, IP, MAC, location and subscriber information; export allow-lists status/transport tokens, retention is 7 days and cap 50.
- Latest successful diagnostic CI remains Run50. No new APK download or phone test this cycle; full-engine job skipped.
- Verified batch05 commit sequence ends at `4b65c0e04b8cdc3e60c9900500168dc1f30a149e` (JUnit history test); status update is appended after this source batch.

### Next
1. Batch06: import `DataOptimizer.kt`, runner and JUnit tests; hash-check source and run the model tests.
2. Continue independent utility/model imports and keep count.
3. Full source upload/direct push and real device validation remain blockers.


## Run 31 update — 2026-12-01 20:20 UTC

- Batch 06 imported `DataOptimizer.kt`, its JUnit test source, standalone runner and shell script: 4 files, source/test Git blob SHAs matched the original verified ZIP.
- Local Kotlin runner executed against archive source: **7/7 PASS**.
- Import total: **23/113 files** (20.4%); full Gradle project still incomplete.
- DataOptimizer offers advice only; no system settings changes or transfer starts. Metered and Data Saver conditions are treated conservatively.
- Official Android Data Saver and NetworkCapabilities guidance reviewed: https://developer.android.com/develop/connectivity/network-ops/data-saver and https://developer.android.com/develop/connectivity/network-ops/reading-network-state.
- Run 50 diagnostic CI verified: all build/test/artifact steps passed, full-engine job skipped. Artifact metadata verified; no fresh APK bytes/checksum download or physical-device test this cycle.
- Full archive upload and direct container push remain unavailable. Source batches continue through GitHub text-file API with read-back verification.

### Next
1. Continue Batch 07 with the next cohesive source/test group.
2. Add imported model policies to a reproducible partial-source verifier.
3. Keep full-engine CI/APK and phone testing marked blocked until complete source and device access are available.


## Run 31 artifact verification correction — 2026-12-01 20:23 UTC

- Run50 artifact ID `15525927682` downloaded.
- Artifact ZIP SHA-256 independently computed and matched GitHub metadata: `a33484af9430e844549b3d9c8e1764dc586c5444e268c348e2437d6fe446cd62`.
- Extracted APK size: 2,393,269 bytes. Internal `SHA256SUMS.txt` matched independently computed APK SHA-256: `1a9c0a5208ebb62c56b43c5722f676f81d7325f5416748a71a569c43011cc550`.
- APK ZIP integrity test passed. This is a fresh Run50 artifact of app version 0.4.0, not a feature/version bump.
- Physical phone install remains untested; no device/ADB available.


## Run 32 update — 2026-12-01 21:08 UTC

- Batch 07 imported six exact archive files: HotspotCatalog, HotspotValidationStore, two Kotlin test runners, and two test scripts.
- All six read-back Git blob SHAs match the verified 113-file ProxySafe archive exactly.
- Standalone local Kotlin checks: hotspot catalog **19/19 PASS**; validation store **15/15 PASS**; total **34/34**.
- Import count advanced from 23 to **29/113 (25.7%)**. The Android project is still incomplete.
- Catalog records are evidence-labeled leads only, not live/guaranteed/free coverage. HotspotValidationStore records only user-verified access/probe/cost and omits SSID/IP/MAC/location, with 30-day retention and 20-record cap.
- Official Android NetworkCallback/NetworkCapabilities and Wi-Fi Suggestions guidance reviewed. System/user mediation remains mandatory.
- Fresh research: Konnect CI official page currently describes voucher-based hotspot access, but nearest-distributor lookup did not return a location; no nearest site is confirmed. AKWABA/CipherMatch deployment remains a reported September 2026 claim, not independently live verified.
- Regulatory note: ARTCI's 19 March 2026 communiqué prohibits unauthorized public resale/redistribution of private/cybercafé Internet subscription. OPENLINK must not enable “Internet araignée” redistribution.
- Diagnostic CI Run50 remains the last verified APK build; this cycle did not run new Android CI or download another APK. No physical phone/ADB test.
- Full import blockers unchanged: binary ZIP upload through connector and outbound GitHub push from container unavailable. No complete project or full-engine build claim.

### Next
1. Batch 08: import next cohesive transfer/cache model group after review.
2. Review catalog freshness/labels and store failure/parent-directory edge cases before Android integration.
3. Full Gradle CI/APK and real device testing remain P0 blocked.


## Run 33 update — 2026-12-01 21:08 UTC

- Batch 08 imported three exact archive files: DownloadCacheQuota model, standalone test runner and shell script.
- All 3 read-back Git blob SHA values match the original verified ProxySafe ZIP.
- Local Kotlin/JVM cache-quota tests: **7/7 PASS**.
- Import total advanced from 29 to **32/113 files (28.3%)**; 81 remain. Full Gradle project is still incomplete.
- Quota model proposes eviction only: 100 MiB total, 10 .bin files, 25 MiB max item; protects the replacement target. It does not delete files or start transfers.
- Code-review note: candidate order uses lastModified(), not true last-access LRU; a real cache must track access metadata before advertising LRU.
- Diagnostic Run50 remains SUCCESS; artifact was re-downloaded and ZIP/APK/checksum independently verified in this cycle. Full-engine job skipped. No physical-device install/test.
- Full source ZIP upload/direct push remain blocked; no complete import/full-engine build claim.

### Next
1. Batch 09: LocalContentCache model + tests/runner, inspect file-path and atomicity safety.
2. Continue remaining source batches while maintaining exact source hash ledger.
3. Full Gradle CI, APK/device test and authorized network validation remain P0 blocked.


## Run 34 update — 2026-12-01 22:25 UTC

- Batch 09 imported two exact archive source files: `LocalContentCache.kt` and `LocalContentCacheTestRunner.kt`. A local shell runner was added as a repository helper, not part of the 113-file source ZIP.
- GitHub read-back blob SHA values match the source and runner exactly. The helper hash is also recorded in [Batch 09](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/IMPORT_BATCH_09.md).
- Local cache tests: **18/18 PASS**; helper rerun also **18/18 PASS**.
- Import count: **34/113 archive files (30.1%)**, 79 remaining. The source directory is still incomplete and not Gradle-buildable.
- Review found a real expiry/pinning bug: `pin(id, true)` can rescue an expired record because it does not prune first. Reproducer: TTL=100, save at 1000, pin at 1101; subsequent prune removes 0 and entry persists. Next batch will patch and add regression tests.
- Cache defaults: 5 MiB total, 40 entries, 1 MiB/item, 30-day TTL; SHA-256 payload integrity; no network requests or network-selection actions.
- Run50 diagnostic MVP CI remains SUCCESS; no newer Android build or physical-device test. The full-engine job remains unavailable until import is complete.
- Full ZIP upload/direct push blocker is unchanged; this batch was committed through sequential GitHub text contents operations.

### Next
1. Batch 10: fix expired-entry pinning, add regression test, rerun cache suite and hash-verify the patched read-back.
2. Continue source batches with exact source checks.
3. Full Gradle CI/APK and on-device validation remain P0 blocked.


## Run 34 follow-up — Batch 10 cache TTL regression fix

- Patched `LocalContentCache.pin()` to prune expired records before pinning, preventing a stale unpinned entry from being rescued after TTL.
- Added a deterministic regression test (save at 1000, TTL 100, pin with clock 1101): pin returns false, metadata and body are removed.
- Cache suite now **19/19 PASS**, including shell-helper rerun. Patched source/runner GitHub read-back blobs match local files exactly; hashes are in [Batch 10](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/IMPORT_BATCH_10.md).
- Archive progress remains **34/113 (30.1%)** because Batch 10 is a fix to two previously counted files, not new archive files.
- Integration caveats: cache methods are not synchronized; operations must be serialized before concurrent worker/UI access. Delete/clear failures can leave orphan payloads, so real-storage quota reconciliation is still needed.
- Android CI Run50 remains last verified diagnostic build; no full engine build or phone test.

### Next
1. Continue the next exact-source batch, preferably download resume protocol/store, after review.
2. Review local cache concurrency and orphan cleanup before Android integration.
3. Complete source import, full Android build and physical-device validation remain P0.


## Run 34 continued — Batch 11 download resume

- Batch 11 imported four exact archive files: `DownloadResumeProtocol.kt`, `DownloadResumeStore.kt`, protocol runner and shell script. Two additional store test helpers were added outside the source archive.
- Final read-back Git blob hashes match all four archive files. An initial runner syntax-copy typo was detected by hash mismatch, corrected, and verified exact before acceptance.
- Validation: resume protocol **12/12 PASS**; persistent metadata store **8/8 PASS**; full archive `run_all_model_tests.sh` exited successfully with **241 model checks PASS**; Batch10 patched cache suite separately **19/19 PASS**.
- Import count advances from 34 to **38/113 (33.6%)**, 75 remaining. The complete Gradle project remains absent/incomplete.
- Resume rules require strong ETag, exact Content-Range/offset, matching content length and hard cap; 200/416 restart safely, changed/weak validators reject append.
- Privacy review: resume metadata stores full source/effective URL strings including query tokens. App-private storage limits exposure, but signed URL data should be excluded from backup and encrypted or retained minimally before release.
- Diagnostic Run50 remains the last verified APK CI; no full-engine build or phone test.

### Next
1. Continue next exact-source batch after reviewing downloader/worker transfer behavior and safe constraints.
2. Add signed-URL metadata privacy protection and concurrency/disk cleanup integration follow-ups before release.
3. Complete 113-file import, full Android Gradle CI/APK and real-device acceptance remain P0.


## Run 34 continued — Batch 12 daily-budget and file-index import

- Batch 12 imported four exact archive files: daily-budget model/store, combined model+file-manager runner, and `DownloadedFileManager.kt`. Four additional fake-Preferences test helpers were added outside the ZIP count.
- Exact archive Git blob hashes were read back and matched. A helper shell output-path mismatch was caught, corrected and hash-verified.
- Tests: daily-budget model + file-manager **30/30 PASS**; fake SharedPreferences store harness **15/15 PASS before the next fix**.
- Archive progress: 38 -> **42/113 (37.2%)**, 71 remaining.
- Review found zero-byte budget charge incorrectly returned true without reservation validation. Batch13 fixes it and adds regression coverage; final store harness **16/16 PASS**.
- Local budget counts OPENLINK payload bytes, not operator traffic. Defaults 50 MiB/day, max configured 1 GiB, reservations capped 25 MiB. File manager lists only SHA-256-named binaries and cleans resume sidecars.
- Test harness uses fake preferences; real Android persistence/CI/device validation is not claimed.

## Run 34 continued — Batch 13 zero-charge validation fix

- Removed the zero-delta early return in `DailyDownloadBudgetStore.charge()`, so reservation ID validation now always runs.
- Added regression: unknown reservation with zero charge rejects; existing reservation with zero charge accepts.
- Patched source/runner read-back blob hashes match local files. Store harness **16/16 PASS**.
- No additional archive source files counted; archive progress remains **42/113 (37.2%)**.
- Full Gradle build and device tests remain blocked by incomplete import and absent device.

### Next
1. Continue next exact-source batch, prioritizing download engine/worker and platform-specific integration.
2. Reconcile budget-store commit failures, test real SharedPreferences and add integration serialization.
3. Finish 113-file import, full Android CI/APK and physical device acceptance remain P0.


## Run 34 continued — Batch 14 DNS/proxy safety policies

- Batch14 imported nine exact archive files: CIDR matcher, IANA special-range snapshot, strict public-DNS/address policy, system-proxy policy, both runners/scripts and IANA updater.
- All nine original archive Git blob hashes read back exactly. DNS test script was corrected to include resume dependencies; final helper hash recorded in Batch14. It still requires the not-yet-imported `DownloadEngine.kt` to run on the staging branch.
- Local tests: public DNS/address policy **25/25 PASS**; system proxy **7/7 PASS**; IANA updater Python syntax **PASS** (not run/network-fetched).
- Import progress: 42 -> **51/113 (45.1%)**, 62 remaining.
- Safety review: strict hostname canonicalization; block special/private/loopback/link-local and mixed DNS answers; proxy policy fails closed unless system explicitly selects DIRECT. No private-network scanning or proxy bypass.
- Official IANA IPv4/IPv6 special-purpose registries both show last update 2025-10-09, checked 2026-12-01. Snapshot is conservative but should be refreshed/reviewed before release; updater is maintenance-only and not run.
- Main, PR #5 and Run50 diagnostic CI remain unchanged. Full engine build and phone test remain blocked.

### Next
1. Import `DownloadEngine.kt` and its focused runner/test script; run engine policy tests on the staging source.
2. Continue remaining Android worker, OkHttp adapter, manifests/resources/root Gradle configuration.
3. Finish 113-file import, full Android CI/APK and physical-device acceptance remain P0.


## Run 34 continued — Batch 15 bounded download engine

- Batch15 imported three exact archive files: `DownloadEngine.kt`, its fake-client runner, and test script. Final read-back hashes match all three; copy deviations in runner line wrapping/name were corrected.
- Tests: engine **37/37 PASS**; public DNS policy **25/25 PASS** after engine import; proxy policy **7/7 PASS** in a separate run. Full model suite **241/241** last passed before batches14/15; a combined rerun timed out after engine and DNS passed, proxy was then rerun and passed.
- Import progress: 51 -> **54/113 (47.8%)**, 59 remaining.
- Engine review confirms HTTPS/host validation, fail-closed special IP/DNS policy, safe redirect handling, 25 MiB hard cap, policy recheck during streaming, stop/retry, strong-ETag resume and safe restart.
- Integration remains incomplete: OkHttp pinned adapter and WorkManager worker are not imported; SystemProxyPolicy must be enforced in transport. Resume metadata stores full signed URLs/query strings; backup/encryption/retention mitigations required.
- No live Internet download, Android Gradle build or device test.

### Next
1. Import pinned OkHttp transport adapter and test harness, then worker/runtime files.
2. Wire UIDT Android14+ for user-started long transfer, WorkManager short/interrupted transfers, quota/notifications and Android16 limits.
3. Finish 113-file source import, full CI APK and physical-device validation remain P0.


## Run 34 — verified import ledger, model CI and cache hardening (2026-12-01 22:53 UTC)

- Default branch `main` HEAD: `f20f7f3a2fbcee7e21fd0b302c34547e372a8669` (unchanged). Staging branch `import/full-p2-2-h` HEAD: `8cae3f4122c92b60a1d0084e260449a06078eb1c`; compare reports 172 commits ahead, 2 behind, 103 changed files. Branch is not merged.
- Verified archive: 113 regular files, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. Batch ledger: 57/113 paths present (50.4%), 54 byte-exact archive files; 3 modified files are LocalContentCache source/test and guarded OkHttp adapter. Ledger is cumulative, not a full tree census.
- Batch16 records Worker exact source plus modified guarded OkHttp adapter and its 7-case test harness. Batch17 imports the exact archive combined model-test launcher. Batch18 adds a JDK17/Kotlin2.0.21 CI workflow. Batch19 hardens cache TTL on index-write failure.
- Local extracted-source `scripts/verify_source.sh`: PASS — combined Kotlin model suite 222 checks; Python invariants; WorkManager/transport stub compilation; MainActivity parser. Cache regression runner separately: 20/20 PASS. The local cache patch copy is not hash-identical to branch read-back, so this is behavioral evidence only.
- New push workflow exists at `.github/workflows/openlink-p2-2h-model-ci.yml`; CI run status cannot be enumerated by the connector for push events, and combined status is empty. Workflow execution is not claimed.
- Diagnostic PR #5 remains open/draft/unmerged. Run50 46719532862 succeeded for MVP 0.4.0, APK SHA-256 `1a9c0a5208ebb62c56b43c5722f676f81d7325f5416748a71a569c43011cc550`. Physical Android install and live network tests remain pending.
- Full P2.2-H Gradle root is incomplete; no full-engine build/APK or live transfer. No main/release/secrets/signing changes.

Next: import remaining archive files in verified small batches; review backup exclusion/retention for signed URLs and local data; verify the new branch CI when a run ID/status is available; then assemble full Gradle project and obtain real-device tests.


## Run 34 final status refresh — 2026-12-01

- Branch head observed before this documentation refresh: `1e3327f6ff7260c540fb8ed65bbbe49f3d4f9452`; compare with main: 175 ahead, 2 behind, 103 changed files. Main HEAD `f20f7f3a2fbcee7e21fd0b302c34547e372a8669` remains unchanged.
- Ledger remains 57/113 archive paths (54 byte-exact; 3 modified: cache source/runner and guarded OkHttp adapter). Batch ledger only, not a complete Git tree census.
- Local workflow YAML syntax parse: PASS. Kotlin local compiler 1.9.0; model verifier PASS. Workflow pins 2.0.21 but its push-run status is not observable via this connector; no CI success claim.
- Official Android storage docs: private app-specific files are permission-free and isolated; purgeable cache directories can be removed by the OS. The extracted MainActivity's intended filesDir cache path is not imported/confirmed in the branch. https://developer.android.com/training/data-storage/app-specific


## Run 35 — CI recovery and compile-stub verification (2026-12-01 23:31 UTC)

- Main HEAD remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; staging branch `import/full-p2-2-h` at Run16 head `1bb7f4721b224b1d4025f912a18198da5bfa0409`.
- Run16 `46770455627` SUCCESS: JDK17, pinned Kotlin 2.0.21, shell syntax checks, combined suite 227 PASS lines, persistent/store/adapter suites 51 PASS lines, Worker+transport stub compile PASS; total 279 PASS output lines. This is JVM/model/stub CI, not Android Gradle build/device acceptance.
- CI failures were fixed: SDKMAN nounset issue; test runner path resolution across staging/root layouts; OkHttp stub syntax; missing Android/WorkManager compile stubs; Worker stub abstractness. Batch20 records exact sequence and evidence.
- Fresh tree census: 115 blobs total, 73 under `android/P2.2-H` (60 code/script blobs, 13 batch reports). Cumulative archive ledger remains 57/113 (54 exact, 3 patched); archive/tree ledger discrepancy remains unreconciled because the ZIP is unavailable in this workspace.
- No full source import, full Android Gradle build/APK, or physical device test. Run50 diagnostic-only APK remains verified. Main, release, signing, and secrets unchanged.

### Next
1. Obtain the ProxySafe 113-file archive via authorized upload/push; reconcile file paths and complete import.
2. Reconstitute Android root Gradle configuration, run JDK17/SDK35/Gradle8.9 unit tests and assembleDebug.
3. Install on real phone and validate authorized Wi-Fi/cellular, captive portal, metered/Data Saver/roaming, proxy, HTTPS probe and interruption/resume.
4. Review signed URL metadata/backup policy, cache concurrency and Android16 stop reasons before release.


## Run 36 — Android app scaffold, first full Gradle build and APK (2026-12-02 00:49 UTC)

### Repository census and boundaries
- Main HEAD remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; no main changes.
- Import branch code head for this run: `24bb26363cde3cd1c1efe96804d65677a37f5645`.
- Compare main..import: 189 commits ahead, 2 behind, 120 changed files.
- Verified recursive Git tree: 128 blobs total, 85 under `android/P2.2-H/`. This is a Git-tree census, not a source-archive import count.
- Eight P2.2-H integration files were newly authored this run (Gradle settings/build files, app module, manifest, MainActivity, source verifier, integration note). They are not byte-exact archive files.
- The ProxySafe source ZIP (113 files; expected SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) was not found in the current workspace, conversation files or Library search. The prior 57/113 ledger is historical and not revalidated in this run. No full-import claim.

### Android integration scaffold
- New Gradle project under `android/P2.2-H`.
- JDK 17; Gradle 8.9; AGP 8.7.3; Kotlin 2.0.21; compile/target SDK 35; minSdk 29.
- WorkManager 2.12.0 (stable release 2026-09-23; minSdk 24) and OkHttp 4.12.0.
- MainActivity observes only the app's default network via `registerDefaultNetworkCallback`; network choice opens Android's Internet panel for user action.
- Download UI requires a user-entered HTTPS URL, explicit confirmation and a 1–25 MiB hard cap. Unmetered is default; metered needs explicit consent; the download policy blocks roaming.
- Manifest includes only INTERNET and ACCESS_NETWORK_STATE for network functions; cleartext traffic is disabled. No location, Wi-Fi scan, network-change or forced-routing permission.
- WorkManager integration is for bounded short/interruption-tolerant transfers only. Android 14+ UIDT is not yet implemented; no long-transfer capability is claimed.

### CI evidence and corrections
- First Android build Run `46781096474` failed at Kotlin compilation because OkHttp 4.12's `Response.body` is nullable. No APK was produced by that run.
- Corrected the adapter to handle a missing body safely; changed compile/test stubs to model nullable response bodies and added a regression test.
- Converted `CidrRange` from a private-constructor data class to an immutable regular class, avoiding a Kotlin 2.1-breaking copy() warning; added five JUnit tests.
- Model/adapter Run `46781682321` on head `24bb26363cde3cd1c1efe96804d65677a37f5645`: SUCCESS, 280 PASS output lines; 8 pinned OkHttp adapter tests; Worker/transport stub compilation PASS.
- Android Gradle Run `46781682278` on the same head: **SUCCESS**. JDK17, Android SDK35/Build Tools35.0.0, Gradle8.9, source/safety verifier, `testDebugUnitTest`, `assembleDebug`, APK SHA-256 and artifact upload all passed.

### Full-engine debug APK artifact
- Artifact ID: `15557930600`, name `OPENLINK-P2.2-H-debug-apk`, expires 2026-12-16T00:48:59Z.
- Artifact ZIP size: 3,232,692 bytes; SHA-256: `fb8bd7ebb5bb8f4448306ac4ff920dbbebe9d022b9b2437e6d0de81cb85cbac2`.
- Extracted APK size: 9,152,308 bytes; SHA-256: `b780c4e824c6e0ae496079f31605b438855ca93b3da7bc8921ec0ef803c554f5`.
- APK's embedded checksum matched independently computed SHA-256; ZIP integrity passed; classes.dex, classes2.dex, classes3.dex, AndroidManifest.xml and resources.arsc are present.
- This is a debug build of the partially imported P2.2-H tree plus newly authored integration scaffold. It is not a build of all 113 original archive files.

### Remaining gates
1. Recover the exact ProxySafe ZIP through an authorized upload route and reconcile every original archive path/hash against the full recursive Git tree.
2. Implement Android 14+ UIDT JobService for long user-initiated transfers, with notification, estimated bytes, stop reasons and Android 16 quota tests; keep current WorkManager cap for short transfers.
3. Add instrumentation/device tests for Wi-Fi/cellular, captive portal, metered/Data Saver, roaming, proxy, HTTPS and interruptions.
4. No ADB or physical Android device was available; installation and live-network validation remain untested.
5. PR #5 remains draft/open/unmerged; no release, signing or secrets changes.


## Run 36 CI maintenance follow-up — Node 24 actions (2026-12-02)

- Migrated the four repository workflows from Node 20-backed action majors to Node 24-compatible releases: checkout v5, setup-java v5, setup-android v4, setup-gradle v5, upload-artifact v6.
- Clarified `.github/workflows/android-ci.yml`: its gate now checks for the P2.2-H integration scaffold and explicitly states that completeness of the original 113-file archive is tracked separately. It no longer labels the existence of settings.gradle.kts as proof of full source import.
- Model/adapter Run `46782353138` on workflow-update head `f8be08d19f3d9b4b45b3783e72bade48260259ae`: SUCCESS, 280 PASS output lines, no Node 20 deprecation warning.
- Android P2.2-H build Run `46782353326` and diagnostic MVP APK Run `46782353147` were still in progress at the Android Gradle build step when this note was recorded. No result or artifact is claimed for those two runs yet.
- Current code APK remains the independently verified Run `46781682278` artifact described above; workflow-only changes do not alter its APK bytes.


## Run 36 — Node 24 build refresh and diagnostic retry (2026-12-02 00:55 UTC)

- P2.2-H Android build Run `46782353326` on the Node 24 action versions completed **SUCCESS**. The JDK17 / SDK35 / Build Tools35.0.0 / Gradle8.9 source verifier, `testDebugUnitTest`, `assembleDebug`, APK checksum and artifact upload all passed.
- Refreshed artifact ID `15556558873`, ZIP SHA-256 `8690d77236c15f6e70a92019da86d6a75e021a6e28fdb017db53b47ea0056b67`.
- Extracted refreshed APK size 9,152,308 bytes; SHA-256 `987074eae6dc1f87915fce0b5bdd53d9aaf1e9d1bdbbff3a5f07067e7126f73b`. Embedded checksum matches; APK ZIP integrity and DEX/manifest/resources checks passed.
- The separate `android-debug-apk.yml` run `46782353147` on `import/full-p2-2-h` failed at `:app:compileDebugKotlin` because Java compilation targeted 1.8 while Kotlin targeted 17. The job log does **not** show a Maven Central HTTP 429. The mismatch was corrected in `android/OPENLINK-Demo/app/build.gradle.kts` at commit `82ddfe6a366633b989f5246759fb1dc86f5ba7b1`; follow-up push CI status is not yet observable through the available workflow-run lookup.
- Node 20 action warnings are gone after the action migration. The SDK setup still emits the non-blocking warning that `sdkmanager` is deprecated in favor of Android CLI. Official Android documentation now recommends `android sdk install`; migrate this separately after validating the CLI availability in the CI image.
- Current verified P2.2-H APK remains a debug alpha built from the partial imported tree plus generated integration scaffold. No phone/ADB or live-network test is claimed.


## Run 37 — NetworkCallback race correction and demo build-target repair (2026-12-02 01:50 UTC)

See [Run 37 report](ANDROID_NETWORK_CALLBACK_RUN37.md). Main remains unchanged. The P2.2-H Run36 APK was downloaded and reverified; it predates the new callback fix. Added a pure callback-state reducer and five JUnit tests; local Kotlin harness 5/5 PASS. Fixed the separate standalone demo's Java 1.8/Kotlin 17 target mismatch at commit `82ddfe6a366633b989f5246759fb1dc86f5ba7b1`; follow-up push CI remains unverified. The ProxySafe 113-file ZIP was not found in the workspace or Library search, so no full-import claim is made.


## Run 11 / Batch 23 — Android UIDT integration (2026-12-02)

- Current import branch parent before this batch: b9dd8e69fabcd932d2c264f10027cc6824804c5c; base tree: 060158d16e5856016283a7b3ca8abeb97427517b.
- Fresh recursive Git tree census before this batch: 131 blobs total, 87 blobs under android/P2.2-H/; this is a repository-tree count, not proof that all 113 ProxySafe archive paths are imported.
- P2.2-H Android build Run 10 46790763421 succeeded on code commit 063a9bb0542ff7c7c9b330dbefbae5bedd6b1eba: JDK17, SDK35, Build Tools35.0.0, Gradle8.9, source verification, JUnit, assembleDebug, checksum and artifact upload.
- Run 10 artifact 15562161343, ZIP digest f055fc947fe51a5b6952857f5212b7944b170789bec42fab126eca5488433986. Downloaded artifact contained the P2.2-H APK (9,155,460 bytes); embedded checksum and independently computed APK SHA-256 matched: 6d0c449780c609c24796b6a403b17598741d9029cccb4bc42bee26023bfe1f13. APK ZIP integrity passed; manifest, DEX and resources entries were present.
- Batch 23 adds actual JobScheduler UIDT scheduling and JobService execution for long, user-confirmed transfers on Android 14+, with WorkManager fallback. See android/P2.2-H/docs/UIDT_BATCH_23.md.
- The user's hard size cap is passed to JobScheduler as a conservative upper-bound estimate; it is not represented as a measured server Content-Length.
- Physical Android/ADB validation remains unavailable. Full ProxySafe archive import remains incomplete; no full-import claim is made.


## Run 12 — UIDT alpha hardening verified (2026-12-02 UTC)

- Import branch head at code validation: a1bc529fba7a23c10ab3529b7d682beaf296dc55.
- Recursive Git tree census: 137 blobs total, 93 under android/P2.2-H/. This count is not an archive import count. The 113-file ProxySafe ZIP was not present in the current workspace; full archive import remains incomplete and unverified.
- Follow-up hardening persists the latest UIDT Job ID across cold app relaunches, clears that pointer when a new WorkManager transfer becomes current, and detaches completed notifications as dismissible rather than ongoing. App version is 0.5.0-alpha.3 (versionCode 7).
- P2.2-H Android Run 12 (46796314021) succeeded on a1bc529fba7a23c10ab3529b7d682beaf296dc55: JDK17, Android SDK35, Build Tools35.0.0, Gradle8.9, source safety checks, testDebugUnitTest, assembleDebug, SHA-256 and artifact upload.
- Model/adapters Run 29 (46796314041) also succeeded, including combined models, persistent stores, pinned HTTP adapter and WorkManager/transport stub compilation.
- Run 12 artifact 15564477674; ZIP digest 0b07378272e616350ceb7c6d80debe6035fecacbafb589acb25d3efe6ffa82c2. Downloaded APK: 9,205,256 bytes; SHA-256 aac695cf6f1a76ada025188875014cc035dd7c844eb6d40d42451fd1d4231210. Embedded checksum matched; APK ZIP integrity passed.
- Local verified delivery files: /mnt/data/OPENLINK_RF_Mobile_P2.2-H_0.5.0-alpha.3_Run12.apk and .sha256.
- No phone/ADB access. UIDT behavior, Task Manager stop/retry, notification permission and real network conditions still require physical Android 14+/16 validation.
- main remains unchanged; PR #5 remains draft/open/unmerged; no production, release, signing or secret changes.


## Run 14 / Batch 28 — UIDT notification preflight hardening (2026-12-02 UTC)

- Verified current import branch before changes: `import/full-p2-2-h` HEAD `c3ec562ea82d5b06e792d62ae6199ca168b3cbae`; main remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`.
- Current recursive Git tree at the pre-change head: 194 entries, 139 blobs and 55 trees; 95 blobs are under `android/P2.2-H/`. These are Git-tree counts, not a verified count of the original 113 ProxySafe archive paths.
- P2.2-H Android Run 13 `46797856141` and model/adapters Run `46797856158` both succeeded on alpha.8 commit `c3ec562ea82d5b06e792d62ae6199ca168b3cbae`. Android job passed JDK17, SDK35/Build Tools35.0.0, Gradle8.9, source verifier, JUnit, assembleDebug, SHA-256 and artifact upload. Model/adapters job passed combined policies, persistent stores, pinned HTTP adapter and Worker/transport stub compilation.
- Run13 artifact `15564992558`, ZIP digest `cf875b24c75d913770e1dbc4339531dad26e1cfc53ae41e87e0320b37a7628df`. Downloaded ZIP integrity PASS. APK size 9,209,164 bytes; embedded and independently computed APK SHA-256 `55d691274e8bcb7c19d43a0586c31f281e08b38463c2730b0d415e56fc61465a`; APK ZIP integrity PASS; manifest, DEX and resources present. This is version 0.5.0-alpha.8.
- Batch28 fixes an early-return path where the UIDT JobService could publish an ongoing notification before checking `JobParameters.network`. The start policy now requires notifications enabled and the exact JobScheduler-bound Network before registering the job or publishing progress. No default-network substitution is introduced.
- Added four JUnit tests, a standalone model runner and a static source-order invariant. Version bumped to 0.5.0-alpha.9 / versionCode 13.
- P2.2-H Android Run 14 `46798796529`: **SUCCESS** on code commit `8b24781cedbf863c20275fe6b9c3c0535d2f18f9`; JDK17, SDK35/Build Tools35.0.0, Gradle8.9, source verifier, `testDebugUnitTest`, `assembleDebug`, checksum and artifact upload all passed.
- Model/adapters Run 14 `46798796841`: **SUCCESS**, 281 PASS output lines; new UIDT preflight runner 4/4 PASS, persistent stores, pinned HTTP adapter and Worker/transport stub compile passed.
- Artifact `15566040729`; ZIP SHA-256 `6ef7b77dfd63ab281f0da0c7c07d9f9bbabf3be133256c4de5112bb58739912d`. Downloaded artifact ZIP integrity PASS. APK size 9,211,312 bytes; SHA-256 `7633524701c36cbf9eb1aed7c071c7f47b5a5cf87f112270dbd9e01e449ab5f0`; embedded digest matched and APK ZIP integrity passed. Manifest, DEX and resources were present. Artifact expires 2026-12-16T02:58:16Z.
- Local verified delivery files: `/mnt/data/OPENLINK_RF_Mobile_P2.2-H_0.5.0-alpha.9_Run14.apk` and `.sha256`.
- The original ProxySafe ZIP is still absent from the current workspace and Library search. Full 113-file import remains incomplete and unverified; Git-tree counts are not substituted for archive reconciliation.
- No phone/ADB access: Android 14/16 UIDT notifications, stop action, Task Manager stop, retry, captive portal, Wi-Fi/mobile, Data Saver, roaming and proxy acceptance remain pending.
- main unchanged; PR #5 remains draft/open/unmerged. No production, signing, release or secrets changes.


## Run 15 / Batch 29 — UIDT duplicate-schedule protection (2026-12-02 UTC)

- Import branch base: aee4d4a73da10da34c3fa5157d235943551de980 (Run14 documentation head); main remains f20f7f3a2fbcee7e21fd0b302c34547e372a8669.
- Official Android JobScheduler documentation confirms schedule(JobInfo) replaces and stops an already-running job with the same ID; getAllPendingJobs() includes jobs currently started. This exposed a duplicate-confirmation hazard because the previous OPENLINK UIDT job ID included URL plus byte cap.
- Batch29 adds UidtScheduleConflictPolicy.kt, seven JUnit cases, a standalone runner and source-verifier invariants. Job IDs are now stable per URL; existing pending/running OPENLINK jobs for that URL are reused, changed cap/metered settings are not applied to an active transfer, and unrelated ID collisions fail closed.
- If JobScheduler cannot be queried, the UI does not fall back to WorkManager, avoiding a concurrent write to the same URL-keyed file. A duplicate request returns the existing job ID and does not call schedule() again.
- Local Kotlin/JVM runner: 7/7 PASS. Android JUnit, source verifier and assembleDebug are pending the branch CI run; no CI result or APK is claimed yet.
- Original ProxySafe 113-file archive remains unavailable in the current workspace. The full source import remains incomplete/unverified; Git tree counts are not substituted for archive-path reconciliation.
- No physical Android device/ADB; UIDT notifications, Task Manager stop/retry, real Wi-Fi/cellular, captive portal, metered/Data Saver, roaming and proxy acceptance remain pending.
- main remains unchanged; PR #5 remains open/draft/unmerged. No production, release, signing or secrets changes.

See android/P2.2-H/docs/UIDT_BATCH_29.md for implementation and test details.


## Run 16 / Batch 30 — shared WorkManager/UIDT destination lock (2026-12-02 UTC)

- Fresh GitHub branch census: \`import/full-p2-2-h\` HEAD \`ea83464e4a2ffb7b6a3eec71e2dc4a496bd148c5\`; \`main\` remains \`f20f7f3a2fbcee7e21fd0b302c34547e372a8669\`. Branch list includes main, diagnostic MVP, P2.2-I advisor, P2.2-J proxy policy, import branch and scheduler-policy import branch.
- Recursive tree at branch head: 202 entries, 147 blobs, 103 blobs under \`android/P2.2-H/\`; tree not truncated. The tree includes root Gradle settings/build files, app module, manifest, MainActivity, Worker, UIDT service and tests. These counts are repository-tree counts, not a reconciliation of the original 113-file ProxySafe archive.
- The named ProxySafe ZIP and its expected SHA-256 were not found in the Library search. Full original-archive import remains unverified; do not infer it from the presence of the Gradle project.
- Verified latest P2.2-H Android build Run \`46805152649\` on code commit \`dcad15bc28f726e29dc96206551107a8a4ec9db4\`: **SUCCESS**. JDK17, Android SDK35/Build Tools35.0.0, Gradle8.9, source verifier, \`testDebugUnitTest\`, \`assembleDebug\`, SHA-256 and artifact upload all passed.
- Run \`46805152649\` artifact \`15568696497\`, ZIP SHA-256 \`652b69e9f8bb63058c2c156e61688f0ea9107a00bb4e3e7ad4449de50c525415\`. Downloaded archive integrity passed. APK size 9,224,116 bytes; embedded checksum matched independent SHA-256 \`3cc96af0cee3df9adc5ae2663a26bff15d84f63a58be5ebccd2acbc482b48696\`; APK ZIP integrity passed and manifest/resources/three DEX files were present. This APK is the last verified build before Batch30.
- Batch30 serializes the entire destination lifecycle across WorkManager and UIDT with a canonical-path, process-wide reentrant lock. Both schedulers hold the outer lease across budget, cache metadata, engine, and eviction; DownloadEngine also guards direct callers. Busy destinations defer/retry; path errors fail closed. Current manifest uses the default app process; no cross-process guarantee is claimed.
- WorkManager unique-work policy changed from REPLACE to APPEND_OR_REPLACE so a repeated same-URL request queues instead of cancelling an active Worker.
- Local Kotlin/JVM 1.9.0 lock runner: **7/7 PASS**. Six JUnit cases, combined model-suite integration, source-verifier invariants and Android Gradle build are pending CI.
- App version bumped to 0.5.0-alpha.10 / versionCode 14.
- No physical phone/ADB access; live Wi-Fi/cellular, captive portal, Android14/16 UIDT Task Manager stop/retry and notification validation remain pending. Main, production, release signing and secrets unchanged.

See \`android/P2.2-H/docs/UIDT_BATCH_30.md\`.


## Run 16 CI follow-up / Batch 31 — standalone compiler source closure (2026-12-02 UTC)

- Android build Run \`46814187831\` on Batch30 commit \`24739aee9b5907193a15ef668f6f1a47ed9565ef\` passed source layout/safety verification and reached Gradle tests/build; final result was still in progress when this follow-up began.
- Model verification Run \`46814187820\` exposed a harness-only dependency omission: the combined suite already included \`DownloadDestinationLock.kt\` and passed, but the separate pinned-OkHttp script compiled \`DownloadEngine.kt\` without its new lock dependency. This was not an application-source defect.
- Corrected \`run_okhttp_pinned_client_tests.sh\`, \`run_download_engine_tests.sh\` and \`compile_worker_stubs.sh\` to compile \`DownloadDestinationLock.kt\` alongside \`DownloadEngine.kt\`.
- Extended \`verify_source.sh\` to require those scripts and assert the lock source is included whenever the standalone compile path is used.
- The failed model run had already passed the combined model/policy suite and shell syntax checks; persistent-store/pinned-adapter step then failed at the missing compile input. No successful result is claimed for the failed run.
- Batch31 follow-up commit is intended to re-run both model/adapters and Android Gradle CI. The original ProxySafe archive remains absent from workspace/Library; full 113-path archive reconciliation is still pending.



## Run 16 CI follow-up / Batch 32 — WorkManager stub API parity (2026-12-02 UTC)

- Batch31 model Run \`46814389215\`: combined model/policy suite **PASS**; daily budget, resume store, pinned OkHttp adapter and local cache scripts **PASS**; Worker stub compilation **FAIL** because the minimal WorkManager test stub exposed only \`ExistingWorkPolicy.REPLACE\` and did not model the newly used \`APPEND_OR_REPLACE\` enum constant.
- The production dependency is \`androidx.work:work-runtime-ktx:2.12.0\`; the earlier Android Gradle build Run \`46814187831\` compiled and tested the application code successfully with the real dependency.
- Batch32 adds \`APPEND_OR_REPLACE\` to the minimal \`ExistingWorkPolicy\` stub and makes \`verify_source.sh\` require/assert that API parity. No production application code changes.
- Android build Run \`46814389161\` on Batch31 was still running at the time this fix was prepared; Batch32 triggers fresh Android and model CI.
- Latest downloaded APK is alpha.10 from successful Run \`46814187831\` (Batch30 code): 9,235,432 bytes, SHA-256 \`26708a41f1b41131d4adc0eedf37d351661825f90a5d1bbd25b6f1d4f03865c2\`; ZIP and internal checksum verified. It contains Batch30's shared lock and APPEND_OR_REPLACE application code, but predates Batch31/32 test-harness-only fixes.
- Full ProxySafe archive reconciliation and physical-device validation remain open.



## Run 17 / Batch 33 — Shared cache quota reservations (2026-12-02 UTC)

- Pre-change source of truth: `import/full-p2-2-h` HEAD `f7c4778d39ed0122050bddd3e44781631f267b76`; `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`.
- Fresh recursive Git tree census at the pre-change head: 208 entries, 153 blobs, 109 blobs under `android/P2.2-H/`. These are repository tree counts, not a reconciliation of the original 113 ProxySafe archive paths.
- Latest pre-change P2.2-H Android build Run `46814583755`: SUCCESS. Latest model/adapters Run `46814583728`: SUCCESS, 290 PASS output lines. Run30 artifact `15573715076` was downloaded: ZIP SHA-256 `fbb4707d7fc3178346870248c1dcc619ce039238801260e8f0f1d1eae0d65225`; extracted APK 9,235,432 bytes; embedded and independently calculated APK SHA-256 `e5f1e4ac6a4aa22e28b2f348cac13ff4608a3e0b4e39bbe26e2b45f42b0d9c1a`; APK ZIP integrity passed. This alpha.10 APK predates Batch33.
- Batch33 adds `DownloadCacheCoordinator`, a process-local reservation ledger shared by WorkManager and UIDT. It accounts for outstanding maximum payloads and file slots, protects active target paths from eviction, commits actual file sizes under one cache lock and cleans metadata after eviction.
- `DownloadCacheQuota` now accepts outstanding reservation totals/protected destinations and excludes .bin symlinks resolving outside the app-private cache directory.
- Both Worker and UIDT reserve cache capacity before invoking the download engine; successful download and HTTP 304 paths commit cache accounting; every exit releases the reservation.
- Added nine JUnit cases and nine standalone coordinator scenarios; included the source in the combined model suite and Worker stub compile; extended source-verifier ordering checks. App version is `0.5.0-alpha.11` / versionCode 15.
- Local Kotlin/JVM 1.9.0 validation: quota runner **7/7 PASS**; coordinator runner **9/9 PASS**; JUnit syntax check with a minimal local API stub **PASS**; Worker/UIDT type-shape compile against minimal Android/WorkManager/domain stubs **PASS**; modified shell scripts pass `bash -n`.
- These stubs do not replace authoritative Kotlin 2.0.21 model CI or Android Gradle build. New branch CI runs and the resulting APK remain pending verification.
- Coordinator reservations are process-local and non-persistent, consistent with the current default-process manifest. No cross-process guarantee is claimed.
- The original ProxySafe ZIP remains absent from the current workspace and Library search. Full 113-file path/hash reconciliation remains incomplete; Git tree counts are not substituted.
- No ADB or physical device: Android 14/16 UIDT, Task Manager stop/retry, notification, captive portal, Wi-Fi/mobile, metered/Data Saver, roaming and proxy acceptance remain pending.
- `main` remains unchanged; PR #5 remains open/draft/unmerged. No production, release, signing or secrets changes.

See `android/P2.2-H/docs/UIDT_BATCH_33.md`.


## Run 31 — Batch 33 CI and APK independently verified (2026-12-02 UTC)

- Batch33 code commit: `3e546dbda7eceab6bea803d117b135c54bfa1b82`.
- P2.2-H Android workflow Run `46818721096`: **SUCCESS**. JDK17, Android SDK35, Build Tools35.0.0, Gradle8.9, source/safety verification, `testDebugUnitTest`, `assembleDebug`, SHA-256 and artifact upload all passed. The Android log records `BUILD SUCCESSFUL in 1m 35s`.
- Model/adapters workflow Run `46818721205`: **SUCCESS**. Combined model/policy suite, persistent stores, pinned HTTP adapter, and WorkManager/transport stub compilation all passed; 300 PASS lines, zero FAIL lines. The new `DownloadCacheCoordinatorTestRunner` records **9/9 PASS**.
- Artifact ID `15574468260`, name `OPENLINK-P2.2-H-debug-apk`, artifact ZIP SHA-256 `d3e66bcd6524ce70b7a6a6afcec509eb3081649697e3bbfe9048d0b0408095f5`, expiry 2026-12-16 05:41:37 UTC.
- Downloaded artifact ZIP and extracted APK independently. APK size 9,261,616 bytes; embedded and independently calculated SHA-256 `39f0bc43e10f97c958fb028acde04a089670fec388cff90ce29fe85019525e6c`; APK ZIP integrity passed. This is `0.5.0-alpha.11`, versionCode 15.
- Fresh post-commit recursive tree census: 212 entries, 157 blobs, 113 blobs under `android/P2.2-H/` (tree not truncated). The 113 P2.2-H blobs include code, tests, scripts, configuration and reports; they are **not** proof that the separate 113-file ProxySafe source archive has been imported. Its exact path/hash reconciliation remains incomplete because the original ZIP is unavailable.
- `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; PR #5 and PR #4 remain open/draft/unmerged. No production, release, signing or secrets changes.
- No ADB or physical device: installation, Android 14/16 UIDT runtime, Task Manager stop/retry, notifications, captive portal and live Wi-Fi/mobile acceptance remain untested.

Official Android references checked this cycle:
- ExistingWorkPolicy conflict semantics: https://developer.android.com/reference/androidx/work/ExistingWorkPolicy
- User-initiated data transfer jobs and stop/retry requirements: https://developer.android.com/develop/background-work/background-tasks/uidt
- Android 16 job resource limits: https://developer.android.com/about/versions/16/behavior-changes-all


## Run 32 / Batch 34 — Resumable partial payload quota accounting (2026-12-02 UTC)

- `DownloadCacheQuota.plan` now counts persisted `.<target>.resume.part` payload bytes and file slots, so valid partials left after process death/Task Manager stop cannot disappear from quota planning.
- A partial belonging to the requested target shares the incoming replacement slot; partial payloads are never automatic LRU victims. A completed `.bin` with a partial sibling is protected until that resumable state is resolved.
- Symbolic links are excluded from payload accounting. Only completed `.bin` entries without partial siblings are eligible for LRU eviction.
- No partial or resume metadata is automatically deleted. If orphan partials exhaust the quota, new reservations fail closed; explicit discard remains available.
- App version: `0.5.0-alpha.12`, versionCode 16.
- Local Kotlin/JVM tests: quota runner **11/11 PASS**; coordinator runner **10/10 PASS**. Added JUnit case `orphanPartialPayloadsCountAgainstSharedQuota`; real Android JUnit/build CI remains pending.
- Source verifier now enforces partial-file accounting, symlink exclusion, sibling protection and regression coverage.
- No new APK is claimed until GitHub Android/model workflows complete and the artifact is downloaded and independently checked.
- The original ProxySafe 113-file ZIP and expected SHA-256 remain unavailable; full archive path/hash reconciliation is still incomplete. Tree blob counts are not a substitute.
- No physical device/ADB: installation, Android 14/16 UIDT, Task Manager stop/retry, notifications, captive portal and live Wi-Fi/mobile tests remain untested.
- `main` remains unchanged; PR #4 and PR #5 remain open/draft/unmerged. No production, release signing, secrets or default-branch changes.

See `android/P2.2-H/docs/UIDT_BATCH_34.md`.

Official Android references checked this cycle:
- UIDT stop, Task Manager process termination, retry and persistent-state requirements: https://developer.android.com/develop/background-work/background-tasks/uidt
- WorkManager unique-work conflict policies: https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/manage-work
- Android app-private cache/security guidance: https://developer.android.com/privacy-and-security/security-best-practices


### Batch 34 final source read-back

- Follow-up test refinement commit: `90e400a3cfb311e58db7b5a3d308f8470bace22b`; quota runner now explicitly tests an existing completed target plus its persisted partial as one replacement slot.
- GitHub read-back blob SHA for `DownloadCacheQuota.kt`: `05ff1fb25a554ebdc6f99d2563111e457bc420ed`; local `git hash-object` matches exactly.
- GitHub read-back blob SHA for `DownloadCacheQuotaTestRunner.kt`: `4dc56a71254eb193c5cc966b227e044ea55b8528`; local `git hash-object` matches exactly.
- GitHub read-back blob SHA for `DownloadCacheCoordinatorTestRunner.kt`: `0b771eb90ac384f627234fa824e3935cb601f91c`; local `git hash-object` matches exactly.
- Re-ran the two standalone Kotlin suites against those exact committed quota/coordinator/runner sources: **11/11 quota PASS; 10/10 coordinator PASS**.
- Android Gradle/JUnit and GitHub Actions run results remain unavailable for this cycle; no new APK is claimed.
- Current compare: `import/full-p2-2-h` is 237 commits ahead and 2 behind `main`; `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`.


### Batch 34 — transient disk peak limitation

- The 100 MiB / 10-file rule is a logical cache-payload quota, not a strict filesystem peak reservation. Replacing a completed `.bin` can temporarily coexist with a growing `.resume.part` until the atomic final move.
- `StatFs` low-storage checks are a separate guard, not a disk-block reservation.
- Next P2: model old target bytes plus the remaining bytes of a resumable partial without double-counting its persisted prefix; add boundary tests for old `.bin` + partial at multiple prefix sizes. Never discard a valid partial merely to satisfy a quota.


## Run 33 — Batch 35 transient disk-space preflight (2026-12-02 UTC)

- Added a 16 MiB disk-space safety margin and a preflight for the old target plus one full incoming representation. Required free bytes are only the remaining bytes after the persisted partial prefix, plus the remaining reservations of other active downloads and the safety margin.
- The prefix is not double-counted. Active reservation estimates shrink as a partial grows and recognize bytes already materialized in a completed replacement target.
- WorkManager and UIDT now pass a fresh StatFs(directory).availableBytes snapshot to the shared coordinator. This is a preflight, not a guaranteed filesystem reservation; other processes can still consume storage afterward.
- Fixed negative logical-growth accounting when an old cached target exceeds a new request cap; a negative reservation can no longer offset another transfer.
- Added disk-space policy and coordinator regression cases, JUnit coverage, source-verifier gates, and bumped app version to 0.5.0-alpha.13 / versionCode 17.
- Official Android references checked: https://developer.android.com/reference/android/os/StatFs ; https://developer.android.com/reference/android/os/storage/StorageManager ; https://developer.android.com/develop/background-work/background-tasks/uidt
- GitHub Actions results and a new APK are not claimed until the committed model and Android workflows pass and the artifact is independently checked.
- The original ProxySafe 113-file archive and expected SHA-256 remain unavailable for exact path/hash reconciliation. No physical Android device/ADB is available. main remains unchanged; open draft PRs remain unmerged.

See android/P2.2-H/docs/UIDT_BATCH_35.md.


### Run 49 / Run 66 — Batch 35 final CI and APK verification (2026-12-02 UTC)

- Final branch head used by both workflows: `02d2bf17556c86392eb6711194cb6f5b01630c28`.
- Android build Run `46832010113`: **SUCCESS**. JDK17, SDK35, Build Tools35, Gradle8.9, source/safety verifier, `testDebugUnitTest`, `assembleDebug`, SHA-256 and artifact upload all passed. Gradle log: `BUILD SUCCESSFUL in 1m 23s`.
- Model/adapters Run `46832010050`: **SUCCESS**. Combined model/policy suite, persistent stores, pinned HTTP adapter and Worker/transport stub compilation all passed. Log contains **310 PASS lines, 0 FAIL lines**; `DownloadCacheCoordinatorTestRunner` is **19/19 PASS**.
- Artifact ID `15580622975`, name `OPENLINK-P2.2-H-debug-apk`, ZIP size 3,281,438 bytes, ZIP SHA-256 `503da52b8eb7cc7d72225fbf4de018033066b8515d6b90f6815029da5fa846fb`.
- Downloaded the artifact and extracted the APK independently. APK size **9,275,060 bytes**; embedded and independently calculated SHA-256 both equal `5858f6d70ab95965c814ff7a03d83323cf771c58c8499fe7f5cef2a563592f35`. Outer ZIP integrity and inner APK ZIP integrity passed.
- This artifact is `0.5.0-alpha.13`, versionCode 17. It includes the Batch35 disk-space preflight and is the first verified APK for this batch.
- No ADB or physical device is available: no phone installation or Android 14/16 runtime/storage-pressure acceptance is claimed.
- Original ProxySafe archive (113 regular files, expected SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) was searched in the Library and was not found. Full path/hash reconciliation remains incomplete; repository blob counts are not proof of import.
- Current recursive tree: 214 entries, 159 blobs, 115 blobs under `android/P2.2-H/`, not truncated. Current compare: 250 commits ahead and 2 behind `main`. `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`. PRs #2, #4 and #5 remain open/draft/unmerged. No production, signing, secrets or release changes.

Run links:
- Android: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46832010113
- Models/adapters: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46832010050
- Artifact: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46832010113/artifacts/15580622975


### Batch 36 — OS-backed cross-process destination lock (2026-12-02 UTC)

- Extended DownloadDestinationLock from process-only exclusion to an in-process reentrant lock plus a Java NIO exclusive FileLock held for the entire destination lease.
- Lock files are SHA-256-named in app-private .openlink-locks; stable lock files are retained to avoid inode split races. Kernel releases the lock on abrupt process death.
- Rejects symlinked destination/lock directories and lock files; opens with NOFOLLOW_LINKS.
- Standalone Kotlin/JVM runner: **10/10 PASS**, including a real child-JVM test proving cross-process contention and reacquisition after forcible child termination.
- JUnit tests extended with lock-file retention and symlink fail-closed cases. Android build/JUnit CI for alpha.14 is pending.
- Version declared: 0.5.0-alpha.14, versionCode 18.
- Scope limitation: destination exclusion is cross-process; aggregate cache quota and daily-budget reservations remain process-local. Current Worker/UIDT components use the default app process. Lock-file garbage collection is not yet implemented.
- No physical Android device/ADB; no Android 14/16 runtime acceptance claimed. Original ProxySafe 113-file archive remains unavailable for exact path/hash reconciliation.
- Main remains unchanged; no PR merge, production, signing, secrets, or release changes.

See android/P2.2-H/docs/UIDT_BATCH_36.md.


### Batch 36 final verification — Run 55 / Run 72 (2026-12-02 UTC)

- Final Android source/report commit tested: 2fd2058a4cdd354642a7fd49a9d31b84af2160d6. Subsequent commit a8d33e88e828a7e4826edda7f17cf54d629184b4 updates only this report; e4d4437e9d0ae83d09c4a8395bbe508415030fe5 remains the prior root-status commit.
- Android Run 55 [46841742317](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46841742317): **SUCCESS**. JDK17, Android SDK35, Build Tools35, Gradle8.9, source verifier, testDebugUnitTest, assembleDebug, SHA-256 and upload all passed. Gradle reported BUILD SUCCESSFUL in 1m 19s.
- Model Run 72 [46841742131](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46841742131): **SUCCESS**. 313 PASS lines, 0 FAIL lines. Cross-process DownloadDestinationLock runner: 10/10 PASS, including child-JVM lock contention and successful reacquisition after forcible child termination.
- Artifact ID 15584072444, name OPENLINK-P2.2-H-debug-apk, ZIP size 3,283,835 bytes, ZIP SHA-256 6793569b5f04e2ec31e731430dd642297176f8bf23fdc313c1609aa510029f15. Downloaded and checked independently.
- APK version 0.5.0-alpha.14, versionCode 18; size 9,283,536 bytes; embedded and independently calculated SHA-256 ea9c2cf5640beb68ca58e9aaa32c40035ded3dbc6852e496e80123f062046850. Outer ZIP and APK ZIP integrity passed. Artifact expires 2026-12-16T08:31:03Z.
- Code/report head before this status refresh: 2a075becf2d53a27f851d656be114e116f8507be. Current recursive tree: 215 entries, 160 blobs, 116 blobs under android/P2.2-H, not truncated. Compare to main: 260 commits ahead, 2 behind, 153 changed paths. main remains f20f7f3a2fbcee7e21fd0b302c34547e372a8669. PRs #2, #4, #5 remain open/draft/unmerged.
- No physical device or ADB is available. No Android 14/16 on-device runtime, process-kill, notification, or storage-pressure acceptance is claimed.
- Original ProxySafe archive remains unavailable for exact 113-path/SHA-256 reconciliation. Current blob counts are not proof of full import.
- Cross-process locking is per destination only. Aggregate cache and daily-budget reservations remain process-local; lock files are retained and not yet garbage-collected. No production, signing, secrets, release, or main-branch changes.

Links:
- Android Run 55: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46841742317
- Model Run 72: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46841742131
- Artifact: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46841742317/artifacts/15584072444
- Batch 36 report: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_36.md


### Batch 36 docs-only confirmation — Run 56 / Run 73 (2026-12-02 UTC)

- Report update commit tested: a8d33e88e828a7e4826edda7f17cf54d629184b4. It changes Batch 36 documentation only; no application source changes after the Run55 code commit.
- Android Run 56 [46842184417](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46842184417): **SUCCESS**. Source verifier, testDebugUnitTest, assembleDebug, SHA-256 and artifact upload passed. Gradle: BUILD SUCCESSFUL in 1m 31s.
- Model Run 73 [46842184429](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46842184429): **SUCCESS**; 313 PASS lines, 0 FAIL; destination-lock runner 10/10 PASS.
- Latest artifact ID 15583909522, ZIP size 3,283,841 bytes, ZIP SHA-256 926bcdd9f2c2282c3636aeceed068f020122a471ba661aec5ec4194507374ec3. Independently downloaded; outer ZIP and APK ZIP integrity passed.
- APK remains 0.5.0-alpha.14 / versionCode 18, size 9,283,536 bytes. Embedded and independently calculated SHA-256: 801b047b7c67ca2a9c586b6e5d19411bc6d519aeb655809828ab83e55ed7f4e0. Artifact expires 2026-12-16T08:34:09Z.
- The root status update is documentation-only. No code, main, production, signing, secrets, or release changes.


### Batch 37 — durable cross-process daily budget ledger (2026-12-02 UTC)

- Implementation commit: `3f3991c9693b95390a53d0fbeda1f5f6986aee0b`. Follow-up CI integration fix: `d06574d053b43fcc1b942d6801d59a241f49ffc0`.
- Replaced the mutable SharedPreferences budget ledger with an app-private, OS-file-locked ledger. Transactions read/modify/write under a stable `FileChannel.lock()`; the state is written to a temporary file, flushed with `fd.sync()`, and atomically replaced. Legacy SharedPreferences values migrate on first use. Corrupt/unknown-version/symlink state fails closed.
- WorkManager's stable WorkRequest UUID reservation is now idempotent across process death/retry when the cap is unchanged. Its preflight no longer counts its own existing reservation as free capacity; mismatched caps fail closed.
- Standalone local Kotlin/JVM validation against the exact committed core sources: **22/22 PASS**, including a barrier-synchronized three-process race (two 4,000-byte reservations succeed under a 10,000-byte shared limit; the third is rejected), persistence after constructing a new Context/store, retry idempotency, legacy migration, stale cleanup, corrupt-state and symlink refusal.
- Added two JUnit regression tests for durable reload and corrupt-state rejection.
- The first model workflow [46854126368](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854126368) exposed a missing source input in `compile_worker_stubs.sh`; the new ledger file was added to that compilation and the source verifier in commit `d06574d`. This was an integration-test failure, not hidden; the corrected final run below passed.
- Final model run [46854403400](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854403400): **SUCCESS**, 319 PASS lines, 0 FAIL; persistent budget-store suite **22/22 PASS**; WorkManager/pinned OkHttp stub compilation **PASS**.
- Final Android run [46854403321](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854403321): **SUCCESS** on final branch head `d06574d053b43fcc1b942d6801d59a241f49ffc0`. JDK17, SDK35, Build Tools35, Gradle8.9, source verifier, `testDebugUnitTest`, `assembleDebug`, SHA-256 and artifact upload all passed.
- Artifact ID `15591051155`, name `OPENLINK-P2.2-H-debug-apk`, ZIP size 3,292,157 bytes, ZIP SHA-256 `c039432a8d7dbe9456f38acc638544a58eb64e550b43db751a32199ce6519992`. Downloaded independently; outer ZIP integrity passed.
- APK `0.5.0-alpha.15`, versionCode 19; size **9,303,576 bytes**. Embedded and independently calculated APK SHA-256 both equal `3605eda2a20667711e5e7fbdce2e5be65f39c0c6b805c2c18461d6b72e1cdef7`; APK ZIP integrity passed. Artifact expires `2026-12-16T09:48:33Z`.
- Verified local copies: `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.15_Run58.apk` and matching `.sha256`.
- No physical Android device or ADB is available; no on-device installation, Task Manager kill, Android 14/16 runtime or carrier acceptance is claimed.
- Daily budget is now durable and cross-process. Aggregate cache reservations in `DownloadCacheCoordinator` remain process-local and are still a separate backlog item. The 12-hour stale reservation TTL remains a cleanup heuristic, not proof of active job state. The ledger counts OPENLINK payload bytes only, not all phone/mobile-network traffic.
- The original ProxySafe 113-file archive was not found in the accessible Library/workspace; only workflow APK ZIPs were present. Expected source SHA-256 remains `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. Full import remains unproven.
- No main-branch, production, signing, secrets, release or PR merge changes.

Links:
- Final Android CI: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854403321
- Final model CI: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854403400
- Artifact: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46854403321/artifacts/15591051155
- Batch report: https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_37.md


### Batch 38 — durable aggregate cache reservations (2026-12-02 UTC)

- Fast-forwarded into `import/full-p2-2-h` from isolated work branches; final branch head after Batch 38 report: `9089543c4a92acbcae1222e774481ec19a776db4`. `main` remains unchanged.
- Added `android/P2.2-H/app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt`: global OS-backed ledger lock plus one stable per-target OS lock held for the complete lease. The persistent record is flushed and atomically replaced before the reservation is returned.
- `DownloadCacheCoordinator` now computes the aggregate 100 MiB / 10-file cache quota and disk preflight from live records across processes. Process death releases the per-target lock; the next ledger transaction safely prunes the stale record without a TTL.
- Commit and release remove the persisted reservation under the global lock before releasing the per-target lock. Corrupt, unknown-version, symlinked or unsafe canonical paths fail closed.
- The model runner now includes two real child-JVM cases: same-target exclusion/reacquisition after forced process death, and shared 100 MiB quota enforcement across one child plus three parent-process leases.
- Local Kotlin/JVM 1.9.0 suite against the implementation: **24/24 PASS**, including child-JVM process-death recovery, shared quota, corrupt-state refusal, symlink refusal and filesDir separation. The GitHub combined status endpoint returns no contexts and the available workflow lookup returns no push-run records; no CI success or alpha.16 APK is claimed.
- Version declared: `0.5.0-alpha.16`, versionCode 20, minSdk 29, compileSdk 35, Java 17.
- Production Worker and UIDT call sites store the ledger under `filesDir/openlink_cache_reservations`, outside the evictable payload directory. Remaining limitations: stable lock files are retained (no GC yet); `StatFs` is a preflight, not a block reservation; cache ledger reconciliation happens on the next transaction after process death; no physical device/ADB is available.
- Original ProxySafe ZIP (113 paths; SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) remains unavailable; full source path/hash reconciliation is still unproven.
- No changes to `main`, production, release signing, secrets or PR merge state; no radio interception, private scanning, network switching or captive-portal bypass.

See `android/P2.2-H/docs/UIDT_BATCH_38.md` for the final Batch 38 report.


### Archive discovery — non-matching P2.2-H ZIP found (2026-12-02 UTC)

- Library listing found `/OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip` (Library file ID `file_00000000c4f081f48ad4c7c76a8de141`, 181,884 compressed bytes). It is **not** the requested ProxySafe archive.
- Materialized to `/mnt/data/openlink-import/OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip`.
- Actual ZIP SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`; ZIP integrity passed.
- Archive contains **110 regular files** and **424,474 uncompressed bytes**, versus the required ProxySafe archive's **113 files**, **432,419 bytes**, and SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. Name, count, size and digest all differ; no identity claim is made.
- This candidate is an older snapshot: its `OkHttpPinnedDownloadHttpClient.kt` forces `Proxy.NO_PROXY`, and its `RESEARCH_P2_2D.md` documents disabling HTTP proxy use. The current GitHub branch instead contains `SystemProxyPolicy` and a guarded `ProxySelector` that refuses direct transport when the system proxy is missing, ambiguous or non-DIRECT. Importing the older transport over the current branch would regress this no-proxy-bypass safeguard; the candidate was **not imported**.
- The candidate does contain a root Gradle project, but the current branch already has `android/P2.2-H/settings.gradle.kts`, `build.gradle.kts` and `gradle.properties`; it is not a missing-project fix.
- Candidate-only validation: `scripts/run_all_model_tests.sh` exit 0 with **218 PASS lines**; `scripts/verify_source.py` PASS; `scripts/compile_worker_stubs.sh` PASS; `scripts/check_mainactivity_syntax.sh` PASS. No Android Gradle build was attempted from this candidate because Gradle/Android SDK are not installed in this container.
- Exact 113-file ProxySafe archive remains outstanding. Keep the 110-file candidate as a comparison/reference only; do not overwrite the current guarded proxy policy.


### Artifact recheck — alpha.15 remains the latest verified APK (2026-12-02 11:25 UTC)

- GitHub artifact `15591051155` remains unexpired; expiry `2026-12-16T09:48:33Z`; artifact ZIP digest `c039432a8d7dbe9456f38acc638544a58eb64e550b43db751a32199ce6519992`.
- Artifact workflow Run 58 `46854403321` was built from code head `d06574d053b43fcc1b942d6801d59a241f49ffc0` (alpha.15), not the later Batch 38/alpha.16 source.
- Local APK `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.15_Run58.apk`: 9,303,576 bytes; SHA-256 `3605eda2a20667711e5e7fbdce2e5be65f39c0c6b805c2c18461d6b72e1cdef7`; checksum sidecar matched and `unzip -t` reported no errors.
- Batch 38 combined commit status still returns no contexts and no push-run records via the available connector. No alpha.16 APK or new CI success is claimed.


### Batch 39 — correction du garde-fou CI et validation alpha.16 (2026-12-02 UTC)

- Commit de correction : `8a4102572528c925b7336e8aac31ca8756fb0c2d` sur `import/full-p2-2-h`.
- Cause des échecs Android Run 60–62 : `verify_source.sh` avait bien été actualisé pour vérifier les nouveaux appels `DownloadCacheCoordinator.tryReserve(..., ledgerDirectory)`, mais les deux contrôles d'ordre Worker/UIDT recherchaient encore l'ancienne signature à quatre arguments. Les lignes de contrôle ont été alignées sur les appels à cinq arguments incluant `filesDir/openlink_cache_reservations`. Aucun changement de logique de téléchargement n'a été effectué dans ce correctif.
- Read-back : blob du vérificateur `0a7452e9299b1da736fdf9cf41902bb500c93620`; les deux nouveaux motifs Worker/UIDT sont présents.
- Android Run 63 [46875779828](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46875779828) : **SUCCESS** sur le commit final. JDK 17, Android SDK 35, Build Tools 35.0.0, Gradle 8.9, vérificateur source, `testDebugUnitTest`, `assembleDebug`, SHA-256 et upload réussis. Gradle : BUILD SUCCESSFUL en 1 min 31 s.
- Model Run 80 [46875779883](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46875779883) : **SUCCESS**, 324 lignes PASS, 0 FAIL ; compilation Worker + adaptateur HTTP épinglé contre stubs réussie.
- Version compilée : `0.5.0-alpha.16`, versionCode 20, minSdk 29, compileSdk 35.
- APK téléchargé depuis l'artefact GitHub `15601355032`, ZIP SHA-256 `360fd9d8d47e8727e050f467aad02980b8e17c9c4d2721d6d7e9ad9eb20349a3`. APK extrait : 9,328,456 octets, SHA-256 `6eb3e38247c46fcafd658c8f95c831e0fcd82b7d0b0c3944abbe1d01876a2594`; sidecar interne identique, intégrité ZIP du conteneur et de l'APK PASS. Copie vérifiée : `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.16_Run63.apk`.
- Artefact expire le 16 décembre 2026 à 11:56:16 UTC.
- Le tree de la branche finale contient 220 entrées, 165 blobs dont 121 sous `android/P2.2-H/`, sans troncature. `main` reste à `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; comparaison : 288 commits en avance, 2 en retard. PR #2, #4 et #5 restent ouvertes, draft et non fusionnées.
- Le ZIP ProxySafe exact de 113 fichiers n'est toujours pas présent dans la bibliothèque. Le candidat de 110 fichiers `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip` reste non importé car son SHA-256 diffère et son ancien transport impose `Proxy.NO_PROXY`, ce qui réintroduirait un contournement du proxy système.
- Limites : aucun téléphone/ADB pour l'installation physique ; aucun test Android 14/16 réel, Task Manager Stop, Wi-Fi/cellulaire, roaming ou portail captif. Un avertissement non bloquant subsiste sur `Notification.Builder.addAction` déprécié.
- Recherche officielle : UIDT API 34+, lancement depuis une fenêtre visible, notification et estimation réseau ; Task Manager Stop peut tuer immédiatement le processus sans `onStopJob()`, d'où la nécessité de persister l'état ([Android UIDT](https://developer.android.com/develop/background-work/background-tasks/uidt)). Android 16 applique des quotas d'exécution aux jobs WorkManager/JobScheduler/DownloadManager et recommande de journaliser les stop reasons ([Android 16](https://developer.android.com/about/versions/16/behavior-changes-all)). Les `FileLock` sont détenus au niveau JVM et ne remplacent pas une synchronisation des threads ([FileLock API](https://developer.android.com/reference/java/nio/channels/FileLock)).
- Prochain lot : nettoyage borné et sûr des fichiers de verrouillage orphelins sous le verrou global, puis observabilité des stop reasons et validation sur appareil. Ne jamais supprimer un fichier de verrou actif ni contourner les contraintes UIDT.

Voir aussi [rapport Batch 39](UIDT_BATCH_39.md).


### Batch 40 — nettoyage borné des verrous de destination (2026-12-02 UTC)

- Nouveau DestinationLockRegistry.kt : un fichier permanent .openlink-locks/.registry.lck sérialise les ouvertures/acquisitions de verrous SHA-256 avec le nettoyage. Le verrou global n'est détenu que pendant l'ouverture/acquisition, pas pendant le téléchargement.
- DownloadDestinationLock.tryAcquire passe désormais par ce verrou de registre. Le ramasse-miettes supprime un fichier .lck uniquement après acquisition exclusive de son verrou sous le même verrou global ; les verrous actifs, liens symboliques, fichiers non réguliers et noms inconnus sont conservés. Le fichier .registry.lck est permanent.
- Nettoyage borné à 32 entrées et 16 suppressions par appel, déclenché dans DownloadCacheCoordinator.tryReserve. Une contention reporte la maintenance ; une erreur d'intégrité de chemin refuse la réservation.
- Scripts de compilation Worker, HTTP épinglé, moteur de téléchargement et suite modèles alignés sur le nouveau fichier. run_download_engine_tests.sh a été corrigé en une seule invocation kotlinc cohérente.
- Tests locaux Kotlin/JVM : DownloadDestinationLockGcTestRunner 6/6 PASS, y compris contention interprocessus du verrou global, protection d'un verrou actif, mort forcée d'un processus, récupération et nettoyage borné. Ces tests locaux ne constituent pas un build Android.
- Version demandée au build : 0.5.0-alpha.17, versionCode 21. Commit applicatif fee1037b573f9a0f34bf9b03aabcab3af3e3f415 ; arbre Git ab7f4877656580cfba696284e4e75ff044fcc919 (224 entrées, 169 blobs, 123 blobs P2.2-H, arbre non tronqué).
- Limites : le verrou .registry.lck reste permanent ; le nettoyage n'est pas périodique et ne touche pas les verrous internes du ledger de réservations cache. Pas d'ADB/appareil. L'archive ProxySafe 113 fichiers (SHA-256 87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a) reste non réconciliée ; le candidat 110 fichiers avec Proxy.NO_PROXY reste exclu.
- Aucun changement de main, production, secrets, signature, release ou fusion de PR.

Voir docs/UIDT_BATCH_40.md.


#### Vérification CI et APK — résultat du cycle

- Après lecture de la référence GitHub, le HEAD de la branche est fee1037b573f9a0f34bf9b03aabcab3af3e3f415. La comparaison avec main confirme 291 commits en avance et 2 en retard ; main reste f20f7f3a2fbcee7e21fd0b302c34547e372a8669.
- Les workflows P2.2-H sont configurés sur push vers import/full-p2-2-h et workflow_dispatch. Toutefois, la requête des exécutions par branche et par commit renvoie 0 run pour le commit Batch 40 ; les statuts combinés sont vides. Le connecteur GitHub disponible expose la lecture des workflows mais pas leur dispatch manuel. Le push direct depuis le conteneur reste bloqué par la résolution DNS de github.com.
- Conséquence : CI Android/Gradle, JUnit complet, assembleDebug et APK alpha.17 ne sont pas validés pour fee1037. Aucun succès CI ni APK alpha.17 n'est revendiqué.
- Dernier APK effectivement vérifié : alpha.16, Run 63 (46875779828), artefact 15601355032, encore non expiré au contrôle (expiration 2026-12-16T11:56:16Z). SHA-256 APK : 6eb3e38247c46fcafd658c8f95c831e0fcd82b7d0b0c3944abbe1d01876a2594. Fichier local re-vérifié, archive APK intègre.
- Étape de validation restante : déclencher normalement les workflows P2.2-H par un push Git standard ou workflow_dispatch, puis vérifier les logs, tests, assembleDebug, artefact et SHA-256.


### Batch 41 — observabilité des motifs d'arrêt WorkManager / UIDT (2026-12-02 UTC)

- La version alpha.17 issue du Batch 40 a été effectivement compilée après le rapport initial : Android Run 64 [46882831550](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46882831550) SUCCESS ; Model Run 81 [46882831474](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46882831474) SUCCESS.
- Artefact alpha.17 ID 15603628536, ZIP SHA-256 8f6aa4b2227752024ee329c8b3dd7fa924bd940ca6cf5d2337058d3d0fc7ff90 ; APK 9 341 164 octets, SHA-256 0665121d5d8d0d6676c9c1c042a8e1f8d24a79eddc1c93b39dcea07c2e1ba4da. ZIP externe, checksum interne et archive APK vérifiés.
- Batch 41 ajoute WorkStopReasonFormatter.kt, qui traduit les constantes publiques WorkInfo/JobScheduler en libellés français, y compris quota, connectivité, batterie, stockage, timeout, préemption, arrêt utilisateur, restriction arrière-plan, standby, traitement système et motif inconnu.
- MainActivity affiche le motif UIDT déjà enregistré et lit WorkInfo.stopReason seulement à partir d'Android 12/API 31. Cette valeur WorkManager provient de l'état persistant WorkInfo (raison de la tentative précédente) ; elle n'est pas inventée ni inférée depuis l'état réseau.
- UidtDownloadScheduler.writeStatus conserve apply() pour les mises à jour fréquentes de progression, mais utilise commit() pour les motifs d'arrêt et états terminaux (interrompu, annulation demandée, annulé) afin de vider le petit enregistrement avant le retour de onStopJob().
- Test local Kotlin/JVM du formateur : 19/19 PASS avec un stub limité aux constantes publiques. JUnit Android et assembleDebug attendent le workflow déclenché par le commit Batch 41.
- Limite importante : lorsque l'utilisateur arrête un UIDT depuis Task Manager, Android peut tuer le processus sans appeler onStopJob() ; aucun code ne peut garantir l'enregistrement d'un motif dans ce cas. Le statut partiel déjà écrit reste la source de reprise manuelle. WorkManager expose WorkInfo.stopReason sur API 31+ ; sous Android 10/11, le détail n'est pas exposé par cette API.
- Version staging : 0.5.0-alpha.18, versionCode 22. Aucun changement de main, aucune fusion, aucun changement de signature/secrets/release.

Voir rapport Batch 41 : docs/UIDT_BATCH_41.md.


### Vérification finale Batch 41 — alpha.18 (2026-12-02 UTC)

- Commit applicatif : 100c3bce7acd179208515cf400e32468de787a5a. HEAD documentaire de la branche avant ce suivi : même commit.
- Arbre Git récursif vérifié après commit applicatif : 229 entrées, 174 blobs, 127 blobs sous android/P2.2-H, non tronqué.
- Comparaison avec main : 293 commits en avance, 2 en retard ; main inchangée à f20f7f3a2fbcee7e21fd0b302c34547e372a8669.
- Android Run 65 [46896331832](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46896331832) SUCCESS ; Model Run 82 [46896331330](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46896331330) SUCCESS.
- Modèles/adaptateurs : 332 PASS, 0 FAIL ; WorkStopReasonFormatterTestRunner 19/19 ; compile_worker_stubs PASS.
- Android : source verifier PASS, JDK17, SDK35/Build Tools 35.0.0, Gradle8.9, testDebugUnitTest PASS, assembleDebug PASS, SHA-256 et upload PASS. BUILD SUCCESSFUL en 1 min 41 s.
- Artefact alpha.18 ID 15612381068, ZIP SHA-256 ed99bfa56250c6408bbd46b59b4b4c70d2a75e779bf096cd364691edc618dfa4, expiration 2026-12-16T13:55:15Z.
- APK 9 343 436 octets, SHA-256 91ee39b6acf9d40e12c73b8aac6427c684ab4d57b6df9fd2349ca05614b54c88 ; checksum interne et intégrité ZIP vérifiés.
- Version 0.5.0-alpha.18, versionCode 22. Avertissements non bloquants : sdkmanager CLI déprécié et Notification.Builder.addAction(int, CharSequence, PendingIntent) déprécié.
- Aucun téléphone/ADB : aucune installation physique revendiquée. Archive ProxySafe originale 113 fichiers toujours non réconciliée ; le candidat 110 fichiers avec Proxy.NO_PROXY reste exclu. PR #2, #4, #5 toujours ouvertes/brouillon/non fusionnées ; Issue #3 ouverte.
- Aucun changement de main, production, secrets, signature, release ou état de fusion.

Voir docs/UIDT_BATCH_41.md.


### Batch 42 — diagnostic local des fins de processus Android (2026-12-02 UTC)

- Ajout de `ProcessExitDiagnostics.kt` (modèle JVM pur) et `ApplicationExitInfoReader.kt` (lecture `ActivityManager.getHistoricalProcessExitReasons` pour le seul package OPENLINK, API 30+, cinq entrées maximum).
- MainActivity affiche un historique local et actualisable. Les horodatages invalides sont rejetés, les descriptions Android sont nettoyées et plafonnées à 180 caractères ; aucun PID, trace ANR/tombstone, process-state payload ou téléversement n'est utilisé.
- Les motifs sont interprétés de façon conservatrice. `REASON_USER_REQUESTED` ne prouve pas un arrêt UIDT via Task Manager ; les raisons App Freezer (API 33) et package update/state (API 34) sont API-gated.
- Ajout de six tests JUnit et d'un runner autonome. Runner Kotlin/JVM local : **19/19 PASS** (Kotlin 1.9.0, JDK 21). Le modèle et le runner ont été compilés et exécutés localement.
- Version staging portée à `0.5.0-alpha.19`, versionCode `23`. Commit correctif MainActivity : `db35f20ae1b1daae5241d618ff16372fce5115d2`.
- CI alpha.19 non confirmée : statuts combinés vides et aucun run PR associé au commit ; aucun APK alpha.19 revendiqué. Dernier APK vérifié : alpha.18, Run 65, artefact `15612381068`.
- Le ZIP local `OPENLINK-P2.2-H-Run-46814583755.zip` est un artefact APK-only (2 entrées : app-debug.apk et checksum), SHA-256 `fbb4707d7fc3178346870248c1dcc619ce039238801260e8f0f1d1eae0d65225`, et non l'archive ProxySafe 113 fichiers. L'archive source exacte reste absente.
- `main` reste `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; aucune fusion, aucun changement de production, signature ou secret. PR #2/#4/#5 ouvertes, brouillon et non fusionnées ; Issue #3 ouverte.

Voir `docs/UIDT_BATCH_42.md`.


## Batch 43 — durcissement des fichiers de reprise (2026-12-02 UTC)

- `DownloadResumeStore` vérifie le parent réel et refuse les parents symboliques/non canoniques. Les fichiers partiels, métadonnées et temporaires sont ouverts en `NOFOLLOW_LINKS`; seules les entrées régulières sont lues.
- La taille du partiel est relue après le parsing des métadonnées. L'écriture temporaire ne suit pas les liens symboliques; le repli de move ne s'applique qu'à `AtomicMoveNotSupportedException`. `clear()` supprime au plus le lien lui-même dans un parent validé, jamais sa cible.
- Quatre régressions symlink ajoutées (partiel, métadonnées, temporaire, parent) ; les cibles externes restent intactes. Runner local Kotlin/JVM : 12/12 PASS.
- `DownloadResumeStoreTestRunner` ajouté à `run_all_model_tests.sh`; `verify_source.sh` exige les tests et les invariants `NOFOLLOW_LINKS`.
- Version staging `0.5.0-alpha.20`, versionCode 24. CI Android/Model et APK attendent la validation du commit Batch 43.
- Aucun changement de `main`, aucune fusion, aucun changement de production, signature ou secrets. Aucun test matériel revendiqué.

Voir `android/P2.2-H/docs/UIDT_BATCH_43.md`.


### Vérification finale Batch 43 — alpha.20 (2026-12-02 UTC)

- Android Run 75 [46914430613](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46914430613) SUCCESS sur `a3e93889502264a836abc69014986eb4ed17b7d7` : JDK17, SDK35/Build Tools 35.0.0, Gradle8.9, source verifier, `testDebugUnitTest`, `assembleDebug`, SHA-256 et upload réussis ; BUILD SUCCESSFUL en 2 min 9 s.
- Model Run 92 [46914430632](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46914430632) SUCCESS ; `DownloadResumeStoreTestRunner: 12/12 PASS`, y compris dans la suite combinée et le test séparé des stores persistants.
- Version construite : `0.5.0-alpha.20`, versionCode 24, minSdk29, compileSdk35.
- Artefact 15624942052, ZIP 3 315 105 octets, SHA-256 `ff251659fc5b1186369d065d58d2ec33f1c120fbd92ec1666c3acbdc9ec7b090`, expiration 2026-12-16T15:28:15Z.
- APK : 9 362 232 octets, SHA-256 `8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca`. Checksum interne et intégrité ZIP vérifiés. Copie locale `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.20_Run75.apk` et sidecar.
- Aucun appareil/ADB : pas de test physique. Archive ProxySafe exacte toujours absente ; candidat de 110 fichiers non importé. Aucun changement de main, production, signature, secrets ou release ; aucune fusion de PR.

Voir `android/P2.2-H/docs/UIDT_BATCH_43.md`.


## Batch 44 — reprise manuelle sûre (2026-12-02 UTC)

- Ajout de \`DownloadRecoveryAdvisor.kt\` et intégration d'un bouton « Vérifier une reprise locale » dans \`MainActivity\`.
- La politique ne planifie jamais un transfert. Elle propose uniquement une reprise manuelle après contrôle du fichier partiel, URL source identique, URL effective HTTPS, ETag fort, taille partielle/total sous le plafond, état des travaux connu, absence de transfert actif, réseau par défaut validé, budget disponible et verrou de destination acquis.
- L'état WorkManager unique et le job UIDT stable sont inspectés avant toute offre. Une erreur de lecture du planificateur échoue en mode fermé ; un transfert actif n'est jamais dupliqué.
- Une annulation explicite enregistrée exige une nouvelle confirmation manuelle. \`ApplicationExitInfo.REASON_USER_REQUESTED\` reste une information contextuelle du processus et n'est pas assimilée à une annulation de téléchargement ou à un arrêt Task Manager UIDT.
- Le bouton n'envoie aucune requête réseau et ne planifie rien avant le second clic « Reprendre manuellement ». Le Worker/UIDT revalide ensuite les contraintes, le proxy, le budget, le verrou et la réponse HTTP 206 / ETag.
- Tests Kotlin/JVM locaux de la politique : 18/18 PASS avec stubs minimaux ; huit méthodes JUnit ajoutées. La compilation Gradle, la CI Android et l'APK alpha.21 restent à confirmer.
- Version staging : \`0.5.0-alpha.21\`, versionCode 25, minSdk 29, compileSdk 35.
- Aucun changement de \`main\`, aucune fusion, aucune modification de production, signature, secrets ou release. Aucun test physique revendiqué.
- Archive ProxySafe originale toujours manquante : 113 fichiers, 432 419 octets, SHA-256 \`87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a\`. Le ZIP candidat de 110 fichiers qui force \`Proxy.NO_PROXY\` reste exclu.

Rapport : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_44.md


### Batch 44 — reprise manuelle et CI (2026-12-02 UTC)

- Ajout de \`DownloadRecoveryAdvisor.kt\`, huit tests JUnit et un runner autonome 18/18 PASS. La politique est locale et pure : elle ne planifie jamais un transfert. Le bouton MainActivity « Vérifier une reprise locale » propose une seconde confirmation seulement si le fichier partiel, l'URL source/effective HTTPS, l'ETag fort, les tailles, l'état WorkManager/UIDT, le réseau validé, le budget et le verrou de destination sont acceptables.
- Les erreurs de lecture des travaux actifs échouent en mode fermé. Un travail actif n'est pas dupliqué. Un arrêt volontaire antérieur n'est jamais relancé automatiquement ; il faut une confirmation explicite. ApplicationExitInfo reste un contexte non causal, pas une preuve de l'annulation d'un transfert.
- Version staging déclarée : \`0.5.0-alpha.21\`, versionCode 25. Les types du conseiller sont \`internal\` pour ne pas exposer le modèle interne \`ProcessExitRecord\`.
- Tests locaux : 18/18 assertions Kotlin/JVM avec stubs minimaux ; test JUnit compilé syntaxiquement contre stubs ; \`bash -n\` du script dédié PASS. Aucun Gradle/Android JUnit local n'est revendiqué.
- Les commits GitHub créés par le connecteur n'ont déclenché aucun run push. Pour vérifier le déclenchement PR, le workflow modèle a reçu un événement \`pull_request\`, puis un PR temporaire #6 a été ouvert vers la branche staging et fermé sans fusion. Aucun run pull_request n'a été créé non plus ; statuts combinés vides. PR #6 : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/pull/6. Aucun APK alpha.21 n'est revendiqué.
- Dernier APK vérifié : alpha.20, artefact 15624942052, 9 362 232 octets, SHA-256 \`8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca\`; intégrité ZIP recontrôlée dans ce cycle.
- Le connecteur ne fournit pas d'action workflow_dispatch et les runs déclenchés par ses commits/PR ne sont pas disponibles. Il faut une exécution déclenchée par un push/dispatch autorisé hors de ce connecteur pour valider alpha.21.
- Aucune modification de \`main\`, aucune fusion, aucun changement de production, signature, secrets ou release. Aucun test matériel revendiqué.
- L'archive ProxySafe exacte de 113 fichiers reste introuvable ; le candidat de 110 fichiers forçant \`Proxy.NO_PROXY\` reste exclu.

Rapport : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_44.md


## Batch 45 — UIDT / WorkManager stop-reason namespaces (2026-12-02 UTC)

- Found a diagnostic namespace mismatch: `MainActivity` passed `JobParameters.getStopReason()` to the WorkManager `WorkStopReasonFormatter`.
- Added `JobSchedulerStopReasonFormatter` and routed only the UIDT status display through it. WorkManager continues to use `WorkStopReasonFormatter`.
- API 31–35 JobScheduler reasons 0–15 are mapped; API 36+ code 16 is labeled as `STOP_REASON_TIMEOUT_ABANDONED` with uncertainty preserved. Before API 31, stop reason is reported unavailable. Unknown and WorkManager-only negative sentinels remain unknown in the JobScheduler namespace.
- Added three JUnit tests, a standalone runner and script. The combined model suite and source verifier now require the new module.
- Local runner: **22/22 PASS** (Kotlin 1.9.0 / JDK 21). JUnit source compiled against stubs; this is not a real Gradle/JUnit execution. Shell syntax PASS. GitHub read-back verified the formatter, test, runner, script, MainActivity integration and CI gate.
- Fresh official references: JobParameters API / code 16 API36, UIDT Task Manager behavior, WorkInfo API and AndroidX WorkInfo source. See `android/P2.2-H/docs/UIDT_BATCH_45.md`.
- Last code commit: `d2365cf46ca9b2345287fc4d465a1ee7a43d671a`; Batch 45 report commit: `59b92098a4d5cd4774fade3421056c9e1e741470`.
- Final push-run lookup for the last code commit: no workflow runs; combined status empty. No Android Gradle CI or alpha.21 APK is claimed. Staging version remains `0.5.0-alpha.21`, versionCode 25.
- Latest verified APK remains alpha.20, artifact `15624942052`, size 9,362,232 bytes, SHA-256 `8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca`; local checksum and ZIP integrity reverified.
- Branch comparison after code changes: `import/full-p2-2-h` 335 commits ahead / 2 behind `main`. `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`. PR #2/#4/#5 remain open/unmerged; #6 closed unmerged. Issue #3 remains open.
- Exact ProxySafe 113-file archive is still missing; the 110-file `Proxy.NO_PROXY` candidate remains excluded. No physical Android 14/16 device test, no merge, production, signing, release or secret change.


## Batch 46 — diagnostics des jobs UIDT en attente (2026-12-02 UTC)

- Correction d'un faux état « en attente » : `JobScheduler.allPendingJobs` inclut aussi les jobs déjà en cours. `MainActivity` utilise maintenant `getPendingJobReason()` (API 34+) pour distinguer PENDING, EXECUTING, MISSING et UNAVAILABLE.
- Ajout du formateur des motifs JobScheduler 0–15 et du code 16 API 36 (échéance non atteinte), du lecteur fail-closed, des tests JUnit/JVM et des contrôles CI source. L'API multi-raisons API 36 reste non utilisée car compileSdk demeure 35 ; l'UI précise qu'une seule cause est rapportée.
- Tests locaux Kotlin/JVM avec stubs : **35/35 PASS**. Gradle/Android JUnit/assembleDebug non exécutés localement (Gradle et SDK absents).
- Version staging : `0.5.0-alpha.22`, versionCode 26. Commit applicatif : `74d94920928a21f9ad41494d0b00279430fa0644`. Aucun workflow push/PR ni statut combiné n'est apparu pour ce commit via les outils disponibles ; aucun APK alpha.22 n'est revendiqué.
- Dernier APK vérifié : alpha.20, artefact `15624942052`, 9 362 232 octets, SHA-256 `8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca` ; checksum et ZIP revérifiés.
- Comparaison de branche avant cette mise à jour documentaire : `import/full-p2-2-h` 351 commits en avance / 2 en retard sur `main` ; `main` reste `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`. PR #2/#4/#5 ouvertes, brouillon, non fusionnées ; PR #6 fermée sans fusion ; Issue #3 ouverte.
- Archive ProxySafe exacte (113 fichiers, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) toujours introuvable. Aucun essai matériel Android 14/16, aucune fusion, aucun changement production/signature/secrets/release.
- Rapport : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_46.md


## Batch 47 — validation CI et APK alpha.22 (2026-12-02 UTC)

- Validation Android du commit applicatif `74d94920928a21f9ad41494d0b00279430fa0644` : Run [46940603365](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46940603365) **SUCCESS**. JDK 17, SDK 35 / Build Tools 35.0.0, Gradle 8.9, vérificateur source, `testDebugUnitTest`, `assembleDebug`, SHA-256 et upload réussis. `BUILD SUCCESSFUL in 2m 4s`.
- Validation modèles/adaptateurs : Run [46940603500](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46940603500) **SUCCESS**. 358 lignes de journal contenant PASS, 0 FAIL. Suites principales : JobScheduler pending 35/35, JobScheduler stop 22/22, WorkManager stop 19/19, process-exit 19/19, recovery advisor 18/18, destination-lock GC 6/6, cache coordinator 24/24, resume store 12/12, budget store 22/22, OkHttp épinglé 8/8, cache local 20/20.
- Artefact `15638578183` (`OPENLINK-P2.2-H-debug-apk`) : ZIP 3 327 062 octets, SHA-256 `dd91e18f96f24ac94a3fa7c2b7dd5be0427332e5db243bc794dde54bbc83623f`. APK extrait 9 390 780 octets, SHA-256 `844750d5a79479cacaa6602d9f4da77eb545e7119bd4a1cc7595293193226883`. Checksum embarqué et checksum recalculé identiques ; intégrité ZIP de l'artefact et de l'APK PASS. Expiration : 2026-12-16 18:31:19 UTC.
- Alpha.22 est donc maintenant réellement compilée et validée CI ; cela corrige l'ancien statut « build en attente » de Batch 46. Aucune installation sur téléphone n'est revendiquée : ADB et appareil physique absents.
- Branche au moment de la vérification : `import/full-p2-2-h`, 352 commits ahead / 2 behind `main`. `main` reste `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`. PR #2/#4/#5 ouvertes, draft, non fusionnées ; PR #6 fermée sans fusion ; Issue #3 ouverte.
- Archive ProxySafe exacte toujours absente (113 fichiers, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`). Le candidat de 110 fichiers avec `Proxy.NO_PROXY` reste exclu. Aucun changement production, signature, release ou secrets.
- Rapport : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/blob/import/full-p2-2-h/android/P2.2-H/docs/UIDT_BATCH_47.md
