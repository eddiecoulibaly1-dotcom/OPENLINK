package com.openlinkrf.mobile

import org.junit.Assert.assertTrue
import org.junit.Test

class JobSchedulerPendingReasonFormatterTest {
    @Test
    fun api34ReasonsAreReadableAndUserReasonIsNotTaskManagerProof() {
        assertTrue(JobSchedulerPendingReasonFormatter.label(34, 6).contains("connectivité"))
        assertTrue(JobSchedulerPendingReasonFormatter.label(34, 14).contains("Quota"))
        assertTrue(JobSchedulerPendingReasonFormatter.label(34, 15).contains("ne prouve pas un arrêt Task Manager UIDT"))
    }

    @Test
    fun api36DeadlineReasonIsVersionGated() {
        assertTrue(JobSchedulerPendingReasonFormatter.label(35, 16).contains("non reconnu"))
        assertTrue(JobSchedulerPendingReasonFormatter.label(36, 16).contains("échéance", ignoreCase = true))
    }

    @Test
    fun olderApisDoNotClaimPendingReasonSupport() {
        assertTrue(JobSchedulerPendingReasonFormatter.label(33, 6).contains("indisponible"))
    }

    @Test
    fun executingAndInvalidJobSentinelsAreDistinct() {
        assertTrue(JobSchedulerPendingReasonFormatter.label(36, -1).contains("en cours"))
        assertTrue(JobSchedulerPendingReasonFormatter.label(36, -2).contains("introuvable"))
    }

    @Test
    fun workManagerSentinelsAndUnknownCodesStayUnknown() {
        assertTrue(JobSchedulerPendingReasonFormatter.label(36, -128).contains("non reconnu"))
        assertTrue(JobSchedulerPendingReasonFormatter.label(36, 987654).contains("987654"))
    }
}
