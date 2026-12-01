#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/CidrRange.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt" "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt" "$ROOT/scripts/PublicDnsPolicyTestRunner.kt" -include-runtime -d "$TMP/public-dns.jar"
java -jar "$TMP/public-dns.jar"
