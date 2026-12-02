package com.openlinkrf.mobile

/** Human-readable labels for JobScheduler.getPendingJobReason(). */
internal object JobSchedulerPendingReasonFormatter {
    private const val API_U = 34
    private const val API_V = 36

    fun label(apiLevel: Int, reason: Int): String {
        if (apiLevel < API_U) {
            return "Diagnostic des motifs d'attente JobScheduler indisponible avant Android 14 (API 34)."
        }
        return when (reason) {
            0 -> "Aucune raison précise communiquée par JobScheduler"
            1 -> "État de l'application empêchant l'exécution (par exemple service désactivé)"
            2 -> "Mode de veille de l'application différant le job"
            3 -> "Restriction d'exécution en arrière-plan"
            4 -> "Contrainte de batterie non faible non satisfaite"
            5 -> "Contrainte de recharge non satisfaite"
            6 -> "Contrainte de connectivité non satisfaite"
            7 -> "Déclencheur de contenu pas encore satisfait"
            8 -> "Contrainte d'inactivité de l'appareil non satisfaite"
            9 -> "Délai minimal avant exécution non écoulé"
            10 -> "Prélecture différée selon l'estimation de lancement de l'application"
            11 -> "Contrainte d'espace de stockage non faible non satisfaite"
            12 -> "État de l'appareil (veille, batterie, mémoire ou thermique) différant le job"
            13 -> "JobScheduler reporte ce job vers une fenêtre jugée plus optimale"
            14 -> "Quota d'exécution JobScheduler atteint"
            15 -> "Action utilisateur prise en compte (par exemple force-stop) ; cela ne prouve pas un arrêt Task Manager UIDT"
            16 -> if (apiLevel >= API_V) {
                "Échéance de démarrage du job non encore atteinte (Android 16+)"
            } else {
                "Motif d'attente JobScheduler non reconnu pour Android API $apiLevel (code 16)"
            }
            -1 -> "Job actuellement en cours d'exécution"
            -2 -> "Identifiant de job introuvable dans JobScheduler"
            else -> "Motif d'attente JobScheduler non reconnu (code $reason)"
        }
    }
}
