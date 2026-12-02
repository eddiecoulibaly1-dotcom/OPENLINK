#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/ProcessExitDiagnostics.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadRecoveryAdvisor.kt" \
  "$ROOT/scripts/DownloadRecoveryAdvisorTestRunner.kt" \
  -include-runtime -d "$TMP/recovery.jar"
java -jar "$TMP/recovery.jar"
