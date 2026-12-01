# GitHub source import — status (2026-12-01, Run 22)

- Repository: https://github.com/eddiecoulibaly1-dotcom/OPENLINK
- Default branch: `main`; latest verified head: `adefc28721d1947fd1507507d76ed80b2aa2e870`.
- The main tree still does not contain `android/P2.2-H/`; the complete app is not yet imported.
- Preferred source bundle: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`, 113 regular files, ZIP integrity verified, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.
- Earlier 110-file original/K2 archives are superseded. The import helper deliberately rejects them because they contain the previous explicit `.proxy(Proxy.NO_PROXY)` transport that could bypass a system proxy.
- Run 21 adds `SystemProxyPolicy.kt`: direct DNS-pinned transport is allowed only when Android's default `ProxySelector` explicitly returns DIRECT. HTTP/SOCKS proxy routes, mixed routes, empty routes, missing selector and selector errors fail closed. Seven regression tests cover this policy.
- Run 21 historical result: 240 model assertions passed (233 existing + 7 proxy-policy assertions). In Run 22, the full model runner was retried under Kotlin language version 2.0 but exceeded 240 seconds; no new aggregate pass is claimed. The isolated P2.2-J suite passed 8/8 in local execution and GitHub Actions.
- `verify_source.py`, WorkManager/OkHttp stub compilation and MainActivity parser each passed independently. The combined `verify_source.sh` orchestration did not complete within the execution limit; no aggregate pass is claimed.
- New staging branch: `import/full-p2-2-h`. It contains `scripts/import-p2-2-h.sh`, Run 20/21 reports and this import status. It does not yet contain the full `android/P2.2-H/` source directory.
- The helper was re-tested in Run 22 against the exact ProxySafe archive in a disposable local Git repository: 113 files imported and local commit `a338985e65f42740341a0468b1e29c8a96a3cfb5` created; the superseded K2 archive was rejected with exit code 3. Tests used `--skip-push`; no GitHub push was claimed.
- The helper requires a clean working tree, validates the exact final Run 21 archive checksum and 113-file count, checks key project files, refuses overwrite, and imports under `android/P2.2-H/`.
- Run 22 independently revalidated the 113-file ZIP in the active runtime. The local GitHub connector can write text files/Git objects but cannot transfer the local binary ZIP; local container DNS cannot resolve `github.com`, so direct Git push is unavailable.
- Separate P2.2-J review branch `feature/p2-2-j-system-proxy-policy` contains a standalone fail-closed proxy policy module and 8 regression assertions. Draft PR #4 is open; its JDK 17 / Gradle 8.9 GitHub Actions run `46671806715` succeeded. This does not replace or import the full Android app.

## CI and PR state
- Android CI run `46644262921`: failed at `source-import-check` because `android/P2.2-H/settings.gradle.kts` is absent; `build-debug` was skipped.
- Draft PR #2 remains open; focused P2.2-I CI run `46625284105` succeeded.
- Android CI is scoped to Android source/workflow changes and supports manual dispatch.

## Environment / release gate
- `gradle`, `adb`, `ANDROID_HOME` and `ANDROID_SDK_ROOT` are absent.
- No Android Gradle build, APK, live HTTPS transfer or physical-device test has been performed.
- Actual system ProxySelector behavior across Android API 29–36, OEMs, PAC/VPN and managed profiles remains to be tested on-device.

## Next steps
1. From a clean OPENLINK clone, run `scripts/import-p2-2-h.sh /path/to/OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`.
2. Push `import/full-p2-2-h` and open/update a draft PR to `main`.
3. Run Android CI with JDK 17, SDK platform 35/build tools 35.0.0 and Gradle 8.9; fix actual build/test failures.
4. Generate a debug APK only after CI passes; validate it on a real phone and authorized networks, including configured-proxy cases.

See `docs/RUN21_REPORT.md` and `docs/RUN22_REPORT.md`.
