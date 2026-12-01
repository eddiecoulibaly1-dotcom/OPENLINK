# OPENLINK RF Mobile — Run 19 report (2026-12-01)

## Repository audit
- Verified default branch `main` at commit `c747fa6057514e5dacba807f4b971e5f9c5af6b0`.
- Repository tree still does not contain the full Android project. Only standalone policy/documentation slices are committed.
- Branch `import/p2-2-h-scheduler-policy` contains the P2.2-H policy, its focused runner and research note; this is not a full import.
- Draft PR #2 (P2.2-I Network Access Advisor) remains open. Its focused CI run `46625284105` is successful; 13 standalone tests are reported. The module is advisory-only and does not auto-connect or switch networks.
- Main Android CI run `46638685554`: source-import-check failed because `android/P2.2-H/settings.gradle.kts` is missing; build-debug was skipped.

## Local archive verification
- ZIP: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip`
- SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`
- 110 files, 424,474 bytes extracted; ZIP lists 139 entries including directory entries.
- `scripts/verify_source.sh`: initial static source checks passed.
- `scripts/run_all_model_tests.sh`: **233 focused model checks pass**.
- Kotlin 2.0/K2-mode worker stub compilation: pass.
- Standalone MainActivity compilation cannot resolve Android framework symbols without Android SDK; no syntax diagnostics were emitted in the K2 parser pass, but it is not a full Android compile.
- Standard Kotlin 1.9 stub compilation and the full combined verifier exceeded the runtime/time budget; the full verifier is not counted as passing.
- Two local verifier scripts were patched to use Kotlin 2.0 language mode, matching the project's Kotlin 2.0.21 Gradle plugin. Both focused checks then passed independently: worker stub compile and MainActivity parser gate.
- Patched archive created locally: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_K2_Verifier.zip`, SHA-256 `ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b`. It preserves all 110 source files; only two verification scripts are updated.
- Runtime has Kotlin compiler 1.9.0 and JDK 21 only. No Gradle, Android SDK, ADB or connected device.
- Direct `curl` to GitHub failed DNS resolution. Available GitHub connector file APIs accept text but cannot upload the local ZIP as a binary archive.

## Technology research
Android official UIDT guidance: https://developer.android.com/develop/background-work/background-tasks/uidt
- UIDT is available from Android 14 (API 34), requires user initiation/visible scheduling and notification, and recommends an estimated payload size.
- Short-duration, interruptible transfers should remain on WorkManager.
- UIDT is a scheduling mechanism, not a new network source. It cannot create connectivity or override operator/network permissions.

## P0 blocker and next steps
1. Import the entire 110-file source tree to GitHub in a coherent commit; current APIs/runtime cannot transfer the local archive directly.
2. Re-run Android CI and resolve actual Gradle/build/test failures.
3. Produce a verifiable debug APK only after CI succeeds.
4. Validate on a real phone using authorized Wi-Fi/mobile networks, captive portal sign-in, metered/Data Saver/roaming restrictions, HTTPS diagnostics and transfer interruption/resume.

No APK, real phone connectivity, free GSM calls, or Internet-from-ambient-radio capability is claimed.
