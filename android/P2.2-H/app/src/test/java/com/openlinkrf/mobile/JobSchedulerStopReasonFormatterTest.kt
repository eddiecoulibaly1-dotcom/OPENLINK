package com.openlinkrf.mobile

import org.junit.Assert.assertTrue
import org.junit.Test

class JobSchedulerStopReasonFormatterTest {
    @Test
    fun api36JobSchedulerCode16IsNotWorkManagerForegroundTimeout() {
        val api35 = JobSchedulerStopReasonFormatter.label(35, 16)
        val api36 = JobSchedulerStopReasonFormatter.label(36, 16)
        assertTrue(api35.contains("non reconnu"))
        assertTrue(api36.contains("Android 16+"))
        assertTrue(api36.contains("référence perdue"))
    }

    @Test
    fun preApi31DoesNotInterpretUnavailableStopReason() {
        assertTrue(JobSchedulerStopReasonFormatter.label(30, -1).contains("indisponible"))
    }

    @Test
    fun workManagerOnlySentinelsAreNotAcceptedAsJobSchedulerReasons() {
        assertTrue(JobSchedulerStopReasonFormatter.label(36, -128).contains("non reconnu"))
    }

    @Test
    fun userReasonDoesNotClaimTaskManagerUidtStop() {
        assertTrue(JobSchedulerStopReasonFormatter.label(36, 13).contains("ne prouve pas un arrêt Task Manager UIDT"))
    }
}
