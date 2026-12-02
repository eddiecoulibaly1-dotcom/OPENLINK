package com.openlinkrf.mobile

/** Routing decision for a transfer explicitly confirmed by the user in a visible Activity. */
enum class TransferExecutionRoute { UIDT, WORK_MANAGER, REJECT }
data class UidtTransferEligibilityInput(
    val apiLevel: Int,
    val maximumBytes: Long,
    val userConfirmed: Boolean,
    val appVisible: Boolean,
    val notificationsEnabled: Boolean
)
data class UidtTransferEligibilityDecision(val route: TransferExecutionRoute, val reason: String)

object UidtTransferEligibilityPolicy {
    const val MIN_UIDT_BYTES = 5L * 1024 * 1024
    const val MAX_TRANSFER_BYTES = 25L * 1024 * 1024

    fun decide(input: UidtTransferEligibilityInput): UidtTransferEligibilityDecision {
        if (!input.userConfirmed) return UidtTransferEligibilityDecision(TransferExecutionRoute.REJECT, "Confirmation utilisateur absente.")
        if (input.maximumBytes !in 1..MAX_TRANSFER_BYTES) return UidtTransferEligibilityDecision(TransferExecutionRoute.REJECT, "Plafond de transfert invalide.")
        if (input.apiLevel < 34) return UidtTransferEligibilityDecision(TransferExecutionRoute.WORK_MANAGER, "Android antérieur à 14 : WorkManager.")
        if (input.maximumBytes < MIN_UIDT_BYTES) return UidtTransferEligibilityDecision(TransferExecutionRoute.WORK_MANAGER, "Transfert court : WorkManager est préférable.")
        if (!input.appVisible) return UidtTransferEligibilityDecision(TransferExecutionRoute.WORK_MANAGER, "L'application n'est pas visible au moment de la programmation UIDT.")
        if (!input.notificationsEnabled) return UidtTransferEligibilityDecision(TransferExecutionRoute.WORK_MANAGER, "Notifications désactivées : UIDT non programmé.")
        return UidtTransferEligibilityDecision(TransferExecutionRoute.UIDT, "Transfert long confirmé par l'utilisateur; Android 14+; application visible et notifications autorisées.")
    }
}
