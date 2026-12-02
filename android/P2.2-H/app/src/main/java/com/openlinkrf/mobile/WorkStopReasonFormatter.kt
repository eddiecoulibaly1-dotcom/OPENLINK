package com.openlinkrf.mobile

import androidx.work.WorkInfo

/** Human-readable, conservative labels for stop reasons persisted by WorkManager/JobScheduler. */
internal object WorkStopReasonFormatter {
    fun label(reason: Int): String = when (reason) {
        WorkInfo.STOP_REASON_NOT_STOPPED -> "Aucun arrêt enregistré"
        WorkInfo.STOP_REASON_CANCELLED_BY_APP -> "Annulation demandée par OPENLINK ou WorkManager"
        WorkInfo.STOP_REASON_PREEMPT -> "Interrompu pour exécuter un travail plus prioritaire"
        WorkInfo.STOP_REASON_TIMEOUT -> "Durée maximale d'exécution du Worker atteinte"
        WorkInfo.STOP_REASON_DEVICE_STATE -> "État de l'appareil : économie d'énergie, veille ou mémoire"
        WorkInfo.STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW -> "Contrainte de batterie non satisfaite"
        WorkInfo.STOP_REASON_CONSTRAINT_CHARGING -> "Contrainte de recharge non satisfaite"
        WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY -> "Contrainte de connectivité non satisfaite"
        WorkInfo.STOP_REASON_CONSTRAINT_DEVICE_IDLE -> "Contrainte d'inactivité de l'appareil non satisfaite"
        WorkInfo.STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW -> "Espace de stockage insuffisant"
        WorkInfo.STOP_REASON_QUOTA -> "Quota d'exécution Android atteint"
        WorkInfo.STOP_REASON_BACKGROUND_RESTRICTION -> "Application restreinte en arrière-plan"
        WorkInfo.STOP_REASON_APP_STANDBY -> "Limite du mode veille de l'application"
        WorkInfo.STOP_REASON_USER -> "Arrêt demandé par l'utilisateur ou par une action système explicite"
        WorkInfo.STOP_REASON_SYSTEM_PROCESSING -> "Android a priorisé un traitement système"
        WorkInfo.STOP_REASON_ESTIMATED_APP_LAUNCH_TIME_CHANGED -> "Estimation du prochain lancement de l'application modifiée"
        WorkInfo.STOP_REASON_FOREGROUND_SERVICE_TIMEOUT -> "Durée maximale du service de premier plan atteinte"
        WorkInfo.STOP_REASON_UNKNOWN -> "Motif inconnu : arrêt brutal, incident système ou batterie épuisée possibles"
        else -> "Motif Android non reconnu (code " + reason + ")"
    }
}
