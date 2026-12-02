#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

required=(
  "settings.gradle.kts"
  "build.gradle.kts"
  "gradle.properties"
  "app/build.gradle.kts"
  "app/src/main/AndroidManifest.xml"
  "app/src/main/java/com/openlinkrf/mobile/MainActivity.kt"
  "app/src/main/java/com/openlinkrf/mobile/CidrRange.kt"
  "app/src/test/java/com/openlinkrf/mobile/CidrRangeTest.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt"
  "app/src/main/java/com/openlinkrf/mobile/DestinationLockRegistry.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt"
  "app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetLedger.kt"
  "app/src/test/java/com/openlinkrf/mobile/DailyDownloadBudgetLedgerTest.kt"
  "scripts/DailyDownloadBudgetStoreTestRunner.kt"
  "scripts/run_daily_budget_store_tests.sh"
  "scripts/test-stubs/android/content/Context.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt"
  "scripts/DownloadCacheQuotaTestRunner.kt"
  "app/src/test/java/com/openlinkrf/mobile/DownloadCacheCoordinatorTest.kt"
  "scripts/DownloadCacheCoordinatorTestRunner.kt"
  "app/src/test/java/com/openlinkrf/mobile/DownloadDestinationLockTest.kt"
  "scripts/DownloadDestinationLockTestRunner.kt"
  "scripts/DownloadDestinationLockGcTestRunner.kt"
  "app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt"
  "app/src/main/java/com/openlinkrf/mobile/OkHttpPinnedDownloadHttpClient.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtDownloadScheduler.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtJobStartPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtScheduleConflictPolicy.kt"
  "app/src/test/java/com/openlinkrf/mobile/UidtJobStartPolicyTest.kt"
  "app/src/test/java/com/openlinkrf/mobile/UidtScheduleConflictPolicyTest.kt"
  "scripts/UidtJobStartPolicyTestRunner.kt"
  "scripts/UidtScheduleConflictPolicyTestRunner.kt"
  "app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt"
  "app/src/main/java/com/openlinkrf/mobile/OpenLinkUidtDownloadJobService.kt"
  "app/src/main/java/com/openlinkrf/mobile/OpenLinkUidtStopReceiver.kt"
  "app/src/main/java/com/openlinkrf/mobile/WorkStopReasonFormatter.kt"
  "app/src/test/java/com/openlinkrf/mobile/WorkStopReasonFormatterTest.kt"
  "scripts/WorkStopReasonFormatterTestRunner.kt"
  "app/src/main/java/com/openlinkrf/mobile/ProcessExitDiagnostics.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadRecoveryAdvisor.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatter.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonFormatter.kt"
  "app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonReader.kt"
  "app/src/test/java/com/openlinkrf/mobile/JobSchedulerPendingReasonFormatterTest.kt"
  "scripts/JobSchedulerPendingReasonTestRunner.kt"
  "scripts/android-stubs/android/app/job/JobScheduler.kt"
  "scripts/android-stubs/android/os/Build.kt"
  "scripts/run_job_scheduler_pending_reason_tests.sh"
  "app/src/test/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatterTest.kt"
  "scripts/JobSchedulerStopReasonFormatterTestRunner.kt"
  "scripts/run_job_scheduler_stop_reason_tests.sh"
  "app/src/test/java/com/openlinkrf/mobile/DownloadRecoveryAdvisorTest.kt"
  "scripts/DownloadRecoveryAdvisorTestRunner.kt"
  "scripts/run_download_recovery_tests.sh"
  "app/src/main/java/com/openlinkrf/mobile/ApplicationExitInfoReader.kt"
  "app/src/test/java/com/openlinkrf/mobile/ProcessExitDiagnosticsTest.kt"
  "scripts/ProcessExitDiagnosticsTestRunner.kt"
  "scripts/DownloadResumeStoreTestRunner.kt"
  "scripts/run_resume_store_tests.sh"
  "scripts/android-stubs/androidx/work/WorkInfo.kt"
  "app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt"
  "app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt"
  "scripts/run_all_model_tests.sh"
  "scripts/compile_worker_stubs.sh"
  "scripts/run_okhttp_pinned_client_tests.sh"
  "scripts/run_download_engine_tests.sh"
  "scripts/android-stubs/androidx/work/Work.kt"
)

