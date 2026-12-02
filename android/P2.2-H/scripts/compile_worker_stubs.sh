#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc -language-version 2.0 \
  "$ROOT/scripts/android-stubs/android/content/Context.kt" \
  "$ROOT/scripts/android-stubs/android/app/job/JobScheduler.kt" \
  "$ROOT/scripts/android-stubs/android/os/Build.kt" \
  "$ROOT/scripts/android-stubs/android/net/ConnectivityManager.kt" \
  "$ROOT/scripts/android-stubs/android/os/Android.kt" \
  "$ROOT/scripts/android-stubs/androidx/work/Work.kt" \
  "$ROOT/scripts/android-stubs/androidx/work/WorkInfo.kt" \
  "$ROOT/scripts/okhttp-stubs/okhttp3/Http.kt" \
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
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetModel.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetLedger.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetStore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/WorkStopReasonFormatter.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonFormatter.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonReader.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt" \
  -nowarn -d "$TMP/worker-stub-compile.jar"
echo "PASS: WorkManager worker and pinned OkHttp adapter compile against minimal API stubs (not an Android SDK build)"
