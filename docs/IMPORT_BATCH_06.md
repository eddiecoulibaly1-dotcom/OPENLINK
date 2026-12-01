# P2.2-H source import — Batch 06

Date: 2026-12-01 UTC

## Files imported

- `app/src/main/java/com/openlinkrf/mobile/DataOptimizer.kt`
- `app/src/test/java/com/openlinkrf/mobile/DataOptimizerTest.kt`
- `scripts/DataOptimizerTestRunner.kt`
- `scripts/run_data_optimizer_tests.sh`

All four paths were confirmed absent before the batch. They were created sequentially on `import/full-p2-2-h`; the source and runner are copied from the verified ProxySafe ZIP without changing their contents.

## Source verification

Original ZIP SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

Read-back Git blob SHAs were checked against the archive's exact Git blob calculations:

| File | Git blob SHA |
|---|---|
| DataOptimizer.kt | `0006f05e722f10f8c7ee4a613a13e8170167cfe6` |
| DataOptimizerTest.kt | `399822638623ddb1821653eaf1b0ce6a67ad19b9` |
| DataOptimizerTestRunner.kt | `2d666de7cb13bbfd404e38c469b173cc5558ee56` |
| run_data_optimizer_tests.sh | `5cea6e23eb9a2946d044281bdda79d5ddf890b45` |

## Validation

- Standalone Kotlin runner: **7/7 PASS**, compiled and executed locally against the exact archive source.
- JUnit source: six test methods copied and verified, but not run by Gradle in the partial-import branch.
- Full Android Gradle project remains incomplete; this batch does not claim an APK or device test.

## Model behavior

The pure recommendation model classifies:
- unvalidated/no Internet;
- metered network with Data Saver enabled;
- metered network (including app whitelisted for background usage);
- low first-hop bandwidth estimate;
- Android-reported unmetered network.

It provides conservative advice only. It does not change settings, override Data Saver, start transfers, switch networks, or treat first-hop estimates as end-to-end speed.

## Official technical references checked this cycle

- Android Data Saver guidance: https://developer.android.com/develop/connectivity/network-ops/data-saver
- Reading network state/capabilities: https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- ConnectivityManager reference: https://developer.android.com/reference/android/net/ConnectivityManager

Android recommends limiting use on metered connections and checking background restriction status. OPENLINK should preserve user choice and never assume a whitelisted app should consume unlimited data.

## Import total after Batch 06

**23/113 files** (20.4%). The remaining 90 archive files are not yet in the GitHub branch. This is still a partial import, not a complete project.

Next: continue small source/test batches, then integrate compatible policy modules into the Android app only after review and full project assembly.
