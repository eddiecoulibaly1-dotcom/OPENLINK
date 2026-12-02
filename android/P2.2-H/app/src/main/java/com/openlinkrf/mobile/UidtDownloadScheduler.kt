package com.openlinkrf.mobile

import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.PersistableBundle

data class UidtScheduleResult(
    val success: Boolean,
    val jobId: Int?,
    val message: String,
    val alreadyActive: Boolean = false,
    val fallbackAllowed: Boolean = true
)
data class UidtDownloadStatus(val state: String, val transferredBytes: Long, val reason: String?, val stopReason: Int?, val updatedAtMillis: Long)

/** Schedules only a user-confirmed OPENLINK download as a real Android 14+ UIDT JobService. */
object UidtDownloadScheduler {
    const val EXTRA_URL = "openlink.uidt.url"
    const val EXTRA_MAXIMUM_BYTES = "openlink.uidt.maximum_bytes"
    const val EXTRA_ALLOW_METERED = "openlink.uidt.allow_metered"
    const val EXTRA_JOB_ID = "openlink.uidt.job_id"
    private const val PREFS = "openlink_uidt_status"
    private const val PREFIX = "job."
    private const val BACKOFF_MILLIS = 15L * 60 * 1000

    /**
     * JobScheduler.schedule() replaces and stops a currently running job with the same ID.
     * Inspect pending and executing jobs first; never silently replace a live URL transfer.
     */
    @Synchronized
    fun schedule(context: Context, url: String, maximumBytes: Long, allowMetered: Boolean): UidtScheduleResult {
        if (Build.VERSION.SDK_INT < 34) return UidtScheduleResult(false, null, "UIDT exige Android 14 ou ultérieur.")
        if (maximumBytes !in 1..UidtTransferEligibilityPolicy.MAX_TRANSFER_BYTES) {
            return UidtScheduleResult(false, null, "Plafond de transfert hors limites.")
        }

        val jobScheduler = try {
            context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        } catch (e: Exception) {
            return UidtScheduleResult(
                false, null, "JobScheduler indisponible; aucun transfert de remplacement n'a été programmé.",
                fallbackAllowed = false
            )
        }
        val component = ComponentName(context, OpenLinkUidtDownloadJobService::class.java)
        val proposedJobId = UidtScheduleConflictPolicy.stableJobId(url)
        val existingJobs = try {
            jobScheduler.allPendingJobs.map { job ->
                val jobExtras = job.extras
                UidtScheduledJobDescriptor(
                    jobId = job.id,
                    serviceClassName = job.service?.className,
                    url = jobExtras.getString(EXTRA_URL),
                    maximumBytes = if (jobExtras.containsKey(EXTRA_MAXIMUM_BYTES))
                        jobExtras.getLong(EXTRA_MAXIMUM_BYTES) else null,
                    allowMetered = if (jobExtras.containsKey(EXTRA_ALLOW_METERED))
                        jobExtras.getBoolean(EXTRA_ALLOW_METERED) else null
                )
            }
        } catch (e: Exception) {
            return UidtScheduleResult(
                false, null,
                "Impossible de vérifier les transferts UIDT déjà actifs; aucun repli concurrent n'a été lancé.",
                fallbackAllowed = false
            )
        }

        val conflict = UidtScheduleConflictPolicy.decide(
            UidtScheduleRequest(url, maximumBytes, allowMetered),
            proposedJobId,
            existingJobs,
            component.className
        )
        when (conflict.kind) {
            UidtScheduleConflictKind.ALREADY_ACTIVE,
            UidtScheduleConflictKind.ACTIVE_SETTINGS_DIFFER -> {
                val activeId = conflict.jobId ?: return UidtScheduleResult(
                    false, null, "État de transfert actif incohérent; aucune modification effectuée.",
                    fallbackAllowed = false
                )
                rememberLatestJob(context, activeId)
                val message = if (conflict.kind == UidtScheduleConflictKind.ALREADY_ACTIVE) {
                    "Un transfert pour cette URL est déjà en attente ou en cours (job $activeId). Aucun doublon n'a été créé."
                } else {
                    "Un transfert pour cette URL est déjà en attente ou en cours (job $activeId) avec d'autres paramètres. " +
                        "Le plafond et le consentement existants sont conservés; aucun remplacement ni transfert concurrent n'a été lancé."
                }
                return UidtScheduleResult(true, activeId, message, alreadyActive = true, fallbackAllowed = false)
            }
            UidtScheduleConflictKind.JOB_ID_COLLISION -> {
                return UidtScheduleResult(
                    false, null,
                    "Collision d'identifiant JobScheduler ($proposedJobId). Aucun job existant n'a été remplacé.",
                    fallbackAllowed = false
                )
            }
            UidtScheduleConflictKind.SCHEDULE_NEW -> Unit
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!notificationManager.areNotificationsEnabled()) {
            return UidtScheduleResult(false, null, "Notifications non autorisées; repli WorkManager.", fallbackAllowed = true)
        }

        val extras = PersistableBundle().apply {
            putString(EXTRA_URL, url)
            putLong(EXTRA_MAXIMUM_BYTES, maximumBytes)
            putBoolean(EXTRA_ALLOW_METERED, allowMetered)
        }
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
            .apply {
                if (!allowMetered) addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            }
            .build()
        val info = JobInfo.Builder(proposedJobId, component)
            .setUserInitiated(true)
            .setRequiredNetwork(networkRequest)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            // The user-selected hard cap is a conservative upper-bound estimate, not measured payload size.
            .setEstimatedNetworkBytes(maximumBytes, 0L)
            .setBackoffCriteria(BACKOFF_MILLIS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .setExtras(extras)
            .build()
        return try {
            val result = jobScheduler.schedule(info)
            if (result == JobScheduler.RESULT_SUCCESS) {
                rememberLatestJob(context, proposedJobId)
                writeStatus(context, proposedJobId, "programmé", 0L, null, null)
                UidtScheduleResult(true, proposedJobId, "UIDT programmé.")
            } else {
                UidtScheduleResult(false, null, "JobScheduler a refusé la programmation UIDT (code $result).")
            }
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
        val bytes = readStatus(context, jobId)?.transferredBytes ?: 0L
        writeStatus(context, jobId, "annulation demandée", bytes, "Arrêt demandé depuis la notification OPENLINK.", null)
        runCatching { (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).cancel(jobId) }
        writeStatus(context, jobId, "annulé", bytes, "Transfert arrêté par l'utilisateur; reprise manuelle possible si le serveur a fourni un ETag fort.", null)
        runCatching { context.getSystemService(NotificationManager::class.java).cancel(notificationId(jobId)) }
    }

    fun notificationId(jobId: Int): Int = 50_000 + (jobId % 10_000)

    fun isPending(context: Context, jobId: Int): Boolean =
        runCatching {
            (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler)
                .allPendingJobs.any { it.id == jobId }
        }.getOrDefault(false)

    fun writeStatus(context: Context, jobId: Int, state: String, transferredBytes: Long, reason: String?, stopReason: Int?): Boolean {
        val key = PREFIX + jobId + "."
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key + "state", state.take(40))
            .putLong(key + "bytes", transferredBytes.coerceAtLeast(0L))
            .putString(key + "reason", reason?.take(180))
            .putInt(key + "stop_reason", stopReason ?: Int.MIN_VALUE)
            .putLong(key + "updated", System.currentTimeMillis())
        // Progress is frequent and remains asynchronous. Stop/terminal records are small and
        // synchronously committed so onStopJob() does not return before the reason is flushed.
        val mustFlush = stopReason != null || state in setOf("interrompu", "annulation demandée", "annulé")
        return if (mustFlush) editor.commit() else { editor.apply(); true }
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

    private fun safeMessage(error: Throwable): String = (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
}
