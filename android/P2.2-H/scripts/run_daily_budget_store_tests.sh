#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/scripts/test-stubs/android/content/Context.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetModel.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetLedger.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetStore.kt" \
  "$ROOT/scripts/DailyDownloadBudgetStoreTestRunner.kt" \
  -include-runtime -d "$TMP/budget-store.jar"
java -jar "$TMP/budget-store.jar"
