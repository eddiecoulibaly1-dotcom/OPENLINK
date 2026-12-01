# GitHub source import — status (2026-12-01)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Default branch: `main`
- Verified local archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip`
- Original SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`
- Archive contains 110 files (139 ZIP entries including directories); extracted size 424,474 bytes.
- Patched archive with Kotlin 2.0 verifier flags: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_K2_Verifier.zip`, SHA-256 `ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b`. It retains 110 files and changes only two verification scripts.
- Repository contains only partial standalone policy modules. P2.2-H scheduler policy is on branch `import/p2-2-h-scheduler-policy`; P2.2-I network-access advisor remains draft PR #2.
- Local archive is accessible in this runtime, but GitHub connector APIs cannot upload a local binary ZIP. Container DNS cannot resolve `github.com`, so direct git push is unavailable.
- **Full source import remains blocked.** CI run `46644262921` failed source-import-check because `android/P2.2-H/settings.gradle.kts` is absent; build-debug was skipped.
- This run verified 233 focused model tests. Worker stub compile and MainActivity parser gate passed independently with Kotlin 2.0 mode. The full combined verifier timed out; Android SDK/Gradle/device validation is not available.

## CI
Android CI is now scoped to Android source/workflow changes and has a manual trigger; docs-only pushes no longer run the known source-missing check.

## Next steps
1. Import the full source under `android/P2.2-H/` preserving the project tree.
2. Run CI with JDK 17, Android SDK platform 35/build tools 35.0.0, Gradle 8.9; fix failures.
3. Publish the debug APK only after successful CI; install on a real phone and test authorized connectivity.

See `docs/RUN19_REPORT.md`.