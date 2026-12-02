#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/CidrRange.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt" "$ROOT/scripts/DownloadEngineTestRunner.kt" -include-runtime -d "$TMP/download-engine.jar"
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt" "$ROOT/scripts/DownloadEngineTestRunner.kt" -include-runtime -d "$TMP/download-engine.jar"
java -jar "$TMP/download-engine.jar"
