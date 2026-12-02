# OPENLINK RF Mobile — Run 37: callback race correction and CI diagnosis

Date: 2026-12-02 01:50 UTC

## Repository state
- Repository: `eddiecoulibaly1-dotcom/OPENLINK`
- Default branch `main` remains at `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; no main change.
- Import branch head after this cycle: `82ddfe6a366633b989f5246759fb1dc86f5ba7b1`.
- Compare `main...import/full-p2-2-h`: 201 commits ahead, 2 behind, 123 changed paths in the compare response.
- PR #5 remains open, draft and unmerged.
- The compare response is not a complete recursive tree census; no new 113-file import count is claimed.

## Verified Android artifact from Run 36
- Workflow Run [46782353326](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46782353326) on commit `f8be08d19f3d9b4b45b3783e72bade48260259ae`: SUCCESS.
- JDK 17, Android SDK 35 / Build Tools 35.0.0, Gradle 8.9, source/safety verification, `testDebugUnitTest`, `assembleDebug`, SHA-256 and artifact upload passed.
- Artifact ID `15556558873`, ZIP SHA-256 `8690d77236c15f6e70a92019da86d6a75e021a6e28fdb017db53b47ea0056b67`.
- Artifact downloaded again this cycle. ZIP integrity PASS; APK size 9,152,308 bytes; APK SHA-256 `987074eae6dc1f87915fce0b5bdd53d9aaf1e9d1bdbbff3a5f07067e7126f73b`; embedded checksum matches; APK archive integrity PASS; DEX, manifest and resources present.
- This APK was built before the Run37 callback and demo Gradle corrections. A fresh APK containing those latest changes is not yet verified.

## Batch 23 — Android default-network callback race
- Android's official `ConnectivityManager.NetworkCallback` guidance explicitly says not to call synchronous `getNetworkCapabilities()` / `getLinkProperties()` from `onAvailable()` or `onLost()`, because results can be stale or null. Use the ordered `onCapabilitiesChanged()` callback instead.
- MainActivity previously called `refreshNetworkSnapshot()` (which synchronously queried `activeNetwork` and `getNetworkCapabilities()`) from both `onAvailable()` and `onLost()`, and repeated a synchronous refresh immediately after callback registration.
- Corrected MainActivity: initial snapshot remains a one-time Activity setup read; callback lifecycle now renders a pending state on `onAvailable()` / `onLost()`; authoritative capability data is rendered only from the callback argument in `onCapabilitiesChanged()`; `onStart()` no longer races the callback with a synchronous query.
- Added immutable `DefaultNetworkCallbackState` reducer and five JUnit transition tests (initial, available, capabilities, lost, replacement network).
- Source and test were read back from GitHub; Git blob hashes match exactly:
  - helper `86d7c98416967a5f6dca883a08ad833f8de99106`
  - tests `d71e1e0c26e48e1b7d9c375b8163e54f741fa60d`
- Local Kotlin 1.9.0 harness using the exact helper source: **5/5 PASS**. The five JUnit tests have not yet been confirmed by a new Gradle CI run.

Commits:
- `118a59d134cac7ff613c5e93ee89220be19be249` — state reducer
- `4aac529e7bd226d4b3acb29f68df29adffba57f6` — JUnit tests
- `8f3c6189f521df777e8963c3e431184572a4825c` — first callback fix
- `95e8cb8934fcd154dea263300202e193eb77f2c2` — lost-state pending correction
- `182abe019d428539249f4398458f0dc5e24b4aff` — replacement transition test
- `063a9bb0542ff7c7c9b330dbefbae5bedd6b1eba` — final callback rendering

## Batch 24 — Correct standalone demo JVM target mismatch
- Run [46782353147](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46782353147) was the separate `android-debug-apk.yml` workflow on `import/full-p2-2-h`, not the P2.2-H build.
- Job log identifies the actual failure: `compileDebugJavaWithJavac (1.8)` versus `compileDebugKotlin (17)`. This was not a Maven Central 429.
- Added Java source/target compatibility 17 and Kotlin `jvmTarget = "17"` to `android/OPENLINK-Demo/app/build.gradle.kts`.
- Fix commit: `82ddfe6a366633b989f5246759fb1dc86f5ba7b1`.
- Follow-up CI status is not yet exposed by the available commit-status/workflow-run connector calls. No successful follow-up is claimed.

## Source archive / full import
- The ProxySafe ZIP (113 original files; expected SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) was not present in `/mnt/data`.
- A Library search for the archive name/hash returned unrelated documents only. No source ZIP materialization/import was possible this cycle.
- No full import claim. Previous ledger counts remain historical until the exact archive is available and reconciled against a full recursive Git tree.

## Safety and limits
- No network routing, Wi-Fi selection, captive portal, proxy, TLS, operator or radio controls were bypassed.
- No phone, ADB or live-network test is available. No physical acceptance is claimed.
- UIDT Android 14+ is still not implemented in the manifest or service layer; current 25 MiB transfers remain WorkManager-based and should be treated as short/interruption-tolerant only.
- No main, production, release, signing or secret changes.

## Next
1. Verify push-triggered Android CI after commits `063a9bb` and `82ddfe6`; download and checksum a fresh artifact containing the callback fix.
2. Implement UIDT `JobService` for long, explicitly user-initiated transfers with `RUN_USER_INITIATED_JOBS`, `setUserInitiated(true)`, estimated network bytes, ongoing notification, cancellation, retry and stop-reason persistence. Keep WorkManager for short/interrupted transfers.
3. Recover the exact ProxySafe archive and reconcile all 113 paths/hashes.
4. Obtain real Android device validation.