for path in "${required[@]}"; do
  if [[ ! -f "$path" ]]; then
    echo "::error::Required P2.2-H integration file is missing: $path"
    exit 1
  fi
done

manifest="app/src/main/AndroidManifest.xml"
grep -Fq 'android.permission.ACCESS_NETWORK_STATE' "$manifest"
grep -Fq 'android.permission.INTERNET' "$manifest"
grep -Fq 'android:usesCleartextTraffic="false"' "$manifest"

if grep -Eq 'ACCESS_FINE_LOCATION|ACCESS_COARSE_LOCATION|ACCESS_WIFI_STATE|CHANGE_WIFI_STATE|CHANGE_NETWORK_STATE' "$manifest"; then
  echo "::error::Unexpected location, Wi-Fi scan or forced-network permission in manifest."
  exit 1
fi

grep -Fq 'registerDefaultNetworkCallback' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'getHistoricalProcessExitReasons' app/src/main/java/com/openlinkrf/mobile/ApplicationExitInfoReader.kt
grep -Fq 'ProcessExitDiagnostics.normalize' app/src/main/java/com/openlinkrf/mobile/ApplicationExitInfoReader.kt
grep -Fq 'ApplicationExitInfoReader.read' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'DownloadRecoveryAdvisor.decide' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'DownloadResumeStore.load(target, rawUrl, maximumBytes)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'scheduleConfirmedTransfer(pendingTransfer)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'DownloadRecoveryAdvisorTestRunner' scripts/run_all_model_tests.sh
grep -Fq 'ProcessExitDiagnostics.label' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
if grep -Eq 'getTraceInputStream|getProcessStateSummary' app/src/main/java/com/openlinkrf/mobile/ApplicationExitInfoReader.kt; then
  echo "::error::Process-exit diagnostics must not read traces or process-state payloads."
  exit 1
fi
grep -Fq 'Settings.Panel.ACTION_INTERNET_CONNECTIVITY' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'class CidrRange private constructor' app/src/main/java/com/openlinkrf/mobile/CidrRange.kt
grep -Fq 'MAX_BYTES = 25L * 1024 * 1024' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'ExistingWorkPolicy.APPEND_OR_REPLACE' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'APPEND_OR_REPLACE' scripts/android-stubs/androidx/work/Work.kt
if grep -Fq 'ExistingWorkPolicy.REPLACE' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt; then
  echo "::error::WorkManager must not cancel an active same-URL transfer."
  exit 1
