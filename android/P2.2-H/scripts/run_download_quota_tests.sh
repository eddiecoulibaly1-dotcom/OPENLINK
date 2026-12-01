#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt" "$ROOT/scripts/DownloadCacheQuotaTestRunner.kt" -include-runtime -d "$TMP/quota.jar"
java -jar "$TMP/quota.jar"
