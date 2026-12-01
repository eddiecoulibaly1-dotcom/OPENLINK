package com.openlinkrf.mobile

/**
 * Pure policy for choosing Android's transfer scheduler.
 * This does not schedule work; Android integration must still request constraints and notify users.
 */
enum class TransferSchedulerRoute { WORK_MANAGER, USER_INITIATED_DATA_TRANSFER, DEFER }

data class TransferSchedulerInput(
    val apiLevel: Int,
    val userInitiated: Boolean,
    val appVisibleAtScheduling: Boolean,
    val longRunning: Boolean,
    val estimatedBytes: Long?,
    val internetValidated: Boolean,
    val metered: Boolean,
    val wifiOnly: Boolean,
    val allowMetered: Boolean,
    val dataSaverEnabled: Boolean,
    val roaming: Boolean,
    val allowWorkManagerFallback: Boolean = true
)

data class TransferSchedulerDecision(
    val route: TransferSchedulerRoute,
    val reason: String,
    val notificationRequired: Boolean,
    val estimateRequired: Boolean,
    val systemQuotaRisk: Boolean = false
)

object TransferSchedulerPolicy {
    fun decide(input: TransferSchedulerInput): TransferSchedulerDecision {
        fun defer(reason: String) = TransferSchedulerDecision(
            TransferSchedulerRoute.DEFER, reason, notificationRequired = false, estimateRequired = false
        )
        if (input.estimatedBytes == null || input.estimatedBytes <= 0L) return defer("Estimation de transfert absente ou invalide.")
        if (!input.internetValidated) return defer("Internet non validé par Android.")
        if (input.roaming) return defer("Itinérance bloquée par la politique OPENLINK.")
        if (input.metered && input.wifiOnly) return defer("Mode Wi-Fi uniquement : réseau mesuré.")
        if (input.metered && !input.allowMetered) return defer("Réseau mesuré non autorisé.")
        if (input.metered && input.dataSaverEnabled) return defer("Économiseur de données actif sur réseau mesuré.")

        if (input.longRunning && input.userInitiated && input.appVisibleAtScheduling && input.apiLevel >= 34) {
            return TransferSchedulerDecision(
                TransferSchedulerRoute.USER_INITIATED_DATA_TRANSFER,
                "Long transfert demandé par l'utilisateur; Android 14+ et application visible au lancement.",
                notificationRequired = true,
                estimateRequired = true
            )
        }
        if (input.longRunning && !input.allowWorkManagerFallback) {
            return defer("UIDT non disponible dans ces conditions et repli WorkManager désactivé.")
        }
        return TransferSchedulerDecision(
            TransferSchedulerRoute.WORK_MANAGER,
            if (input.longRunning && input.apiLevel >= 36) "Repli WorkManager avec notification foreground; Android 16+ peut appliquer des quotas de jobs. Préférer UIDT lorsque éligible."
            else if (input.longRunning) "Repli WorkManager avec notification foreground; UIDT non applicable dans ces conditions."
            else "Transfert court et interruptible : WorkManager recommandé.",
            notificationRequired = input.longRunning,
            estimateRequired = true,
            systemQuotaRisk = input.longRunning && input.apiLevel >= 36
        )
    }
}
