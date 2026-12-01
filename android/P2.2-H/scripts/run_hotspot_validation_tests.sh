#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/HotspotValidationStore.kt" "$ROOT/scripts/HotspotValidationTestRunner.kt" -include-runtime -d "$TMP/hotspot-validation.jar"
java -jar "$TMP/hotspot-validation.jar"
