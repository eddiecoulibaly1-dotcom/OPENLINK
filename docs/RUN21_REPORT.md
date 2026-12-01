# Run 21 — system proxy compliance and source import hardening
Date: 2026-12-01

## Security finding and correction
A review of the P2.2-D HTTP adapter found that explicitly setting `Proxy.NO_PROXY` could bypass an Android/system proxy configured by the user, employer, school or network administrator. That is inconsistent with OPENLINK's no-bypass guardrail.

Correction:
- Added pure Kotlin `SystemProxyPolicy`.
- The adapter consults Android's default `ProxySelector` for each URL.
- Direct DNS-pinned transport is allowed only when the selector explicitly returns `Proxy.NO_PROXY`; if no selector is available, OPENLINK now also fails closed rather than assuming a direct route.
- HTTP/SOCKS proxy routes, mixed direct/proxy routes, empty route lists and selector errors fail closed. OPENLINK does not silently route around the configured proxy and does not weaken DNS pinning by delegating resolution to an untrusted proxy.
- Removed the explicit `.proxy(Proxy.NO_PROXY)` override.
- The adapter forwards `connectFailed` notifications to the platform selector.

The Android API reference defines `ProxySelector.getDefault()` as the system-wide selector and `select(URI)` as the per-destination route decision. Device testing is still required to confirm OEM/PAC/managed-profile behavior.

## Tests
- Added `SystemProxyPolicyTestRunner.kt` and `run_system_proxy_policy_tests.sh`.
- 7 new deterministic cases: missing selector, explicit DIRECT, HTTP proxy, SOCKS proxy, mixed route list, empty route list and selector exception.
- Combined model suite: 240 assertions passed (233 existing + 7 proxy-policy assertions), exit code 0.
- `verify_source.py`: PASS.
- `compile_worker_stubs.sh`: PASS with Kotlin 2.0 mode, including the proxy guard and OkHttp adapter against minimal stubs.
- `check_mainactivity_syntax.sh`: PASS independently.
- The full `verify_source.sh` orchestration did not finish within the combined execution limit; individual component results above are the evidence. No aggregate script pass is claimed.

## Proxy-safe source archive
- File: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`
- 113 regular files; ZIP integrity check passed. The missing-selector case is included in the 7 fail-closed regression tests.
- SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.
- The source import helper now accepts only this Run 21 archive and requires 113 files plus the proxy policy and tests. Older 110-file archives are deliberately rejected because they contain the previous explicit NO_PROXY transport.
- Helper test in a disposable local Git repository: exactly 113 files imported and committed locally. The helper also correctly rejected the old K2 archive with exit code 3. Both tests used local-only repositories and `--skip-push`; no GitHub push is claimed.

## GitHub state
- Main head remains `adefc28721d1947fd1507507d76ed80b2aa2e870`; the full Android project is still absent from main.
- Staging branch `import/full-p2-2-h` now contains the updated import helper and Run 20/21 documentation. It does not yet contain `android/P2.2-H/`.
- Issue #3 remains open.
- Draft PR #2 remains open; its focused P2.2-I CI run `46625284105` succeeded.
- Android CI run `46644262921` still fails at the missing `android/P2.2-H/settings.gradle.kts` source gate; build job is skipped.

## Environment / release blockers
- No `gradle`, `adb`, `ANDROID_HOME` or `ANDROID_SDK_ROOT` in this container.
- Local DNS cannot resolve `github.com`, so a direct Git push cannot be performed here.
- No Android Gradle build, APK, live HTTPS transfer or physical-device test has been performed.
- Actual Android ProxySelector behavior on API 29–36, PAC scripts, VPNs and enterprise-managed networks must be verified on devices before treating the guard as production-complete.

## Current platform research
- Android UIDT: API 34+, user-initiated long transfer, scheduled while app is visible (or a documented exemption applies), notification required and payload estimate recommended/updated.
- Android 16: ordinary/expedited job quotas are adjusted; jobs started in top state and jobs concurrent with a foreground service can be quota-limited. UIDT is the recommended route for eligible user-requested long transfers; WorkManager remains appropriate for short interruptible work.
- Android `ProxySelector`: system-wide selector can be read with `getDefault()`; `select(URI)` returns the applicable route(s), including DIRECT when no proxy is used.

Official references:
- https://developer.android.com/reference/java/net/ProxySelector
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/about/versions/16/behavior-changes-all

## Next
1. Use the proxy-safe archive and updated helper from a clean OPENLINK clone to import 113 files into `android/P2.2-H/` on `import/full-p2-2-h`.
2. Push the staging branch; open/update a draft PR to `main`.
3. Run JDK 17 / SDK 35 / Gradle 8.9 Android CI and fix real build/test failures.
4. Generate a debug APK only after CI passes; test on API 29–36 devices, with/without system proxy, and on authorized Wi-Fi/cellular networks.
