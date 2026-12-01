# GitHub source import — status (2026-12-01, Run 27)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Default branch: `main`; full engine is not present on main.
- Staging branch: `import/full-p2-2-h`, latest verified commit `f4739d2a5aa2064905eb58d7d22ad611dbc90a0a`. The full project directory `android/P2.2-H/` is still incomplete; it does not yet have the root settings/Gradle files.
- Preferred source bundle: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`, 113 regular files, ZIP integrity verified, 432,419 uncompressed bytes, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.
- Run 27 partial batches 01 and 02 committed and read-back/source-hash verified (6 text files total, not the full source): Batch 01 scheduler policy; Batch 02 download/data policy. Batch 02 has 28/28 isolated assertions pass. `TransferSchedulerPolicy.kt`, test runner, and standalone test script. This is only 6 of 113 files; no full import claim.
- Batch 01 policy validates scheduler routing (UIDT eligibility on Android 14+ only when long-running, user-initiated and app visible at schedule; otherwise WorkManager fallback or defer) and respects validated network, metered/Data Saver, roaming and size requirements. It does not schedule or control the network.
- Local Kotlin validation for Batch 01: 12/12 assertions passed.
- Full archive `verify_source.sh` from extracted source passed static checks, model runners, Worker stub compilation and MainActivity parser. Reported model cases total 240 in this cycle. This is local source/model validation, not Android Gradle CI.
- The GitHub connector supports committing UTF-8 text but cannot upload the local ZIP. The container has no outbound GitHub DNS/network for direct push. A complete manual text import of 113 files is not feasible in this execution environment. Import status remains blocked pending a legitimate archive transfer or push-capable workspace.
- APK MVP PR #5 remains draft. v0.3.0 CI run 38 verified; v0.4.0 changes are pending run 47. No physical phone/ADB validation.

## Next
1. Read-back verify Batch 01 files and commit/tree.
2. Continue source batches only when a dependency-coherent subset can be tested.
3. Obtain archive transfer path for full source; then run Android CI (JDK17, SDK35, Gradle8.9, tests, assembleDebug).
4. Continue device testing plan and safe optimization features in PR #5.
