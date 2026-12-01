#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/DataOptimizer.kt" "$ROOT/scripts/DataOptimizerTestRunner.kt" -include-runtime -d "$TMP/data-optimizer.jar"
java -jar "$TMP/data-optimizer.jar"
