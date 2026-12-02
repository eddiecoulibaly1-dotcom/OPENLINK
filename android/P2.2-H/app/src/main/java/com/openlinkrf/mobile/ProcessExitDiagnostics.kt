package com.openlinkrf.mobile

/** A deliberately small, local-only projection of Android's historical process-exit record. */
internal data class ProcessExitRecord(
    val timestampMillis: Long,
    val reasonCode: Int,
    val status: Int,
    val description: String?
)

/**
 * Pure-JVM policy for presenting ApplicationExitInfo without reading traces or uploading telemetry.
 * Numeric reason values mirror the public ApplicationExitInfo constants available through API 35.
 */
internal object ProcessExitDiagnostics {
    const val MIN_SUPPORTED_API = 30
    const val MAX_HISTORY_RECORDS = 5
    private const val MAX_DESCRIPTION_CHARS = 180

    fun normalize(apiLevel: Int, records: List<ProcessExitRecord>): List<ProcessExitRecord> {
        if (apiLevel < MIN_SUPPORTED_API) return emptyList()
        return records.asSequence()
            .filter { it.timestampMillis > 0L }
            .sortedByDescending { it.timestampMillis }
            .take(MAX_HISTORY_RECORDS)
            .map { it.copy(description = sanitizeDescription(it.description)) }
            .toList()
    }

    fun label(apiLevel: Int, reasonCode: Int, status: Int): String = when (reasonCode) {
        0 -> "Motif de fin de processus inconnu"
        1 -> "Le processus s'est terminé de sa propre initiative"
        2 -> "Le processus a reçu un signal système (statut/code : $status ; cause précise non garantie)"
        3 -> "Arrêt par le système sous pression mémoire (Low Memory Killer)"
        4 -> "Crash de l'application (exception Java/Kotlin)"
        5 -> "Crash natif de l'application"
        6 -> "Application non réactive (ANR)"
        7 -> "Échec d'initialisation du processus"
        8 -> "Arrêt après modification d'une permission d'exécution"
        9 -> "Arrêt pour consommation excessive de ressources"
        10 -> "Arrêt demandé par l'utilisateur (par exemple force-stop ou retrait des applications récentes ; cela ne prouve pas un arrêt UIDT depuis Task Manager)"
        11 -> "Profil utilisateur Android arrêté (appareil multi-utilisateur)"
        12 -> "Une dépendance du processus a été arrêtée"
        13 -> "Arrêt système pour un autre motif"
        14 -> if (apiLevel >= 33) "Processus arrêté par App Freezer" else unknown(reasonCode)
        15 -> if (apiLevel >= 34) "État du paquet ou d'un composant modifié" else unknown(reasonCode)
        16 -> if (apiLevel >= 34) "Application arrêtée lors d'une mise à jour" else unknown(reasonCode)
        else -> unknown(reasonCode)
    }

    fun sanitizeDescription(value: String?): String? {
        val sanitized = value
            ?.filter { it == '\n' || it == '\t' || !it.isISOControl() }
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(MAX_DESCRIPTION_CHARS)
        return sanitized?.takeIf { it.isNotBlank() }
    }

    private fun unknown(code: Int) = "Motif Android non reconnu (code $code)"
}
