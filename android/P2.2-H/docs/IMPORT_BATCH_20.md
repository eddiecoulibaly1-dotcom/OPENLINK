# Import Batch 20 — CI recovery, source-layout resolver, and compile stubs

Date: 2026-12-01 UTC

## Verified repository state

- Default branch `main`: `f20f7f3a2fbcee7e21fd0b302c34547e372a8669` (unchanged).
- Staging branch `import/full-p2-2-h`: `1bb7f4721b224b1d4025f912a18198da5bfa0409` at CI Run 16.
- Diagnostic PR #5 remains open/draft/unmerged.
- Fresh Git tree census: 115 blobs total; 73 blobs under `android/P2.2-H/` (60 code/script blobs and 13 batch reports). The prior archive ledger remains 57/113 paths (54 exact, 3 modified). The ledger/tree path discrepancy is not reconciled because the original ZIP is not present in this workspace.

## CI fixes

1. SDKMAN initialization failed under `set -u` (`SDKMAN_CANDIDATES_API` unbound). Removed nounset only for the SDKMAN install step; retained `errexit` and `pipefail`.
2. Combined suite initially assumed every imported source/runner lived inside `android/P2.2-H/`. Added a fail-closed path resolver that uses staging paths first and repository-root staging paths for earlier batches.
3. Kotlin test stub `scripts/test-stubs/okhttp3/Http.kt` had a missing generic closing bracket; fixed the syntax.
4. Worker compile script referenced Android stub directories not present in the tree. Added four non-archive test-only stub files for Context/SharedPreferences, ConnectivityManager/NetworkCapabilities, BatteryManager/StatFs, and WorkManager.
5. WorkManager compile stub initially declared abstract `doWork()` on a non-abstract class; changed the stub to abstract.
6. CI now verifies the Kotlin 2.0.21 pin and runs `bash -n` on all imported shell scripts before model tests.

## CI evidence

- Run 16: [46770455627](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46770455627), head `1bb7f4721b224b1d4025f912a18198da5bfa0409`, **SUCCESS**.
- JDK 17 setup and Kotlin 2.0.21 verification: PASS.
- Shell syntax validation: PASS.
- Combined model/policy suite: **227 PASS lines**.
- Persistent stores and HTTP adapter suites: **51 PASS lines** (daily budget store 16, resume store 8, pinned OkHttp adapter 7, cache 20).
- Worker + pinned transport stub compile: PASS.
- Total test PASS output lines across the run: **279**. These are local/model/stub tests, not Android instrumentation or device/network acceptance.

## Local validation and limits

- The four test-only Android/WorkManager stub files compiled locally with the available Kotlin 1.9.0 compiler using language-version 2.0 (experimental flag). CI Run16 verifies the actual Worker and transport source against these stubs.
- This is not an Android SDK/Gradle build. The full `android/P2.2-H` project still lacks root settings/build files and the remaining archive source.
- The original 113-file ZIP was absent from `/mnt/data` during this cycle; no additional archive source was claimed imported.
- Run50 diagnostic APK remains the only verified APK; physical installation and live network testing remain unperformed.

## Next

1. Obtain the verified ProxySafe ZIP through a supported upload/direct-push route and finish the 113-file import.
2. Restore a complete Android Gradle project (JDK17, SDK35, Gradle8.9), run unit tests/assembleDebug, inspect APK and checksum.
3. Validate on a real phone: user-authorized networks, captive portal, metered/Data Saver/roaming, proxy, HTTPS probe, interruption/resume.
4. Review signed-URL metadata retention/backup, cache concurrency, and Android 16 job stop reasons before release.
