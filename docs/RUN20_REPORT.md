# Run 20 — OPENLINK RF Mobile
Date: 2026-12-01

## Repository state verified
- Default branch: `main`, head `adefc28721d1947fd1507507d76ed80b2aa2e870`.
- Main tree still has no `android/P2.2-H/` project root; the Android CI source gate therefore remains correctly blocked.
- `import/p2-2-h-scheduler-policy` exists and contains the isolated P2.2-H scheduler model, its test runner and research note, plus the previously staged P2.2-I files. It is not the full app import.
- Draft PR #2 remains open; its focused CI run `46625284105` completed successfully.
- Android CI run `46644262921` failed at `source-import-check` because `android/P2.2-H/settings.gradle.kts` is absent; `build-debug` was skipped.

## Local source archive and import preparation
- Verified archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_K2_Verifier.zip`.
- SHA-256: `ce01e44ca1dc3cd0ae6d71d17dd86940aa20c1bdcb1e627bbc990268831f951b`.
- 110 regular files; 139 ZIP entries including directories.
- Added `scripts/import-p2-2-h.sh` on branch `import/full-p2-2-h`. It verifies either known archive checksum, requires a clean Git tree, checks required project files and the exact 110-file count, refuses to overwrite an existing target, and stages the project under `android/P2.2-H/`.
- The helper was tested in a disposable local Git repository with a local bare remote: it imported exactly 110 files and created a local commit. The test used `--skip-push`; no GitHub push was claimed.
- Two existing trailing-whitespace lines in the archive are reported but preserved byte-for-byte.

## Tests executed
- `scripts/run_all_model_tests.sh`: 233/233 focused model assertions passed; exit code 0.
- `scripts/verify_source.py`: PASS.
- `scripts/compile_worker_stubs.sh`: PASS with Kotlin language version 2.0 (stubs only, not Android SDK).
- `scripts/check_mainactivity_syntax.sh`: PASS; unresolved Android symbols are expected without SDK.
- The combined `verify_source.sh` orchestration did not complete within the execution limit when reaching the final MainActivity parser step. Do not report it as an aggregate pass; its component checks above passed independently.

## Environment blockers
- `gradle`, `adb`, `ANDROID_HOME` and `ANDROID_SDK_ROOT` are absent.
- DNS resolution for `github.com` fails in the local container, so direct `git push` is unavailable.
- No Android SDK build, APK, live HTTPS transfer or physical-device test was performed.

## Fresh platform review
Official Android guidance confirms:
- UIDT is available from Android 14 / API 34 for long transfers explicitly initiated by the user; schedule while the app is visible (or a documented exemption applies), provide a notification, and provide/update estimated network bytes.
- WorkManager remains the recommended path for short-duration interruptible transfers.
- Android 16 applies job runtime quotas in additional cases, including jobs started while the app is visible and jobs running concurrently with a foreground service; UIDT is the recommended path for eligible user-requested transfers.

References:
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running
- https://developer.android.com/about/versions/16/behavior-changes-all

## Next actions
1. Use the committed helper with the verified archive to import the complete 110-file source on `import/full-p2-2-h`.
2. Push that branch and open a draft PR to `main`.
3. Let Android CI run against the imported project; fix Gradle, SDK, dependency and unit-test failures.
4. Generate a debug APK only after CI passes, then test on a real Android phone and authorized networks.
