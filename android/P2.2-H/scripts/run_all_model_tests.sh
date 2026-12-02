#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
REPO_ROOT="$(cd "$ROOT/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# Early batches were staged at repository-root app/ and scripts/ before the
# isolated android/P2.2-H layout existed. Resolve either location so the
# combined verifier works with this deliberately partial import layout.
resolve_file() {
  local relative="$1"
  if [[ -f "$ROOT/$relative" ]]; then
    printf '%s\n' "$ROOT/$relative"
  elif [[ -f "$REPO_ROOT/$relative" ]]; then
    printf '%s\n' "$REPO_ROOT/$relative"
  else
    echo "Missing required test source in staging or repository-root layout: $relative" >&2
    return 1
  fi
}

sources=(
  "app/src/main/java/com/openlinkrf/mobile/NetworkScore.kt"
  "app/src/main/java/com/openlinkrf/mobile/CallConnectivityAdvisor.kt"
  "app/src/main/java/com/openlinkrf/mobile/NetworkDiagnostic.kt"
  "app/src/main/java/com/openlinkrf/mobile/DataOptimizer.kt"
  "app/src/main/java/com/openlinkrf/mobile/DiagnosticHistoryModel.kt"
  "app/src/main/java/com/openlinkrf/mobile/HotspotCatalog.kt"
  "app/src/main/java/com/openlinkrf/mobile/HotspotValidationStore.kt"
  "app/src/main/java/com/openlinkrf/mobile/LocalContentCache.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/CidrRange.kt"
  "app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt"
  "app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt"
  "app/src/main/java/com/openlinkrf/mobile/DestinationLockRegistry.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt"
  "app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetModel.kt"
  "app/src/main/java/com/openlinkrf/mobile/TransferSchedulerPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtJobStartPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtScheduleConflictPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/WorkStopReasonFormatter.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadedFileManager.kt"
  "app/src/main/java/com/openlinkrf/mobile/ProcessExitDiagnostics.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadRecoveryAdvisor.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatter.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonFormatter.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonReader.kt"
)
runners=(
  "NetworkScoreTestRunner"
  "CallConnectivityAdvisorTestRunner"
  "NetworkDiagnosticTestRunner"
  "DataOptimizerTestRunner"
  "DiagnosticHistoryTestRunner"
  "HotspotCatalogTestRunner"
  "HotspotValidationTestRunner"
  "LocalContentCacheTestRunner"
  "DownloadPolicyTestRunner"
  "DownloadEngineTestRunner"
  "DownloadDestinationLockTestRunner"
  "DownloadDestinationLockGcTestRunner"
  "PublicDnsPolicyTestRunner"
  "SystemProxyPolicyTestRunner"
  "DownloadCacheQuotaTestRunner"
  "DownloadCacheCoordinatorTestRunner"
  "DailyDownloadBudgetTestRunner"
  "DownloadResumeProtocolTestRunner"
  "DownloadResumeStoreTestRunner"
  "TransferSchedulerPolicyTestRunner"
  "UidtJobStartPolicyTestRunner"
  "UidtScheduleConflictPolicyTestRunner"
  "WorkStopReasonFormatterTestRunner"
  "ProcessExitDiagnosticsTestRunner"
  "DownloadRecoveryAdvisorTestRunner"
  "JobSchedulerStopReasonFormatterTestRunner"
  "JobSchedulerPendingReasonTestRunner"
)

resolved_sources=()
for source in "${sources[@]}"; do
  resolved_sources+=("$(resolve_file "$source")")
done
resolved_runners=()
for runner in "${runners[@]}"; do
  resolved_runners+=("$(resolve_file "scripts/$runner.kt")")
done

kotlinc \
  "$ROOT/scripts/android-stubs/android/content/Context.kt" \
  "$ROOT/scripts/android-stubs/android/net/ConnectivityManager.kt" \
  "$ROOT/scripts/android-stubs/android/app/job/JobScheduler.kt" \
  "$ROOT/scripts/android-stubs/android/os/Build.kt" \
  "$ROOT/scripts/android-stubs/androidx/work/WorkInfo.kt" \
  "${resolved_sources[@]}" "${resolved_runners[@]}" \
  -include-runtime -d "$TMP/all-model-tests.jar"
for runner in "${runners[@]}"; do
  java -cp "$TMP/all-model-tests.jar" "com.openlinkrf.mobile.${runner}Kt"
done
