package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRecoveryAdvisorTest {
    private val url = "https://downloads.example.test/file.bin"
    private val resume = StoredResumeState(url, "https://cdn.example.test/file.bin", "\"strong-v1\"", 100L, 40L)

    private fun input(
        state: StoredResumeState? = resume,
        known: Boolean = true,
        active: Boolean = false,
        network: Boolean = true,
        budget: Boolean = true,
        destination: Boolean = true,
        cancelled: Boolean = false,
        exit: ProcessExitRecord? = null
    ) = DownloadRecoveryInput(state, url, 100L, known, active, network, budget, destination, cancelled, exit, 35)

    @Test fun validPartialOffersOnlyConfirmedManualResume() {
        val decision = DownloadRecoveryAdvisor.decide(input())
        assertEquals(DownloadRecoveryAction.OFFER_MANUAL_RESUME, decision.action)
        assertTrue(decision.manualResumeRequiresConfirmation)
    }

    @Test fun unknownOrActiveSchedulerStateNeverOffersResume() {
        assertEquals(DownloadRecoveryAction.TRANSFER_STATE_UNKNOWN, DownloadRecoveryAdvisor.decide(input(known = false)).action)
        assertEquals(DownloadRecoveryAction.TRANSFER_ALREADY_ACTIVE, DownloadRecoveryAdvisor.decide(input(active = true)).action)
    }

    @Test fun missingOrMismatchedPartialIsRejected() {
        assertEquals(DownloadRecoveryAction.NO_SAFE_PARTIAL, DownloadRecoveryAdvisor.decide(input(state = null)).action)
        assertFalse(DownloadRecoveryAdvisor.hasValidResume(resume.copy(sourceUrl = "https://other.example/file"), url, 100L))
    }

    @Test fun weakEtagAndHttpDowngradeAreRejected() {
        assertFalse(DownloadRecoveryAdvisor.hasValidResume(resume.copy(strongEtag = "W/\"weak\""), url, 100L))
        assertFalse(DownloadRecoveryAdvisor.hasValidResume(resume.copy(effectiveUrl = "http://cdn.example/file"), url, 100L))
    }

    @Test fun partialAndTotalMustFitUserCap() {
        assertFalse(DownloadRecoveryAdvisor.hasValidResume(resume.copy(totalBytes = 101L), url, 100L))
        assertFalse(DownloadRecoveryAdvisor.hasValidResume(resume.copy(partialBytes = 0L), url, 100L))
    }

    @Test fun networkBudgetAndDestinationAreRechecked() {
        assertEquals(DownloadRecoveryAction.WAIT_FOR_VALIDATED_NETWORK, DownloadRecoveryAdvisor.decide(input(network = false)).action)
        assertEquals(DownloadRecoveryAction.WAIT_FOR_DAILY_BUDGET, DownloadRecoveryAdvisor.decide(input(budget = false)).action)
        assertEquals(DownloadRecoveryAction.DESTINATION_BUSY, DownloadRecoveryAdvisor.decide(input(destination = false)).action)
    }

    @Test fun explicitCancellationStillRequiresFreshManualConfirmation() {
        val decision = DownloadRecoveryAdvisor.decide(input(cancelled = true))
        assertEquals(DownloadRecoveryAction.OFFER_MANUAL_RESUME, decision.action)
        assertTrue(decision.previousUserCancellation)
        assertTrue(decision.manualResumeRequiresConfirmation)
        assertTrue(decision.message.contains("aucune reprise automatique"))
    }

    @Test fun ambiguousProcessExitIsNotTreatedAsTransferCancellation() {
        val decision = DownloadRecoveryAdvisor.decide(input(exit = ProcessExitRecord(1L, 10, 0, "user requested")))
        assertEquals(DownloadRecoveryAction.OFFER_MANUAL_RESUME, decision.action)
        assertFalse(decision.previousUserCancellation)
        assertTrue(decision.diagnosticContext.orEmpty().contains("sans lien causal"))
    }
}
