# Run 22 — isolated proxy-policy CI and import-state revalidation

Date: 2026-12-01

## Repository audit

- Verified default branch: main.
- Verified main HEAD: `adefc28721d1947fd1507507d76ed80b2aa2e870`.
- Verified main recursive tree: 15 entries; no `android/P2.2-H/` directory and no full app source.
- Verified staging branch `import/full-p2-2-h` HEAD: `80b65cdfb8932be38e90c543e77e3731a4eb0ae7`; recursive tree has 20 entries. It contains import documentation/helper only, not the 113-file Android project.
- Verified source archive in the active runtime: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`, 113 regular files, 142 ZIP entries, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

## P2.2-J — isolated system proxy policy

Created branch `feature/p2-2-j-system-proxy-policy` and added:
- standalone Kotlin/JVM module using Kotlin 2.0.21;
- fail-closed `SystemProxyPolicy`;
- regression runner with 8 assertions, including exact request-URI forwarding;
- JDK 17 / Gradle 8.9 verification task;
- dedicated GitHub Actions workflow.

Opened draft PR #4:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/pull/4

GitHub Actions run 1 succeeded:
https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46671806715

All steps succeeded: checkout, Java 17, Gradle 8.9 and `verifyProxyPolicy`.

## Local validation

- P2.2-J standalone runner: 8/8 assertions passed with the installed Kotlin compiler.
- `scripts/verify_source.py`: PASS.
- `scripts/compile_worker_stubs.sh`: PASS (minimal Android/WorkManager/OkHttp stubs; not an Android SDK build).
- `scripts/check_mainactivity_syntax.sh`: PASS (Android symbols remain unresolved by design without SDK).
- Full `run_all_model_tests.sh` was attempted again after switching the local invocation to Kotlin language version 2.0, but exceeded the 240-second execution limit. No aggregate test pass is claimed for this run. Run 21's separately recorded 240/240 result remains historical evidence, not a new Run 22 result.
- `gradle`, Android SDK and ADB are not installed in the local container.

## Import helper re-test in this run

- Ran the exact helper logic against the exact verified 113-file ProxySafe archive in a disposable local Git repository.
- Result: 113 files imported under `android/P2.2-H/`; a local commit was created at `a338985e65f42740341a0468b1e29c8a96a3cfb5`.
- Re-ran the helper with the superseded 110-file K2 archive; it rejected the archive with the expected exit code 3.
- Both tests were local-only (`--skip-push`). This validates archive/hash/count/required-file/overwrite gates, but it is not a commit in the real GitHub repository and does not clear the DNS/binary-transfer blocker.

## Android platform findings

Fresh Android Developers guidance confirms:
- default network may change during the app lifetime; OPENLINK must react to callbacks and not assume Wi-Fi is unmetered;
- check `NET_CAPABILITY_NOT_METERED` rather than infer meteredness from Wi-Fi transport;
- keep WorkManager for short, interruptible transfers;
- Android 16 can impose job quotas on long-running WorkManager work that uses foreground services; eligible user-initiated long transfers should use UIDT where applicable.

Official references:
- https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running

## Import and CI blockers

- Android CI run 14 still fails at the explicit source-import gate because `android/P2.2-H/settings.gradle.kts` is absent; the Android build job is skipped.
- The local runtime cannot resolve `github.com` (DNS failure), so direct Git push is unavailable.
- The GitHub connector can create/update text files and Git objects but cannot transfer the local binary ZIP directly.
- The import helper remains prepared on `import/full-p2-2-h`; it validates the exact 113-file archive checksum, refuses overwrite, and was previously tested in a disposable local Git repository with `--skip-push`. It has not imported the source into the real GitHub repository.

## Next actions

1. Transfer the verified 113-file ZIP into a clean repository clone and run the existing import helper on `import/full-p2-2-h`.
2. Push the staging branch and run Android CI with JDK 17, Android SDK platform 35/build tools 35.0.0 and Gradle 8.9.
3. Fix actual Android compile/test failures before producing an APK.
4. Validate on a real Android device across authorized Wi-Fi/mobile networks, captive portals, metered/Data Saver/roaming and proxy-configured environments.
