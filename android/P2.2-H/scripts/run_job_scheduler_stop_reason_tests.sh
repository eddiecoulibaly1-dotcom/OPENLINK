#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatter.kt" \
  "$ROOT/scripts/JobSchedulerStopReasonFormatterTestRunner.kt" \
  -include-runtime -d "$TMP/job-stop-reasons.jar"
java -jar "$TMP/job-stop-reasons.jar"
