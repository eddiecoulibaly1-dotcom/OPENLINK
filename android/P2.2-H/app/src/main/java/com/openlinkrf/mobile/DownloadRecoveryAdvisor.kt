package com.openlinkrf.mobile

import java.net.URI

internal enum class DownloadRecoveryAction {
    TRANSFER_STATE_UNKNOWN,
    TRANSFER_ALREADY_ACTIVE,
    NO_SAFE_PARTIAL,
    WAIT_FOR_VALIDATED_NETWORK,
    WAIT_FOR_DAILY_BUDGET,
    DESTINATION_BUSY,
    OFFER_MANUAL_RESUME
}

internal data class DownloadRecoveryInput(
    val resumeState: StoredResumeState?,
    val requestedUrl: String,
    val maximumBytes: Long,
    val transferStateKnown: Boolean,
    val transferAlreadyActive: Boolean,
    val validatedNetworkAvailable: Boolean,
    val budgetAvailable: Boolean,
    val destinationAvailable: Boolean,
    val explicitlyCancelled: Boolean,
    val processExit: ProcessExitRecord?,
    val apiLevel: Int
)

internal data class DownloadRecoveryDecision(
    val action: DownloadRecoveryAction,
    val message: String,
    val manualResumeRequiresConfirmation: Boolean,
    val previousUserCancellation: Boolean,
    val diagnosticContext: String?
)

/**
 * Conservative, local-only recovery policy. It never schedules work: a valid partial is only
 * offered for a second, explicit user confirmation. ApplicationExitInfo is contextual evidence
 * about the app process, not proof that a particular transfer failed or was cancelled.
 */
internal object DownloadRecoveryAdvisor {
    fun decide(input: DownloadRecoveryInput): DownloadRecoveryDecision {
        val diagnostic = input.processExit?.let { record ->
            "Dernier arrêt connu du processus (contexte général, sans lien causal établi avec ce transfert) : " +
                ProcessExitDiagnostics.label(input.apiLevel, record.reasonCode, record.status) + "."
        }

        if (!input.transferStateKnown) {
            return decision(
                DownloadRecoveryAction.TRANSFER_STATE_UNKNOWN,
                "Impossible de vérifier tous les travaux OPENLINK actifs. Aucune reprise n'est proposée pour éviter un doublon.",
                input, diagnostic
            )
        }
        if (input.transferAlreadyActive) {
            return decision(
                DownloadRecoveryAction.TRANSFER_ALREADY_ACTIVE,
                "Un transfert OPENLINK pour cette URL est déjà en attente ou en cours. Aucun doublon ne sera créé.",
                input, diagnostic
            )
        }
        if (!hasValidResume(input.resumeState, input.requestedUrl, input.maximumBytes)) {
            return decision(
                DownloadRecoveryAction.NO_SAFE_PARTIAL,
                "Aucun fichier partiel sûr et vérifiable n'est disponible pour cette URL et ce plafond. Confirme un nouveau téléchargement séparément si nécessaire.",
                input, diagnostic
            )
        }
        if (!input.validatedNetworkAvailable) {
            return decision(
                DownloadRecoveryAction.WAIT_FOR_VALIDATED_NETWORK,
                "Le réseau par défaut n'est pas validé par Android. Connecte-toi à un réseau autorisé puis relance la vérification.",
                input, diagnostic
            )
        }
        if (!input.budgetAvailable) {
            return decision(
                DownloadRecoveryAction.WAIT_FOR_DAILY_BUDGET,
                "Le budget data disponible ne couvre pas cette reprise. Aucun transfert n'est lancé.",
                input, diagnostic
            )
        }
        if (!input.destinationAvailable) {
            return decision(
                DownloadRecoveryAction.DESTINATION_BUSY,
                "La destination est utilisée ou ne peut pas être verrouillée en toute sécurité. Réessaie après la libération du verrou.",
                input, diagnostic
            )
        }

        val state = input.resumeState!!
        val cancellationNote = if (input.explicitlyCancelled) {
            " Un arrêt volontaire antérieur est enregistré : aucune reprise automatique n'est autorisée. Cette reprise nécessite ta confirmation explicite."
        } else ""
        return decision(
            DownloadRecoveryAction.OFFER_MANUAL_RESUME,
            "Reprise manuelle possible : " + state.partialBytes + " octets partiels validés sur " +
                state.totalBytes + ", avec ETag fort. Le moteur revérifiera la réponse HTTP 206 et le même ETag avant de continuer." +
                cancellationNote,
            input,
            diagnostic,
            requiresConfirmation = true
        )
    }

    fun hasValidResume(state: StoredResumeState?, requestedUrl: String, maximumBytes: Long): Boolean {
        if (state == null || maximumBytes !in 1L..DailyDownloadBudgetModel.MAX_RESERVATION_BYTES) return false
        if (!isSafeHttpsUrl(requestedUrl) || state.sourceUrl != requestedUrl) return false
        if (!isSafeHttpsUrl(state.effectiveUrl)) return false
        if (!ResumeValidator.isStrongEtag(state.strongEtag)) return false
        if (state.partialBytes <= 0L || state.totalBytes <= state.partialBytes) return false
        if (state.totalBytes > maximumBytes || state.partialBytes >= maximumBytes) return false
        return true
    }

    private fun isSafeHttpsUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            uri.fragment == null
    }.getOrDefault(false)

    private fun decision(
        action: DownloadRecoveryAction,
        message: String,
        input: DownloadRecoveryInput,
        diagnostic: String?,
        requiresConfirmation: Boolean = false
    ) = DownloadRecoveryDecision(
        action = action,
        message = message,
        manualResumeRequiresConfirmation = requiresConfirmation,
        previousUserCancellation = input.explicitlyCancelled,
        diagnosticContext = diagnostic
    )
}
