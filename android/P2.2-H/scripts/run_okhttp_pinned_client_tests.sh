#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/scripts/android-stubs/android/net/ConnectivityManager.kt" \
  "$ROOT/scripts/test-stubs/okhttp3/Http.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/CidrRange.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DestinationLockRegistry.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/OkHttpPinnedDownloadHttpClient.kt" \
  "$ROOT/scripts/OkHttpPinnedClientTestRunner.kt" -include-runtime -d "$TMP/okhttp-test.jar"
java -jar "$TMP/okhttp-test.jar"
