#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/android/P2.2-H/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt"
TEST="$ROOT/scripts/DownloadPolicyTestRunner.kt"
command -v kotlinc >/dev/null || { echo "kotlinc required"; exit 2; }
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$SRC" "$TEST" -include-runtime -d "$TMP/policy-tests.jar"
java -jar "$TMP/policy-tests.jar"
