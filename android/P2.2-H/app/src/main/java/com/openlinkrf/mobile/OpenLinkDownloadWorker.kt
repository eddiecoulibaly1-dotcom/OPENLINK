package com.openlinkrf.mobile

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.StatFs
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Schedules only OPENLINK's own user-selected HTTPS transfers; never other app traffic. */
object OpenLinkDownloadScheduler {
    const val INPUT_URL = "url"
    const val INPUT_EXPECTED_BYTES = "expected_bytes"
    const val INPUT_ALLOW_METERED = "allow_metered"
    const val MAX_BYTES = 25L * 1024 * 1024

    fun enqueue(context: Context, url: String, expectedBytes: Long, allowMetered: Boolean = false): java.util.UUID {
        require(url.length <= 4096) { "URL too long" }
        require(expectedBytes in 1..MAX_BYTES) { "User-specified transfer cap outside OPENLINK bounds" }
        val networkType = if (allowMetered) NetworkType.NOT_ROAMING else NetworkType.UNMETERED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<OpenLinkDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(Data.Builder()
                .putString(INPUT_URL, url)
                .putLong(INPUT_EXPECTED_BYTES, expectedBytes)
                .putBoolean(INPUT_ALLOW_METERED, allowMetered)
                .build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .addTag("openlink-user-download")
            .build()
        val key = sha256(url.toByteArray(Charsets.UTF_8))
        // APPEND_OR_REPLACE queues same-URL requests; REPLACE would cancel an active transfer.
        WorkManager.getInstance(context).enqueueUniqueWork("openlink-download-$key", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        return request.id
    }

    fun downloadKey(url: String): String = sha256(url.toByteArray(Charsets.UTF_8))
    fun discardPartial(context: Context, key: String) {
        if (!key.matches(Regex("[a-f0-9]{64}"))) return
        val target = File(File(context.filesDir, "openlink_downloads"), "$key.bin")
        DownloadResumeStore.clear(target)
    }
    private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

class OpenLinkDownloadWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val url = inputData.getString(OpenLinkDownloadScheduler.INPUT_URL) ?: return Result.failure()
        val expectedBytes = inputData.getLong(OpenLinkDownloadScheduler.INPUT_EXPECTED_BYTES, -1L)
        val allowMetered = inputData.getBoolean(OpenLinkDownloadScheduler.INPUT_ALLOW_METERED, false)
        if (expectedBytes !in 1..OpenLinkDownloadScheduler.MAX_BYTES) return Result.failure()
        val key = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        val directory = File(applicationContext.filesDir, "openlink_downloads")
        val target = File(directory, "$key.bin")
        val destinationLease = when (val attempt = DownloadDestinationLock.tryAcquire(target)) {
            is DownloadDestinationLockAttempt.Acquired -> attempt.lease
            DownloadDestinationLockAttempt.Busy -> return Result.retry()
            is DownloadDestinationLockAttempt.Failed ->
                return Result.failure(Data.Builder().putString("reason", attempt.reason).build())
        }
        return destinationLease.use {
        val metadataPrefs = applicationContext.getSharedPreferences("openlink_download_metadata", Context.MODE_PRIVATE)
        val previous = HttpCacheValidators(metadataPrefs.getString("$key.etag", null), metadataPrefs.getString("$key.modified", null))
        val budgetStore = DailyDownloadBudgetStore(applicationContext)
        val workId = id.toString()
        val budgetSnapshot = budgetStore.snapshot()
        val existingBudgetReservation = budgetSnapshot.reservations[workId]
        if (existingBudgetReservation == null && expectedBytes > budgetSnapshot.remainingBytes) {
            return Result.failure(Data.Builder().putString("reason", "Budget data quotidien insuffisant : ${budgetSnapshot.remainingBytes} octets disponibles.").build())
        }
        if (existingBudgetReservation != null && existingBudgetReservation.amountBytes != expectedBytes) {
            return Result.failure(Data.Builder().putString("reason", "La réservation persistante ne correspond plus au plafond de ce travail.").build())
        }

        fun policySnapshot(): DownloadPolicyInput {
            val cm = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = network?.let(cm::getNetworkCapabilities)
            val connected = network != null && caps != null
            val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            val metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true
            val roaming = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING).not()
            val dataSaver = cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
            val battery = applicationContext.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            val storage = StatFs(applicationContext.filesDir.absolutePath)
            return DownloadPolicyInput(
                networkConnected = connected,
                internetValidated = validated,
                metered = metered,
                roaming = roaming,
                dataSaver = dataSaver,
                batteryLow = battery in 0..15,
                storageLow = storage.availableBytes < 100L * 1024 * 1024,
                wifiOnly = !allowMetered,
                proxyConfigured = network?.let { cm.getLinkProperties(it)?.httpProxy != null } ?: false,
                allowMetered = allowMetered,
                expectedBytes = expectedBytes,
                maxItemBytes = expectedBytes
            )
        }

        val policyNow = DownloadPolicy.evaluate(policySnapshot())
        when (policyNow.decision) {
            TransferDecision.REJECT -> return Result.failure(Data.Builder().putString("reason", policyNow.reason).build())
            TransferDecision.DEFER -> return Result.retry()
            TransferDecision.ALLOW_NOW -> Unit
        }
        if (!directory.exists() && !directory.mkdirs()) return Result.failure(Data.Builder().putString("reason", "Impossible de créer le dossier de téléchargement.").build())
        val cacheLease = when (val attempt = DownloadCacheCoordinator.tryReserve(directory, target, expectedBytes, StatFs(directory.absolutePath).availableBytes, File(applicationContext.filesDir, "openlink_cache_reservations"))) {
            is DownloadCacheReservationAttempt.Acquired -> attempt.lease
            DownloadCacheReservationAttempt.Busy -> return Result.retry()
            is DownloadCacheReservationAttempt.Rejected -> return Result.failure(Data.Builder().putString("reason", attempt.reason).build())
        }
        try {
        // User-entered size is a hard payload cap. Reservations prevent concurrent jobs overspending the daily budget.
        // Eviction is postponed until a successful replacement so failed transfers do not erase older cached files.
        if (!budgetStore.reserve(workId, expectedBytes)) return Result.failure(Data.Builder().putString("reason", "Budget journalier épuisé ou déjà réservé par un autre téléchargement.").build())
        val resumeBaseBytes = DownloadResumeStore.load(target, url, expectedBytes)?.partialBytes ?: 0L
        setProgressAsync(Data.Builder().putLong("bytes_received", resumeBaseBytes).putLong("expected_bytes", expectedBytes).build())
        var lastProgressBytes = resumeBaseBytes
        var totalReceivedBytes = 0L
        var lastChargedBytes = 0L
        var chargeFailed = false
        try {
            val result = DownloadEngine(client = OkHttpPinnedDownloadHttpClient(), policyProvider = ::policySnapshot).download(
                DownloadRequest(
                    url = url,
                    destination = target,
                    maximumBytes = expectedBytes,
                    cachedValidators = previous,
                    cachedCopyExists = target.exists(),
                    shouldStop = { isStopped || chargeFailed },
                    onProgress = { received ->
                        totalReceivedBytes = received
                        if (received - lastChargedBytes >= 256L * 1024) {
                            val delta = received - lastChargedBytes
                            if (!budgetStore.charge(workId, delta)) chargeFailed = true else lastChargedBytes = received
                        }
                    },
                    onFileProgress = { fileReceived ->
                        if (fileReceived - lastProgressBytes >= 256L * 1024 || fileReceived == expectedBytes) {
                            lastProgressBytes = fileReceived
                            setProgressAsync(Data.Builder().putLong("bytes_received", fileReceived).putLong("expected_bytes", expectedBytes).build())
                        }
                    }
                )
            )
            val finalReceived = if (result is DownloadResult.Downloaded) result.networkBytes else totalReceivedBytes
            val pendingCharge = finalReceived - lastChargedBytes
            if (pendingCharge > 0 && !budgetStore.charge(workId, pendingCharge)) chargeFailed = true
            if (chargeFailed) return Result.failure(Data.Builder().putString("reason", "Comptabilisation du budget impossible; transfert interrompu.").build())
            fun cleanupEvicted(victim: File) {
                val victimKey = victim.name.removeSuffix(".bin")
                DownloadResumeStore.clear(victim)
                metadataPrefs.edit().remove("$victimKey.etag").remove("$victimKey.modified")
                    .remove("$victimKey.bytes").remove("$victimKey.sha256").remove("$victimKey.source").apply()
            }
            return when (result) {
                is DownloadResult.Downloaded -> {
                    when (val commit = cacheLease.commit(result.bytes.coerceAtLeast(1L), ::cleanupEvicted)) {
                        is DownloadCacheCommitResult.Committed -> Unit
                        is DownloadCacheCommitResult.Rejected -> return if (commit.retryable) Result.retry()
                            else Result.failure(Data.Builder().putString("reason", commit.reason).build())
                    }
                    val sourceLabel = try { java.net.URI(url).host?.take(100) ?: "Source HTTPS" } catch (_: Exception) { "Source HTTPS" }
                    metadataPrefs.edit().putString("$key.etag", result.metadata.etag).putString("$key.modified", result.metadata.lastModified)
                        .putLong("$key.bytes", result.bytes).putString("$key.sha256", result.sha256).putString("$key.source", sourceLabel).apply()
                    Result.success(Data.Builder().putLong("bytes_downloaded", result.networkBytes).putLong("file_bytes", result.bytes).putString("sha256", result.sha256).build())
                }
                is DownloadResult.NotModified -> {
                    val cachedBytes = target.length()
                    val quotaBytes = cachedBytes.coerceAtLeast(1L)
                    if (quotaBytes > expectedBytes) return Result.failure(Data.Builder().putString("reason", "La copie locale HTTP 304 dépasse le plafond réservé.").build())
                    when (val commit = cacheLease.commit(quotaBytes, ::cleanupEvicted)) {
                        is DownloadCacheCommitResult.Committed -> Unit
                        is DownloadCacheCommitResult.Rejected -> return if (commit.retryable) Result.retry()
                            else Result.failure(Data.Builder().putString("reason", commit.reason).build())
                    }
                    metadataPrefs.edit().putString("$key.etag", result.metadata.etag).putString("$key.modified", result.metadata.lastModified).apply()
                    Result.success(Data.Builder().putLong("bytes_downloaded", 0L).putBoolean("cache_reused", true).build())
                }
                is DownloadResult.Failed -> if (result.retryable) Result.retry() else Result.failure(Data.Builder().putString("reason", result.message).build())
            }
        } finally {
            budgetStore.release(workId)
        }
        } finally {
            cacheLease.close()
        }
        }
    }
}
