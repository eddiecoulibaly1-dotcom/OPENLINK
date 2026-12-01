package com.openlinkrf.mobile

private fun checkTransfer(name: String, condition: Boolean) {
    if (!condition) error("FAIL: $name")
    println("PASS: $name")
}

fun main() {
    val base = TransferSchedulerInput(
        apiLevel = 34, userInitiated = true, appVisibleAtScheduling = true,
        longRunning = true, estimatedBytes = 12L * 1024 * 1024,
        internetValidated = true, metered = false, wifiOnly = true,
        allowMetered = false, dataSaverEnabled = false, roaming = false
    )
    checkTransfer("Android 14 visible long user transfer selects UIDT and notification", TransferSchedulerPolicy.decide(base).let { it.route == TransferSchedulerRoute.USER_INITIATED_DATA_TRANSFER && it.notificationRequired && it.estimateRequired })
    checkTransfer("Android 13 uses WorkManager fallback", TransferSchedulerPolicy.decide(base.copy(apiLevel = 33)).route == TransferSchedulerRoute.WORK_MANAGER)
    checkTransfer("background scheduling falls back to WorkManager", TransferSchedulerPolicy.decide(base.copy(appVisibleAtScheduling = false)).route == TransferSchedulerRoute.WORK_MANAGER)
    checkTransfer("short transfer remains WorkManager", TransferSchedulerPolicy.decide(base.copy(longRunning = false)).route == TransferSchedulerRoute.WORK_MANAGER)
    checkTransfer("unvalidated network defers", TransferSchedulerPolicy.decide(base.copy(internetValidated = false)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("Wi-Fi-only blocks metered connection", TransferSchedulerPolicy.decide(base.copy(metered = true)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("explicit measured-network permission allows metered transfer", TransferSchedulerPolicy.decide(base.copy(metered = true, wifiOnly = false, allowMetered = true)).route == TransferSchedulerRoute.USER_INITIATED_DATA_TRANSFER)
    checkTransfer("Data Saver blocks metered transfer", TransferSchedulerPolicy.decide(base.copy(metered = true, wifiOnly = false, allowMetered = true, dataSaverEnabled = true)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("roaming remains blocked", TransferSchedulerPolicy.decide(base.copy(roaming = true, metered = false)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("missing size estimate defers", TransferSchedulerPolicy.decide(base.copy(estimatedBytes = null)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("non-positive size estimate defers", TransferSchedulerPolicy.decide(base.copy(estimatedBytes = 0L)).route == TransferSchedulerRoute.DEFER)
    checkTransfer("long transfer without UIDT and no WM fallback defers", TransferSchedulerPolicy.decide(base.copy(apiLevel = 33, allowWorkManagerFallback = false)).route == TransferSchedulerRoute.DEFER)
    val android16Fallback = TransferSchedulerPolicy.decide(base.copy(apiLevel = 36, appVisibleAtScheduling = false))
    checkTransfer("Android 16 long WorkManager fallback requires foreground notification", android16Fallback.route == TransferSchedulerRoute.WORK_MANAGER && android16Fallback.notificationRequired)
    checkTransfer("Android 16 long WorkManager fallback flags job quota risk", android16Fallback.systemQuotaRisk && android16Fallback.reason.contains("quotas"))
    val android15Fallback = TransferSchedulerPolicy.decide(base.copy(apiLevel = 35, appVisibleAtScheduling = false))
    checkTransfer("Android 15 long WorkManager fallback notification without API 36 quota warning", android15Fallback.notificationRequired && !android15Fallback.systemQuotaRisk)
    println("15 TransferSchedulerPolicy cases passed")
}
