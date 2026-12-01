#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/HotspotCatalog.kt" "$ROOT/scripts/HotspotCatalogTestRunner.kt" -include-runtime -d "$TMP/hotspot-catalog.jar"
java -jar "$TMP/hotspot-catalog.jar"
