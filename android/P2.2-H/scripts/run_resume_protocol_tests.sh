#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" "$ROOT/scripts/DownloadResumeProtocolTestRunner.kt" -include-runtime -d "$TMP/resume.jar"
java -jar "$TMP/resume.jar"
