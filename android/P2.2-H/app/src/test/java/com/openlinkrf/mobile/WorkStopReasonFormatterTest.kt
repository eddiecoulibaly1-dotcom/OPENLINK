package com.openlinkrf.mobile

import androidx.work.WorkInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkStopReasonFormatterTest {
    @Test
    fun labelsEveryPublishedWorkManagerStopReason() {
        val cases = listOf(
            WorkInfo.STOP_REASON_NOT_STOPPED to "Aucun arrêt enregistré",
            WorkInfo.STOP_REASON_CANCELLED_BY_APP to "Annulation demandée par OPENLINK ou WorkManager",
            WorkInfo.STOP_REASON_PREEMPT to "Interrompu pour exécuter un travail plus prioritaire",
            WorkInfo.STOP_REASON_TIMEOUT to "Durée maximale d'exécution du Worker atteinte",
            WorkInfo.STOP_REASON_DEVICE_STATE to "État de l'appareil : économie d'énergie, veille ou mémoire",
            WorkInfo.STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW to "Contrainte de batterie non satisfaite",
            WorkInfo.STOP_REASON_CONSTRAINT_CHARGING to "Contrainte de recharge non satisfaite",
            WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY to "Contrainte de connectivité non satisfaite",
            WorkInfo.STOP_REASON_CONSTRAINT_DEVICE_IDLE to "Contrainte d'inactivité de l'appareil non satisfaite",
            WorkInfo.STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW to "Espace de stockage insuffisant",
            WorkInfo.STOP_REASON_QUOTA to "Quota d'exécution Android atteint",
            WorkInfo.STOP_REASON_BACKGROUND_RESTRICTION to "Application restreinte en arrière-plan",
            WorkInfo.STOP_REASON_APP_STANDBY to "Limite du mode veille de l'application",
            WorkInfo.STOP_REASON_USER to "Arrêt demandé par l'utilisateur ou par une action système explicite",
            WorkInfo.STOP_REASON_SYSTEM_PROCESSING to "Android a priorisé un traitement système",
            WorkInfo.STOP_REASON_ESTIMATED_APP_LAUNCH_TIME_CHANGED to "Estimation du prochain lancement de l'application modifiée",
            WorkInfo.STOP_REASON_FOREGROUND_SERVICE_TIMEOUT to "Durée maximale du service de premier plan atteinte",
            WorkInfo.STOP_REASON_UNKNOWN to "Motif inconnu : arrêt brutal, incident système ou batterie épuisée possibles"
        )
        cases.forEach { (code, expected) ->
            assertEquals("stop reason " + code, expected, WorkStopReasonFormatter.label(code))
        }
    }

    @Test
    fun preservesUnknownNumericCodes() {
        assertEquals(
            "Motif Android non reconnu (code 987654)",
            WorkStopReasonFormatter.label(987654)
        )
    }
}
