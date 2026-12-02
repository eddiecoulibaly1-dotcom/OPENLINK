package com.openlinkrf.mobile

/**
 * Human-readable labels for JobParameters.getStopReason(). Keep this separate from
 * WorkInfo.stopReason: WorkManager has its own constants, and newer Android releases
 * can assign JobScheduler-only meanings to numeric values used by WorkManager.
 */
internal object JobSchedulerStopReasonFormatter {
    private const val API_S = 31
    private const val API_V = 36

    fun label(apiLevel: Int, reason: Int): String {
        if (apiLevel < API_S) {
            return "Motif d'arrêt JobScheduler indisponible avant Android 12 (API 31)."
        }
        return when (reason) {
            0 -> "Aucun motif JobScheduler défini"
            1 -> "Job annulé directement par OPENLINK ou JobScheduler"
            2 -> "Job interrompu pour exécuter un travail plus prioritaire"
            3 -> "Durée maximale d'exécution du job atteinte"
            4 -> "État de l'appareil : veille, économie d'énergie ou mémoire"
            5 -> "Contrainte de batterie non satisfaite"
            6 -> "Contrainte de recharge non satisfaite"
            7 -> "Contrainte de connectivité non satisfaite"
            8 -> "Contrainte d'inactivité de l'appareil non satisfaite"
            9 -> "Contrainte d'espace de stockage non satisfaite"
            10 -> "Quota JobScheduler atteint"
            11 -> "Application restreinte en arrière-plan"
            12 -> "Limite du mode veille de l'application"
            13 -> "Arrêt demandé par l'utilisateur ou une action système explicite ; cela ne prouve pas un arrêt Task Manager UIDT"
            14 -> "Android a priorisé un traitement système"
            15 -> "Estimation du prochain lancement de l'application modifiée"
            16 -> if (apiLevel >= API_V) {
                "Délai dépassé ; JobParameters probablement abandonné ou référence perdue (Android 16+)"
            } else {
                "Motif JobScheduler non reconnu pour Android API $apiLevel (code 16)"
            }
            else -> "Motif JobScheduler non reconnu (code $reason)"
        }
    }
}
