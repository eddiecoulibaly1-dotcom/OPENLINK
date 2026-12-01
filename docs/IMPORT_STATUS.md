# GitHub source import — status (2026-12-01)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Default branch: `main`
- Verified local archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy.zip`
- Original archive SHA-256: `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`
- Archive contains 110 files (139 ZIP entries including directories); extracted size 424,474 bytes.
- A patched archive with Kotlin 2.0 verifier flags is available locally: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_K2_Verifier.zip`, SHA-256 `ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b`. It retains 110 files and changes only two verification scripts.
- The repository currently has partial standalone policy modules only. The P2.2-H scheduler-policy slice exists on branch `import/p2-2-h-scheduler-policy`; P2.2-I network-access advisor remains a draft PR #2.
- The local archive is present in this runtime, but GitHub connector APIs available here accept UTF-8 text files/Git objects and do not offer local binary ZIP upload. Container network DNS cannot resolve `github.com`, so direct git push is also unavailable.
- **Full source import is still blocked.** CI `source-import-check` fails because `android/P2.2-H/settings.gradle.kts` is absent; the Android build job is skipped.
- This run verified 233 focused model tests. Worker stub compilation and MainActivity parser gate passed independently with Kotlin 2.0 language mode. The full combined verifier exceeded runtime limits; Android SDK/Gradle/device validation remains unavailable.

## Next steps
1. Import the full source tree preserving project structure under `android/P2.2-H/`.
2. Run CI with JDK 17, Android SDK platform 35/build tools 35.0.0, Gradle 8.9; fix failures.
3. Publish the debug APK only after successful CI build, then install on a real Android phone and test authorized connectivity.

See `docs/RUN19_REPORT.md` for the cycle evidence.