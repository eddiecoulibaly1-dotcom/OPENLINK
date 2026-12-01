#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt" \
  "$ROOT/scripts/SystemProxyPolicyTestRunner.kt" \
  -include-runtime -d "$TMP/system-proxy-policy.jar"
java -jar "$TMP/system-proxy-policy.jar"
