package com.openlinkrf.mobile

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Network
import android.os.BatteryManager
import android.os.StatFs
import java.io.File

data class UidtDownloadOutcome(val state: String, val message: String, val retryable: Boolean, val networkBytes: Long = 0L, val fileBytes: Long? = null)

/** Reuses the same fail-closed DownloadEngine, resume store, budget and cache as WorkManager. */
class UidtDownloadRunner(context: Context) {
    private val appContext = context.applicationContext

    fun execute(jobId: Int, url: String, maximumBytes: Long, allowMetered: Boolean, network: Network,
        shouldStop: () -> Boolean, onProgress: (Long) -> Unit): UidtDownloadOutcome {
        if (maximumBytes !in 1..OpenLinkDownloadScheduler.MAX_BYTES) return UidtDownloadOutcome("échec", "Plafond de transfert invalide.", false)
        val key = OpenLinkDownloadScheduler.downloadKey(url)
        val directory = File(appContext.filesDir, "openlink_downloads")
        val target = File(directory, "$key.bin")
        val destinationLease = when (val attempt = DownloadDestinationLock.tryAcquire(target)) {
            is DownloadDestinationLockAttempt.Acquired -> attempt.lease
            DownloadDestinationLockAttempt.Busy ->
                return UidtDownloadOutcome("à reprendre", "Une autre tâche OPENLINK utilise déjà cette destination; reprise différée.", true)
            is DownloadDestinationLockAttempt.Failed ->
                return UidtDownloadOutcome("échec", attempt.reason, false)
        }
        return destinationLease.use {
        val metadataPrefs = appContext.getSharedPreferences("openlink_download_metadata", Context.MODE_PRIVATE)
        val previous = HttpCacheValidators(metadataPrefs.getString("$key.etag", null), metadataPrefs.getString("$key.modified", null))
        val budgetStore = DailyDownloadBudgetStore(appContext)
        val reservationId = "uidt-$jobId"
        val existing = budgetStore.snapshot().reservations[reservationId]
        if (existing != null && existing.amountBytes != maximumBytes) budgetStore.release(reservationId)
        if (budgetStore.snapshot().reservations[reservationId] == null && !budgetStore.reserve(reservationId, maximumBytes)) {
            return UidtDownloadOutcome("échec", "Budget journalier insuffisant pour réserver le plafond du transfert.", false)
        }

        try {
            fun policySnapshot(): DownloadPolicyInput {
                val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val caps = manager.getNetworkCapabilities(network)
                val connected = caps != null
                val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
                val metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true
                val cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
                val roaming = cellular && caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING) != true
                val dataSaver = manager.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
                val battery = appContext.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
                val storage = StatFs(appContext.filesDir.absolutePath)
                val proxyConfigured = manager.getLinkProperties(network)?.httpProxy != null
                return DownloadPolicyInput(networkConnected = connected, internetValidated = validated, metered = metered,
                    roaming = roaming, dataSaver = dataSaver, batteryLow = battery in 0..15,
                    storageLow = storage.availableBytes < 100L * 1024 * 1024, wifiOnly = !allowMetered,
                    allowMetered = allowMetered, expectedBytes = maximumBytes, maxItemBytes = maximumBytes,
                    proxyConfigured = proxyConfigured)
            }

            val policy = DownloadPolicy.evaluate(policySnapshot())
            when (policy.decision) {
                TransferDecision.REJECT -> return UidtDownloadOutcome("échec", policy.reason, false)
                TransferDecision.DEFER -> return UidtDownloadOutcome("différé", policy.reason, true)
                TransferDecision.ALLOW_NOW -> Unit
            }
            if (!directory.exists() && !directory.mkdirs()) return UidtDownloadOutcome("échec", "Impossible de créer le dossier de téléchargement.", false)
            val quota = DownloadCacheQuota.plan(directory.listFiles()?.toList().orEmpty(), target, maximumBytes)
            if (!quota.allowed) return UidtDownloadOutcome("échec", "Quota du cache local atteint; libérer de l'espace avant le transfert.", false)

            var networkBytes = 0L
            var lastChargedBytes = 0L
            var chargeFailed = false
            val boundResolver = StrictPublicHostResolver(RawHostResolver { host -> network.getAllByName(host).toList() })
            val boundClient = OkHttpPinnedDownloadHttpClient(boundNetwork = network, strictResolver = boundResolver)
            val result = DownloadEngine(client = boundClient, resolver = boundResolver, policyProvider = ::policySnapshot).download(
                DownloadRequest(url = url, destination = target, maximumBytes = maximumBytes,
                    cachedValidators = previous, cachedCopyExists = target.isFile,
                    shouldStop = { shouldStop() || chargeFailed },
                    onProgress = { received ->
                        networkBytes = received
                        if (received - lastChargedBytes >= 256L * 1024) {
                            val delta = received - lastChargedBytes
                            if (!budgetStore.charge(reservationId, delta)) chargeFailed = true else lastChargedBytes = received
                        }
                        onProgress(received)
                    })
            )
            val actualNetworkBytes = if (result is DownloadResult.Downloaded) result.networkBytes else networkBytes
            val pendingCharge = actualNetworkBytes - lastChargedBytes
            if (pendingCharge > 0 && !budgetStore.charge(reservationId, pendingCharge)) chargeFailed = true
            if (chargeFailed) return UidtDownloadOutcome("échec", "Comptabilisation du budget data impossible; transfert arrêté.", false, actualNetworkBytes)

            return when (result) {
                is DownloadResult.Downloaded -> {
                    val actualQuota = DownloadCacheQuota.plan(directory.listFiles()?.toList().orEmpty(), target, result.bytes.coerceAtLeast(1L))
                    if (!actualQuota.allowed) return UidtDownloadOutcome("échec", "Le cache dépasserait son quota après téléchargement.", false, result.networkBytes, result.bytes)
                    for (victim in actualQuota.evictFiles) {
                        val victimKey = victim.name.removeSuffix(".bin")
                        if (!victim.delete() && victim.exists()) return UidtDownloadOutcome("à reprendre", "Éviction du cache impossible; le transfert sera retenté.", true, result.networkBytes, result.bytes)
                        DownloadResumeStore.clear(victim)
                        metadataPrefs.edit().remove("$victimKey.etag").remove("$victimKey.modified")
                            .remove("$victimKey.bytes").remove("$victimKey.sha256").remove("$victimKey.source").apply()
                    }
                    val sourceLabel = runCatching { java.net.URI(url).host?.take(100) }.getOrNull() ?: "Source HTTPS"
                    metadataPrefs.edit().putString("$key.etag", result.metadata.etag).putString("$key.modified", result.metadata.lastModified)
                        .putLong("$key.bytes", result.bytes).putString("$key.sha256", result.sha256).putString("$key.source", sourceLabel).apply()
                    UidtDownloadOutcome("terminé", "Téléchargement vérifié; SHA-256 ${result.sha256}.", false, result.networkBytes, result.bytes)
                }
                is DownloadResult.NotModified -> {
                    metadataPrefs.edit().putString("$key.etag", result.metadata.etag).putString("$key.modified", result.metadata.lastModified).apply()
                    UidtDownloadOutcome("terminé", "Copie locale réutilisée (HTTP 304).", false, 0L, target.length())
                }
                is DownloadResult.Failed -> UidtDownloadOutcome(if (result.retryable) "à reprendre" else "échec", result.message, result.retryable, actualNetworkBytes)
            }
        } finally {
            budgetStore.release(reservationId)
        }
        }
    }
}