fi
grep -Fq 'DownloadDestinationLock.tryAcquire(request.destination)' app/src/main/java/com/openlinkrf/mobile/DownloadEngine.kt
grep -Fq 'DownloadDestinationLock.tryAcquire(target)' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'DownloadDestinationLock.tryAcquire(target)' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt
grep -Fq 'DownloadCacheCoordinator.tryReserve(directory, target, expectedBytes, StatFs(directory.absolutePath).availableBytes, File(applicationContext.filesDir, "openlink_cache_reservations"))' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'DownloadCacheCoordinator.tryReserve(directory, target, maximumBytes, StatFs(directory.absolutePath).availableBytes, File(appContext.filesDir, "openlink_cache_reservations"))' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt
grep -Fq 'cacheLease.commit(result.bytes.coerceAtLeast(1L)' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'cacheLease.commit(result.bytes.coerceAtLeast(1L)' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt
grep -Fq 'DownloadCacheCoordinatorTestRunner' scripts/run_all_model_tests.sh
grep -Fq 'PARTIAL_SUFFIX = ".resume.part"' app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt
grep -Fq 'Files.isSymbolicLink(file.toPath())' app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt
grep -Fq 'filter { it.targetPath !in partialTargets }' app/src/main/java/com/openlinkrf/mobile/DownloadCacheQuota.kt
grep -Fq 'orphan partial payloads count against bytes' scripts/DownloadCacheQuotaTestRunner.kt
grep -Fq 'orphan partial payloads count against shared reservations' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'orphanPartialPayloadsCountAgainstSharedQuota' app/src/test/java/com/openlinkrf/mobile/DownloadCacheCoordinatorTest.kt
grep -Fq 'DownloadDiskSpacePolicy.plan' app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt
grep -Fq 'remainingDiskBytes' app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt
grep -Fq 'StatFs(directory.absolutePath).availableBytes' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'StatFs(directory.absolutePath).availableBytes' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt
grep -Fq 'disk preflight models old target plus only the remaining partial payload' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'diskPreflightCountsOldTargetAndOnlyRemainingPartialBytes' app/src/test/java/com/openlinkrf/mobile/DownloadCacheCoordinatorTest.kt
grep -Fq 'DownloadCacheCoordinator.kt' scripts/compile_worker_stubs.sh
grep -Fq 'DailyDownloadBudgetLedger.kt' scripts/compile_worker_stubs.sh
grep -Fq 'DownloadDestinationLockTestRunner' scripts/run_all_model_tests.sh
grep -Fq 'androidx.work:work-runtime-ktx:2.12.0' app/build.gradle.kts
grep -Fq 'com.squareup.okhttp3:okhttp:4.12.0' app/build.gradle.kts
grep -Fq 'android.permission.RUN_USER_INITIATED_JOBS' "$manifest"
grep -Fq 'android.permission.POST_NOTIFICATIONS' "$manifest"
grep -Fq 'OpenLinkUidtStopReceiver' "$manifest"
grep -Fq 'val jobNetwork = params.network' app/src/main/java/com/openlinkrf/mobile/OpenLinkUidtDownloadJobService.kt
grep -Fq 'UidtJobStartPolicy.decide' app/src/main/java/com/openlinkrf/mobile/OpenLinkUidtDownloadJobService.kt
uidt_scheduler="app/src/main/java/com/openlinkrf/mobile/UidtDownloadScheduler.kt"
grep -Fq 'UidtScheduleConflictPolicy.decide' "$uidt_scheduler"
grep -Fq 'allPendingJobs' "$uidt_scheduler"
grep -Fq 'fallbackAllowed' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
conflict_line="$(grep -nF 'UidtScheduleConflictPolicy.decide' "$uidt_scheduler" | head -n1 | cut -d: -f1)"
schedule_line="$(grep -nF 'jobScheduler.schedule(info)' "$uidt_scheduler" | head -n1 | cut -d: -f1)"
if [[ -z "$conflict_line" || -z "$schedule_line" ]] || (( conflict_line >= schedule_line )); then
  echo "::error::UIDT duplicate/conflict inspection must precede JobScheduler.schedule()."
  exit 1
fi
job_service="app/src/main/java/com/openlinkrf/mobile/OpenLinkUidtDownloadJobService.kt"
network_line="$(grep -nF 'val jobNetwork = params.network' "$job_service" | head -n1 | cut -d: -f1)"
decision_line="$(grep -nF 'UidtJobStartPolicy.decide' "$job_service" | head -n1 | cut -d: -f1)"
notification_line="$(grep -nF 'setNotification(params, notificationId' "$job_service" | head -n1 | cut -d: -f1)"
if [[ -z "$network_line" || -z "$decision_line" || -z "$notification_line" ]] || (( network_line >= decision_line || decision_line >= notification_line )); then
  echo "::error::UIDT must validate its JobScheduler network and notification permission before publishing progress notification."
  exit 1
fi
grep -Fq 'boundNetwork?.socketFactory' app/src/main/java/com/openlinkrf/mobile/OkHttpPinnedDownloadHttpClient.kt
grep -Fq 'boundNetwork?.getAllByName' app/src/main/java/com/openlinkrf/mobile/OkHttpPinnedDownloadHttpClient.kt
grep -Fq 'setRequiredNetwork(networkRequest)' app/src/main/java/com/openlinkrf/mobile/UidtDownloadScheduler.kt
grep -Fq 'proxyConfigured = network?.let' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'android-stubs/android/net/ConnectivityManager.kt' scripts/run_okhttp_pinned_client_tests.sh
grep -Fq 'fun socketFactory(factory: SocketFactory)' scripts/test-stubs/okhttp3/Http.kt
for script in scripts/compile_worker_stubs.sh scripts/run_okhttp_pinned_client_tests.sh scripts/run_download_engine_tests.sh; do
  grep -Fq 'DestinationLockRegistry.kt' "$script" || {
    echo "::error::$script must compile the destination-lock registry gate."
    exit 1
  }
  grep -Fq 'DownloadDestinationLock.kt' "$script" || {
    echo "::error::$script must compile the shared destination lock with DownloadEngine."
    exit 1
  }
