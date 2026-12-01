#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/src/main/kotlin/com/openlinkrf/mobile/NetworkAccessAdvisor.kt" "$ROOT/scripts/NetworkAccessAdvisorTestRunner.kt" -include-runtime -d "$TMP/advisor-tests.jar"
java -jar "$TMP/advisor-tests.jar"
