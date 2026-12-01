#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/android/P2.2-H/app/src/main/java/com/openlinkrf/mobile/NetworkDiagnostic.kt" \
  "$ROOT/scripts/NetworkDiagnosticTestRunner.kt" \
  -include-runtime -d "$TMP/network-diagnostic-tests.jar"
java -jar "$TMP/network-diagnostic-tests.jar"
