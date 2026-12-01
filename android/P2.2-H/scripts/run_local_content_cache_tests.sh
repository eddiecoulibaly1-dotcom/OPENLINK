#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SOURCE_FILE="$SCRIPT_DIR/../app/src/main/java/com/openlinkrf/mobile/LocalContentCache.kt"
RUNNER_FILE="$SCRIPT_DIR/LocalContentCacheTestRunner.kt"
if ! command -v kotlinc >/dev/null 2>&1; then
  echo "ERROR: kotlinc is required" >&2
  exit 2
fi
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT
kotlinc "$SOURCE_FILE" "$RUNNER_FILE" -include-runtime -d "$TMP_DIR/cache-tests.jar"
java -jar "$TMP_DIR/cache-tests.jar"