done

while IFS= read -r -d '' script; do
  bash -n "$script"
done < <(find scripts -type f -name '*.sh' -print0)

worker_lock_line="$(grep -nF 'DownloadDestinationLock.tryAcquire(target)' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt | head -n1 | cut -d: -f1)"
worker_cache_line="$(grep -nF 'DownloadCacheCoordinator.tryReserve(directory, target, expectedBytes, StatFs(directory.absolutePath).availableBytes, File(applicationContext.filesDir, "openlink_cache_reservations"))' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt | head -n1 | cut -d: -f1)"
worker_engine_line="$(grep -nF 'DownloadEngine(client = OkHttpPinnedDownloadHttpClient()' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt | head -n1 | cut -d: -f1)"
worker_metadata_line="$(grep -nF 'val metadataPrefs' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt | head -n1 | cut -d: -f1)"
uidt_lock_line="$(grep -nF 'DownloadDestinationLock.tryAcquire(target)' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt | head -n1 | cut -d: -f1)"
uidt_cache_line="$(grep -nF 'DownloadCacheCoordinator.tryReserve(directory, target, maximumBytes, StatFs(directory.absolutePath).availableBytes, File(appContext.filesDir, "openlink_cache_reservations"))' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt | head -n1 | cut -d: -f1)"
uidt_engine_line="$(grep -nF 'DownloadEngine(client = boundClient' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt | head -n1 | cut -d: -f1)"
uidt_metadata_line="$(grep -nF 'val metadataPrefs' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt | head -n1 | cut -d: -f1)"
if [[ -z "$worker_lock_line" || -z "$worker_metadata_line" || -z "$uidt_lock_line" || -z "$uidt_metadata_line" || -z "$worker_cache_line" || -z "$uidt_cache_line" || -z "$worker_engine_line" || -z "$uidt_engine_line" ]] || (( worker_lock_line >= worker_metadata_line || uidt_lock_line >= uidt_metadata_line || worker_cache_line >= worker_engine_line || uidt_cache_line >= uidt_engine_line )); then
  echo "::error::Destination and cache reservations must be acquired before metadata mutation and transfer execution."
  exit 1
fi


destination_lock_file="app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt"
for invariant in "FileChannel.open(" "channel.tryLock()" "OverlappingFileLockException" "LinkOption.NOFOLLOW_LINKS" "processLock.close()"; do
  if ! grep -Fq "$invariant" "$destination_lock_file"; then
    echo "::error::Cross-process destination-lock invariant missing: $invariant"
    exit 1
  fi
done
grep -Fq "a different process cannot lock the same destination" scripts/DownloadDestinationLockTestRunner.kt || {
  echo "::error::Cross-process lock regression case missing."
  exit 1
}

registry_source="app/src/main/java/com/openlinkrf/mobile/DestinationLockRegistry.kt"
grep -Fq 'DestinationLockRegistry.withGate(parent)' app/src/main/java/com/openlinkrf/mobile/DownloadDestinationLock.kt
grep -Fq 'cleanupOrphanedLockFiles' "$registry_source"
grep -Fq 'REGISTRY_LOCK_FILE = ".registry.lck"' "$registry_source"
grep -Fq 'Files.deleteIfExists(path)' "$registry_source"
grep -Fq 'maxEntries in 1..256' "$registry_source"
grep -Fq 'maxDeletes in 1..64' "$registry_source"
grep -Fq 'DownloadDestinationLock.cleanupOrphanedLockFiles(directory, maxEntries = 32, maxDeletes = 16)' app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt
grep -Fq 'cleanup preserves a child-process lock and reclaims it after process death' scripts/DownloadDestinationLockGcTestRunner.kt
grep -Fq 'DownloadDestinationLockGcTestRunner: $passed/6 PASS' scripts/DownloadDestinationLockGcTestRunner.kt
grep -Fq 'DownloadDestinationLockGcTestRunner' scripts/run_all_model_tests.sh


