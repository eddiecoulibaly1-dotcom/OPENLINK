package com.openlinkrf.mobile

/** Pure policy layer for OPENLINK-owned downloads/sync. It does not control other apps or the OS network selector. */
enum class TransferDecision { ALLOW_NOW, DEFER, REJECT }
enum class WorkNetworkConstraint { CONNECTED, UNMETERED }

data class DownloadPolicyInput(
    val enabled: Boolean = true,
    val networkConnected: Boolean,
    val internetValidated: Boolean,
    val metered: Boolean,
    val roaming: Boolean = false,
    val dataSaver: Boolean = false,
    val batteryLow: Boolean = false,
    val storageLow: Boolean = false,
    val wifiOnly: Boolean = true,
    val allowMetered: Boolean = false,
    val expectedBytes: Long?,
    val maxItemBytes: Long = 25L * 1024 * 1024,
    val dailyBudgetRemainingBytes: Long? = null,
    val proxyConfigured: Boolean = false
)

data class DownloadPolicyResult(
    val decision: TransferDecision,
    val reason: String,
    val networkConstraint: WorkNetworkConstraint,
    val estimateBytes: Long?,
    val cappedByItemSize: Boolean,
    val cappedByDailyBudget: Boolean
)

object DownloadPolicy {
    fun evaluate(input: DownloadPolicyInput): DownloadPolicyResult {
        val constraint = if (input.wifiOnly || !input.allowMetered) WorkNetworkConstraint.UNMETERED else WorkNetworkConstraint.CONNECTED
        fun result(decision: TransferDecision, reason: String, itemCap: Boolean = false, dailyCap: Boolean = false) =
            DownloadPolicyResult(decision, reason, constraint, input.expectedBytes, itemCap, dailyCap)

        if (!input.enabled) return result(TransferDecision.REJECT, "Téléchargements OPENLINK désactivés par l'utilisateur.")
        if (input.proxyConfigured) return result(TransferDecision.REJECT, "Proxy configuré sur le réseau retenu : transport direct refusé, aucun contournement.")
        if (input.expectedBytes == null) return result(TransferDecision.DEFER, "Taille inconnue : estimer ou confirmer la taille avant le transfert.")
        if (input.expectedBytes <= 0) return result(TransferDecision.REJECT, "Taille invalide : la limite doit être strictement positive.")
        if (input.maxItemBytes < 0) return result(TransferDecision.REJECT, "Limite par élément invalide.")
        if (input.expectedBytes > input.maxItemBytes) return result(TransferDecision.REJECT, "Taille au-delà de la limite par élément (${input.maxItemBytes} octets).", itemCap = true)
        if (input.dailyBudgetRemainingBytes != null && input.dailyBudgetRemainingBytes < 0) return result(TransferDecision.REJECT, "Budget journalier restant invalide.")
        if (input.dailyBudgetRemainingBytes != null && input.expectedBytes > input.dailyBudgetRemainingBytes) return result(TransferDecision.REJECT, "Le transfert dépasserait le budget journalier OPENLINK restant.", dailyCap = true)
        if (!input.networkConnected) return result(TransferDecision.DEFER, "Aucun réseau actif : attendre une connexion.")
        if (!input.internetValidated) return result(TransferDecision.DEFER, "Internet non validé : différer le transfert.")
        if (input.roaming) return result(TransferDecision.DEFER, "Itinérance détectée : bloquée par défaut, aucun réglage de dérogation n'est proposé.")
        if (input.metered && input.wifiOnly) return result(TransferDecision.DEFER, "Wi-Fi uniquement activé : attendre un réseau non mesuré.")
        if (input.metered && !input.allowMetered) return result(TransferDecision.DEFER, "Réseau mesuré non autorisé : attendre un accès non mesuré ou changer le réglage.")
        if (input.metered && input.dataSaver) return result(TransferDecision.DEFER, "Économiseur de données Android actif : différer sur réseau mesuré.")
        if (input.batteryLow) return result(TransferDecision.DEFER, "Batterie faible : différer le téléchargement.")
        if (input.storageLow) return result(TransferDecision.DEFER, "Stockage faible : libérer de l'espace avant le transfert.")
        val networkLabel = if (input.metered) "réseau mesuré explicitement autorisé" else "réseau non mesuré"
        return result(TransferDecision.ALLOW_NOW, "Conditions satisfaites ($networkLabel). Le worker doit encore vérifier les contraintes avant chaque segment.")
    }

    fun shouldUseConditionalRequest(etag: String?, lastModified: String?): Boolean =
        !etag.isNullOrBlank() || !lastModified.isNullOrBlank()
}

data class HttpCacheValidators(val etag: String? = null, val lastModified: String? = null) {
    fun requestHeaders(): Map<String, String> = buildMap {
        etag?.takeIf { it.isNotBlank() }?.let { put("If-None-Match", it) }
        lastModified?.takeIf { it.isNotBlank() }?.let { put("If-Modified-Since", it) }
    }
}

enum class CachedResponseAction { REUSE_CACHED, REPLACE_CACHED, NO_CACHE_AVAILABLE, FAIL }
object ConditionalCachePolicy {
    fun action(httpStatus: Int, cachedCopyExists: Boolean): CachedResponseAction = when {
        httpStatus == 304 && cachedCopyExists -> CachedResponseAction.REUSE_CACHED
        httpStatus in 200..299 -> CachedResponseAction.REPLACE_CACHED
        httpStatus == 304 && !cachedCopyExists -> CachedResponseAction.NO_CACHE_AVAILABLE
        else -> CachedResponseAction.FAIL
    }
}
