#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
kotlinc \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/NetworkScore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/CallConnectivityAdvisor.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/NetworkDiagnostic.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DataOptimizer.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DiagnosticHistoryModel.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/HotspotCatalog.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/HotspotValidationStore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/LocalContentCache.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/CidrRange.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadResumeProtocol.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetModel.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/TransferSchedulerPolicy.kt" \
  "$ROOT/app/src/main/java/com/openlinkrf/mobile/DownloadedFileManager.kt" \
  "$ROOT/scripts/NetworkScoreTestRunner.kt" \
  "$ROOT/scripts/CallConnectivityAdvisorTestRunner.kt" \
  "$ROOT/scripts/NetworkDiagnosticTestRunner.kt" \
  "$ROOT/scripts/DataOptimizerTestRunner.kt" \
  "$ROOT/scripts/DiagnosticHistoryTestRunner.kt" \
  "$ROOT/scripts/HotspotCatalogTestRunner.kt" \
  "$ROOT/scripts/HotspotValidationTestRunner.kt" \
  "$ROOT/scripts/LocalContentCacheTestRunner.kt" \
  "$ROOT/scripts/DownloadPolicyTestRunner.kt" \
  "$ROOT/scripts/DownloadEngineTestRunner.kt" \
  "$ROOT/scripts/PublicDnsPolicyTestRunner.kt" \
  "$ROOT/scripts/SystemProxyPolicyTestRunner.kt" \
  "$ROOT/scripts/DownloadCacheQuotaTestRunner.kt" \
  "$ROOT/scripts/DailyDownloadBudgetTestRunner.kt" \
  "$ROOT/scripts/DownloadResumeProtocolTestRunner.kt" \
  "$ROOT/scripts/TransferSchedulerPolicyTestRunner.kt" \
  -include-runtime -d "$TMP/all-model-tests.jar"
for runner in NetworkScoreTestRunnerKt CallConnectivityAdvisorTestRunnerKt NetworkDiagnosticTestRunnerKt DataOptimizerTestRunnerKt DiagnosticHistoryTestRunnerKt HotspotCatalogTestRunnerKt HotspotValidationTestRunnerKt LocalContentCacheTestRunnerKt DownloadPolicyTestRunnerKt DownloadEngineTestRunnerKt PublicDnsPolicyTestRunnerKt SystemProxyPolicyTestRunnerKt DownloadCacheQuotaTestRunnerKt DailyDownloadBudgetTestRunnerKt DownloadResumeProtocolTestRunnerKt TransferSchedulerPolicyTestRunnerKt; do
  java -cp "$TMP/all-model-tests.jar" "com.openlinkrf.mobile.$runner"
done
