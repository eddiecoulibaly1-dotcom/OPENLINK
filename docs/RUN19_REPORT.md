# OPENLINK RF Mobile — Run 19 report (2026-12-01)

## Repository audit
- Verified default branch `main` and the repository tree; the full Android project is still absent.
- Branch `import/p2-2-h-scheduler-policy` contains only the P2.2-H policy, focused runner and research note—not the full import.
- Draft PR #2 (P2.2-I Network Access Advisor) remains open. Focused CI run `46625284105` is successful; 13 standalone tests are reported. The module is advisory-only and does not auto-connect or switch networks.
- Android CI run `46644262921` after workflow scoping: source-import-check failed because `android/P2.2-H/settings.gradle.kts` is missing; build-debug was skipped. This is the known P0 import blocker, not a build failure in imported app code.

## Local archive verification
- Original ZIP: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip`
- SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`
- 110 files, 424,474 bytes extracted; 139 ZIP entries including directory entries.
- Static source checks passed; `scripts/run_all_model_tests.sh`: **233 focused model checks pass**.
- Worker stub compilation and MainActivity parser gate passed independently with Kotlin 2.0 language mode.
- Two local verifier scripts were updated to Kotlin 2.0 language mode, matching project Kotlin 2.0.21.
- Patched archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_K2_Verifier.zip`, SHA-256 `ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b`. It retains all 110 files and changes only two verification scripts.
- The full combined verifier exceeded the runtime/time budget and is not counted as passing. Standard K1 compilation was also time-limited.
- Runtime has Kotlin 1.9.0 and JDK 21 only. No Gradle, Android SDK, ADB or connected device.
- Direct `curl` to GitHub failed DNS resolution. GitHub connector APIs here cannot upload a local binary ZIP; only text-file/Git-object operations are available.

## CI maintenance
The Android workflow now triggers only for Android source or workflow changes and includes manual `workflow_dispatch`, so documentation-only commits no longer create repeated source-missing failures. The source-import check remains intentionally fail-fast when Android source is missing.

## Technology research
Android official UIDT guidance: https://developer.android.com/develop/background-work/background-tasks/uidt
- UIDT is available from Android 14 (API 34), requires user initiation/visible scheduling and notification, and recommends an estimated payload size.
- Short-duration, interruptible transfers should remain on WorkManager.
- UIDT is a scheduler, not a network source; it cannot create connectivity or override operator/network permissions.

## P0 blocker and next steps
1. Import the complete 110-file source tree into GitHub in a coherent commit; current APIs/runtime cannot transfer the local archive directly.
2. Run Android CI and resolve actual Gradle/build/test errors.
3. Produce a verifiable debug APK only after successful CI.
4. Validate on a real phone using authorized Wi-Fi/mobile networks, captive portal sign-in, metered/Data Saver/roaming restrictions, HTTPS diagnostics and interruption/resume.

No APK, real phone connectivity, free GSM calls, or Internet-from-ambient-radio capability is claimed.
