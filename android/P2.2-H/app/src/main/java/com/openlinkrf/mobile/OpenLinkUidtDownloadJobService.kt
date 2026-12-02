package com.openlinkrf.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicBoolean

/** Real Android 14+ UIDT execution path for explicitly confirmed OPENLINK downloads. */
class OpenLinkUidtDownloadJobService : JobService() {
    private data class ActiveJob(val params: JobParameters, val cancelled: AtomicBoolean = AtomicBoolean(false), var future: Future<*>? = null)
    private val activeJobs = ConcurrentHashMap<Int, ActiveJob>()
    private val executor: ExecutorService = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        if (Build.VERSION.SDK_INT < 34) return false
        val notificationsEnabled = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        val jobNetwork = params.network
        when (UidtJobStartPolicy.decide(notificationsEnabled, jobNetwork != null)) {
            UidtJobStartDecision.NOTIFICATIONS_DISABLED -> {
                UidtDownloadScheduler.writeStatus(this, params.jobId, "différé", 0L, "Notifications désactivées avant le démarrage UIDT.", null)
                return false
            }
            UidtJobStartDecision.NETWORK_UNAVAILABLE -> {
                UidtDownloadScheduler.writeStatus(this, params.jobId, "différé", 0L, "JobScheduler n'a fourni aucun Network pour ce transfert; aucun réseau par défaut n'est substitué.", null)
                return false
            }
            UidtJobStartDecision.START -> Unit
        }
        val boundNetwork = jobNetwork ?: return false

        val extras = params.extras
        val url = extras.getString(UidtDownloadScheduler.EXTRA_URL)?.takeIf { it.isNotBlank() && it.length <= 4096 }
        if (url == null) {
            UidtDownloadScheduler.writeStatus(this, params.jobId, "échec", 0L, "URL UIDT absente ou invalide.", null)
            return false
        }
        val maximumBytes = extras.getLong(UidtDownloadScheduler.EXTRA_MAXIMUM_BYTES, -1L)
        val allowMetered = extras.getBoolean(UidtDownloadScheduler.EXTRA_ALLOW_METERED, false)
        if (maximumBytes !in 1..OpenLinkDownloadScheduler.MAX_BYTES) {
            UidtDownloadScheduler.writeStatus(this, params.jobId, "échec", 0L, "Plafond de transfert UIDT invalide.", null)
            return false
        }

        val active = ActiveJob(params)
        activeJobs.put(params.jobId, active)?.let { it.cancelled.set(true); it.future?.cancel(true) }
        createNotificationChannel()
        val notificationId = UidtDownloadScheduler.notificationId(params.jobId)
        setNotification(params, notificationId, buildNotification(params.jobId, "Préparation du téléchargement…"), JOB_END_NOTIFICATION_POLICY_REMOVE)
        val previousBytes = UidtDownloadScheduler.readStatus(this, params.jobId)?.transferredBytes ?: 0L
        UidtDownloadScheduler.writeStatus(this, params.jobId, "en cours", previousBytes, null, null)

        active.future = executor.submit {
            val outcome = runCatching {
                UidtDownloadRunner(applicationContext).execute(
                    jobId = params.jobId, url = url, maximumBytes = maximumBytes, allowMetered = allowMetered, network = boundNetwork,
                    shouldStop = { active.cancelled.get() || Thread.currentThread().isInterrupted },
                    onProgress = { received ->
                        val cumulative = previousBytes + received
                        mainHandler.post {
                            if (activeJobs[params.jobId] === active && !active.cancelled.get()) {
                                UidtDownloadScheduler.writeStatus(this, params.jobId, "en cours", cumulative, null, null)
                                if (Build.VERSION.SDK_INT >= 34) {
                                    updateTransferredNetworkBytes(params, cumulative, 0L)
                                    setNotification(params, notificationId, buildNotification(params.jobId, "Données transférées : ${formatBytes(cumulative)}"), JOB_END_NOTIFICATION_POLICY_REMOVE)
                                }
                            }
                        }
                    })
            }.getOrElse {
                UidtDownloadOutcome("à reprendre", "Erreur interne : ${(it.message ?: it.javaClass.simpleName).take(120)}", true)
            }
            mainHandler.post {
                if (activeJobs.remove(params.jobId, active)) {
                    val cumulative = previousBytes + outcome.networkBytes
                    UidtDownloadScheduler.writeStatus(this, params.jobId, outcome.state, cumulative, outcome.message, null)
                    if (Build.VERSION.SDK_INT >= 34) {
                        setNotification(params, notificationId, buildNotification(params.jobId, outcome.message.take(120), ongoing = false),
                            if (outcome.retryable) JOB_END_NOTIFICATION_POLICY_REMOVE else JOB_END_NOTIFICATION_POLICY_DETACH)
                    }
                    jobFinished(params, outcome.retryable)
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        val active = activeJobs.remove(params.jobId)
        active?.cancelled?.set(true)
        active?.future?.cancel(true)
        val reason = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) params.stopReason else -1
        val previous = UidtDownloadScheduler.readStatus(this, params.jobId)
        val bytes = previous?.transferredBytes ?: 0L
        if (previous?.state == "annulation demandée" || previous?.state == "annulé") {
            UidtDownloadScheduler.writeStatus(this, params.jobId, "annulé", bytes,
                "Arrêt demandé par l'utilisateur; état partiel sûr conservé pour une reprise manuelle.", reason)
            return false
        }
        UidtDownloadScheduler.writeStatus(this, params.jobId, "interrompu", bytes,
            "Arrêt système; état de reprise conservé si le serveur a fourni un ETag fort.", reason)
        // System stops can be retried. A Task Manager user stop may kill the process without this callback.
        return true
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Téléchargements OPENLINK", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Progression des transferts explicitement demandés dans OPENLINK." })
        }
    }

    private fun buildNotification(jobId: Int, message: String, ongoing: Boolean = true): Notification {
        val intent = Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP) }
        val pendingIntent = PendingIntent.getActivity(this, jobId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopIntent = Intent(this, OpenLinkUidtStopReceiver::class.java)
            .putExtra(UidtDownloadScheduler.EXTRA_JOB_ID, jobId)
        val stopPendingIntent = PendingIntent.getBroadcast(
            this, jobId + 1_000_000, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("OPENLINK — transfert demandé")
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
        if (ongoing) builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Arrêter", stopPendingIntent)
        return builder.build()
    }
    private fun formatBytes(value: Long): String = when {
        value >= 1024L * 1024L -> String.format(java.util.Locale.ROOT, "%.1f Mio", value / (1024.0 * 1024.0))
        value >= 1024L -> String.format(java.util.Locale.ROOT, "%.1f Kio", value / 1024.0)
        else -> "$value octets"
    }

    companion object { private const val CHANNEL_ID = "openlink_uidt_transfers" }
}
