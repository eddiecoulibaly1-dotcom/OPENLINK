# P2.2-H source import — Batch 12 (daily budget and downloaded-file index)

Date: 2026-12-01 UTC

## Files imported

Exact archive files (4):
- `app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetModel.kt`
- `app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetStore.kt`
- `scripts/DailyDownloadBudgetTestRunner.kt`
- `app/src/main/java/com/openlinkrf/mobile/DownloadedFileManager.kt`

Additional test helpers outside archive (4):
- `scripts/DailyDownloadBudgetStoreTestRunner.kt`
- `scripts/test-stubs/android/content/Context.kt`
- `scripts/run_daily_download_budget_tests.sh`
- `scripts/run_daily_budget_store_tests.sh`

## Exact-source verification

Original archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

All four archive files were read back from GitHub and matched exact blob SHA values:

| File | Git blob SHA |
|---|---|
| DailyDownloadBudgetModel.kt | `16496aab2065b75dde360b4885889070d2fe1c59` |
| DailyDownloadBudgetStore.kt (archive original before Batch13 patch) | `52a225e8dff14e0eb1076124a716bc6bc4f8406d` |
| DailyDownloadBudgetTestRunner.kt | `f259ff610dc33ecbe550a11074b32ed70237e1be` |
| DownloadedFileManager.kt | `052c71ae2486306a8b5a78746edb86066432f477` |

All additional test helper files also matched local Git blob hashes after one shell-helper output-path mismatch was corrected and read-back verified.

## Validation

- Model + downloaded-file manager runner: **30/30 PASS**.
- SharedPreferences store harness using a deterministic fake Context/Preferences implementation: **15/15 PASS before Batch13**, **16/16 PASS after the regression fix**.
- Not Android Gradle/JUnit, not real SharedPreferences/device storage.

## Behavior

- Daily payload-byte limit with reservation/charge/release to prevent concurrent overspend.
- Default 50 MiB, hard max 1 GiB configured budget, individual reservation capped at 25 MiB.
- Local file manager lists only SHA-256-named `.bin` files and removes resume sidecars when deleting a file.
- Budget measures OPENLINK file-body bytes only; it is not carrier data accounting.

## Review follow-up

Batch13 fixes a bug where zero-byte `charge(id, 0)` returned true before validating the reservation ID. The patched store now goes through the reservation policy and is covered by a regression test. Commit/read-back hash details are recorded in Batch13.

## Import count

Batch12 adds **4/113 archive files**, advancing the archive ledger from 38 to **42/113 (37.2%)**, 71 remaining. The four test helpers are outside the archive count. Full Gradle project remains incomplete.
