# P2.2-H budget-store fix — Batch 13

Date: 2026-12-01 UTC

## Defect reproduced and fixed

The original `DailyDownloadBudgetStore.charge(id, deltaBytes)` returned true for `deltaBytes == 0` before checking whether the reservation existed. This disagreed with the pure model and allowed a meaningless success for an unknown reservation.

The early return was removed. Zero-byte charges now still pass through the reservation lookup and policy validation; a valid reservation can be charged zero, while a missing ID is rejected.

## Files patched

- `app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetStore.kt`
- `scripts/DailyDownloadBudgetStoreTestRunner.kt`

Patched read-back Git blob SHA values match the local patched files:
| File | Patched Git blob SHA |
|---|---|
| DailyDownloadBudgetStore.kt | `4881e8ef1fd99d81e16ccc2cf1ede5286c34dc99` |
| DailyDownloadBudgetStoreTestRunner.kt | `43d7d0b44a59f69152a5bad229aa429dc7e7246a` |

## Regression tests

New test confirms `charge("missing", 0)` fails and `charge("a", 0)` succeeds only while reservation `a` exists.

- Budget-store fake-Preferences harness: **16/16 PASS**.
- No archive file-count increase; this patch modifies two files already counted in Batch12.

## Limits

The test harness uses a local fake SharedPreferences implementation, so it does not prove real Android persistence, crash consistency or process concurrency. The full Android Gradle project is still incomplete.
