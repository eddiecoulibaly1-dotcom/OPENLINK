package com.openlinkrf.mobile

import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import java.security.MessageDigest

data class UidtScheduleResult(val success: Boolean, val jobId: Int?, val message: String)
data class UidtDownloadStatus(val state: String, val transferredBytes: Long, val reason: String?, val stopReason: Int?, val updatedAtMillis: Long)

/** Schedules only a user-confirmed OPENLINK download as a real Android 14+ UIDT JobService. */
object UidtDownloadScheduler {
    const val EXTRA_URL = "openlink.uidt.url"
    const val EXTRA_MAXIMUM_BYTES = "openlink.uidt.maximum_bytes"
    const val EXTRA_ALLOW_METERED = "openlink.uidt.allow_metered"
    private const val PREFS = "openlink_uidt_status"
    private const val PREFIX = "job."
    private const val BACKOFF_MILLIS = 15L * 60 * 1000

    fun schedule(context: Context, url: String, maximumBytes: Long, allowMetered: Boolean): UidtScheduleResult {
        if (Build.VERSION.SDK_INT < 34) return UidtScheduleResult(false, null, "UIDT exige Android 14 ou ultérieur.")
        if (maximumBytes !in 1..UidtTransferEligibilityPolicy.MAX_TRANSFER_BYTES) return UidtScheduleResult(false, null, "Plafond de transfert hors limites.")
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!notificationManager.areNotificationsEnabled()) return UidtScheduleResult(false, null, "Notifications non autorisées; repli WorkManager.")
        val jobId = stableJobId(url, maximumBytes)
        val extras = PersistableBundle().apply {
            putString(EXTRA_URL, url)
            putLong(EXTRA_MAXIMUM_BYTES, maximumBytes)
            putBoolean(EXTRA_ALLOW_METERED, allowMetered)
        }
        val networkType = if (allowMetered) JobInfo.NETWORK_TYPE_NOT_ROAMING else JobInfo.NETWORK_TYPE_UNMETERED
        val info = JobInfo.Builder(jobId, ComponentName(context, OpenLinkUidtDownloadJobService::class.java))
            .setUserInitiated(true)
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            // The user-selected hard cap is a conservative upper-bound estimate, not measured payload size.
            .setEstimatedNetworkBytes(maximumBytes, 0L)
            .setBackoffCriteria(BACKOFF_MILLIS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .setExtras(extras)
            .build()
        return try {
            val result = (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).schedule(info)
            if (result == JobScheduler.RESULT_SUCCESS) {
                rememberLatestJob(context, jobId)
                writeStatus(context, jobId, "programmé", 0L, null, null)
                UidtScheduleResult(true, jobId, "UIDT programmé.")
            } else UidtScheduleResult(false, null, "JobScheduler a refusé la programmation UIDT (code $result).")
        } catch (e: SecurityException) {
            UidtScheduleResult(false, null, "Permission UIDT ou condition système refusée : ${safeMessage(e)}")
        } catch (e: IllegalArgumentException) {
            UidtScheduleResult(false, null, "Paramètres UIDT invalides : ${safeMessage(e)}")
        }
    }

    fun rememberLatestJob(context: Context, jobId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("latest_job_id", jobId).apply()
    }

    fun latestJobId(context: Context): Int? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("latest_job_id", -1)
            .takeIf { it in 100_000..899_999 }

    fun clearLatestJob(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("latest_job_id").apply()
    }

    fun cancel(context: Context, jobId: Int) {
        runCatching { (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).cancel(jobId) }
        writeStatus(context, jobId, "annulé", readStatus(context, jobId)?.transferredBytes ?: 0L, "Annulation demandée depuis OPENLINK.", null)
    }

    fun isPending(context: Context, jobId: Int): Boolean =
        runCatching { (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).getPendingJob(jobId) != null }.getOrDefault(false)

    fun writeStatus(context: Context, jobId: Int, state: String, transferredBytes: Long, reason: String?, stopReason: Int?) {
        val key = PREFIX + jobId + "."
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key + "state", state.take(40))
            .putLong(key + "bytes", transferredBytes.coerceAtLeast(0L))
            .putString(key + "reason", reason?.take(180))
            .putInt(key + "stop_reason", stopReason ?: Int.MIN_VALUE)
            .putLong(key + "updated", System.currentTimeMillis())
            .apply()
    }

    fun readStatus(context: Context, jobId: Int): UidtDownloadStatus? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = PREFIX + jobId + "."
        if (!prefs.contains(key + "state")) return null
        val stop = prefs.getInt(key + "stop_reason", Int.MIN_VALUE)
        return UidtDownloadStatus(prefs.getString(key + "state", "inconnu") ?: "inconnu",
            prefs.getLong(key + "bytes", 0L), prefs.getString(key + "reason", null),
            stop.takeUnless { it == Int.MIN_VALUE }, prefs.getLong(key + "updated", 0L))
    }

    private fun stableJobId(url: String, maximumBytes: Long): Int {
        val digest = MessageDigest.getInstance("SHA-256").digest("$url|$maximumBytes".toByteArray(Charsets.UTF_8))
        val raw = ((digest[0].toInt() and 0xff) shl 24) or ((digest[1].toInt() and 0xff) shl 16) or
            ((digest[2].toInt() and 0xff) shl 8) or (digest[3].toInt() and 0xff)
        return 100_000 + ((raw and Int.MAX_VALUE) % 800_000)
    }

    private fun safeMessage(error: Throwable): String = (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
}
