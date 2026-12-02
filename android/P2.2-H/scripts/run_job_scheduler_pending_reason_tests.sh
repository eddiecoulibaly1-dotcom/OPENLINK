#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/scripts/android-stubs/android/content/Context.kt" \
  "$ROOT/scripts/android-stubs/android/net/ConnectivityManager.kt" \
  "$ROOT/scripts/android-stubs/android/app/job/JobScheduler.kt" \
  "$ROOT/scripts/android-stubs/android/os/Build.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonFormatter.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonReader.kt" \
  "$ROOT/scripts/JobSchedulerPendingReasonTestRunner.kt" \
  -include-runtime -d "$TMP/pending-reasons.jar"
java -jar "$TMP/pending-reasons.jar"
