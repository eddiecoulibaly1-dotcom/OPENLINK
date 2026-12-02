# OPENLINK RF Mobile — Batch 47: validation alpha.22

Date: 2026-12-02 UTC  
Branch: `import/full-p2-2-h`  
Validated application commit: `74d94920928a21f9ad41494d0b00279430fa0644`

## Android CI

- Run [46940603365](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46940603365): **SUCCESS**.
- Job `android-debug` completed successfully.
- JDK 17, Android SDK 35 / Build Tools 35.0.0, Gradle 8.9.
- Source safety verifier: PASS.
- `testDebugUnitTest`: PASS.
- `assembleDebug`: PASS.
- APK checksum and artifact upload: PASS.
- Build output: `BUILD SUCCESSFUL in 2m 4s`.
- Non-blocking warnings: deprecated `sdkmanager` CLI and deprecated three-argument `Notification.Builder.addAction`.

## Model / adapter CI

- Run [46940603500](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46940603500): **SUCCESS**.
- Job `models-and-adapters` completed successfully.
- 358 log lines containing `PASS`; zero `FAIL` lines.
- Key suites: JobScheduler pending reason 35/35; JobScheduler stop reason 22/22; WorkManager stop reason 19/19; process-exit diagnostics 19/19; download recovery advisor 18/18; destination-lock GC 6/6; cache coordinator 24/24; resume store 12/12; daily budget store 22/22; pinned HTTP adapter 8/8; local cache 20/20.
- WorkManager and pinned transport compile against API stubs; this is a compile gate, not a physical Android runtime test.

## APK artifact

- Artifact ID: `15638578183`, name `OPENLINK-P2.2-H-debug-apk`.
- ZIP size: 3,327,062 bytes.
- ZIP SHA-256: `dd91e18f96f24ac94a3fa7c2b7dd5be0427332e5db243bc794dde54bbc83623f`.
- Extracted APK size: 9,390,780 bytes.
- APK SHA-256: `844750d5a79479cacaa6602d9f4da77eb545e7119bd4a1cc7595293193226883`.
- Embedded checksum equals independently calculated checksum.
- ZIP integrity checks pass for both artifact and APK.
- Artifact expires 2026-12-16 18:31:19 UTC.

## Repository state and limitations

- Default branch `main` remains `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`; no changes or merges to main.
- At validation time, `import/full-p2-2-h` compared with main as 352 commits ahead / 2 behind.
- PR #2, #4 and #5 remain open, draft and unmerged; PR #6 is closed without merge. Issue #3 remains open.
- The exact 113-file ProxySafe archive is still not available for import. Required SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. The 110-file candidate with `Proxy.NO_PROXY` remains excluded.
- No ADB executable or physical Android device is available; no installation or on-device Android 14/16 acceptance is claimed.
- No production, signing, release or secret configuration was changed.

## Next

1. Continue exact ProxySafe archive recovery and verify all 113 files before claiming full import.
2. Validate runtime behavior on physical Android 14 and 16, especially UIDT Task Manager Stop, WorkManager constraints, Data Saver, roaming, proxy and captive portal.
3. Address non-blocking notification API deprecation without changing notification semantics.
4. Keep all product work isolated from `main`.

Official references:
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/about/versions/16/behavior-changes-all
- https://developer.android.com/develop/connectivity/network-ops/reading-network-state
