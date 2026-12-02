# UIDT Batch 31 — standalone compile harness dependency closure

Date: 2026-12-02 UTC  
Parent: \`24739aee9b5907193a15ef668f6f1a47ed9565ef\`

## CI finding

Batch30 correctly added \`DownloadDestinationLock.kt\` to the combined model suite, which passed in model Run \`46814187820\`. The separate \`run_okhttp_pinned_client_tests.sh\` still compiled \`DownloadEngine.kt\` without the new dependency. Its Kotlin compile therefore failed with unresolved \`DownloadDestinationLock\` symbols. The same omission existed in the standalone engine and Worker stub compile scripts.

## Fix

- Added \`DownloadDestinationLock.kt\` to:
  - \`run_okhttp_pinned_client_tests.sh\`
  - \`run_download_engine_tests.sh\`
  - \`compile_worker_stubs.sh\`
- Extended \`verify_source.sh\` to require all three scripts and check that each compiles the shared lock with \`DownloadEngine.kt\`.
- No application logic changed in this follow-up; Batch30's lock and WorkManager APPEND_OR_REPLACE behavior remain unchanged.

## Validation

- Batch30 combined model/policy suite passed before the standalone adapter step failed.
- Batch30 standalone lock runner: 7/7 PASS locally with Kotlin/JVM 1.9.0.
- Re-run of model/adapters and Android Gradle CI is pending the new commit.