daily_budget_store="app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetStore.kt"
daily_budget_ledger="app/src/main/java/com/openlinkrf/mobile/DailyDownloadBudgetLedger.kt"
daily_budget_runner="scripts/DailyDownloadBudgetStoreTestRunner.kt"
grep -Fq 'DailyDownloadBudgetLedger(File(context.filesDir, LEDGER_DIRECTORY))' "$daily_budget_store"
grep -Fq 'FileChannel.open(' "$daily_budget_ledger"
grep -Fq 'channel.lock()' "$daily_budget_ledger"
grep -Fq 'ATOMIC_MOVE' "$daily_budget_ledger"
grep -Fq 'three processes cannot reserve beyond one shared daily limit' "$daily_budget_runner"
grep -Fq 'same work ID reservation is idempotent after process restart' "$daily_budget_runner"
grep -Fq 'DailyDownloadBudgetLedger.kt' scripts/run_daily_budget_store_tests.sh
grep -Fq 'val existingBudgetReservation = budgetSnapshot.reservations[workId]' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt

grep -Fq 'DownloadCacheReservationLedger.kt' scripts/run_all_model_tests.sh
grep -Fq 'DownloadCacheReservationLedger.kt' scripts/compile_worker_stubs.sh
grep -Fq 'ledger.reserve(reservation)' app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt
grep -Fq 'ledger.release(handle)' app/src/main/java/com/openlinkrf/mobile/DownloadCacheCoordinator.kt
grep -Fq 'channel.tryLock()' app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt
grep -Fq 'pruneStale(root, stored)' app/src/main/java/com/openlinkrf/mobile/DownloadCacheReservationLedger.kt
grep -Fq 'aggregate cache quota is enforced across processes' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'stale reservation is pruned after process death' scripts/DownloadCacheCoordinatorTestRunner.kt

grep -Fq 'File(applicationContext.filesDir, "openlink_cache_reservations")' app/src/main/java/com/openlinkrf/mobile/OpenLinkDownloadWorker.kt
grep -Fq 'File(appContext.filesDir, "openlink_cache_reservations")' app/src/main/java/com/openlinkrf/mobile/UidtDownloadRunner.kt
grep -Fq 'corrupt persisted cache ledger fails closed' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'symbolic cache ledger directory fails closed' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'persistent cache ledger can live outside the evictable payload directory' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'DownloadCacheCoordinatorTestRunner: $passed/24 PASS' scripts/DownloadCacheCoordinatorTestRunner.kt
grep -Fq 'WorkStopReasonFormatter.label(stopReason)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'JobSchedulerStopReasonFormatter.label(Build.VERSION.SDK_INT, stopReason)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'JobSchedulerPendingReasonReader.read(applicationContext, uidtId)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'JobSchedulerPendingReasonFormatter.label(Build.VERSION.SDK_INT, reason)' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'getPendingJobReason(jobId)' app/src/main/java/com/openlinkrf/mobile/JobSchedulerPendingReasonReader.kt
grep -Fq 'JobSchedulerStopReasonFormatterTestRunner' scripts/run_all_model_tests.sh
grep -Fq 'info.stopReason' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'Build.VERSION.SDK_INT >= Build.VERSION_CODES.S' app/src/main/java/com/openlinkrf/mobile/MainActivity.kt
grep -Fq 'editor.commit()' app/src/main/java/com/openlinkrf/mobile/UidtDownloadScheduler.kt
grep -Fq 'STOP_REASON_QUOTA' app/src/main/java/com/openlinkrf/mobile/WorkStopReasonFormatter.kt
resume_store="app/src/main/java/com/openlinkrf/mobile/DownloadResumeStore.kt"
grep -Fq 'LinkOption.NOFOLLOW_LINKS' "$resume_store"
grep -Fq 'Files.newInputStream' "$resume_store"
grep -Fq 'Files.newOutputStream' "$resume_store"
grep -Fq 'AtomicMoveNotSupportedException' "$resume_store"
grep -Fq 'DownloadResumeStoreTestRunner' scripts/run_all_model_tests.sh

echo "OPENLINK P2.2-H source integration checks: PASS"
