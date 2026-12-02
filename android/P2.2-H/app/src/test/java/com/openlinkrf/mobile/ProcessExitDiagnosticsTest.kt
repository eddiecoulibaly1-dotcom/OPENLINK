package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessExitDiagnosticsTest {
    @Test
    fun historyIsApiGatedSortedAndBounded() {
        val records = (1L..8L).map { ProcessExitRecord(it, 4, 0, null) }
        assertTrue(ProcessExitDiagnostics.normalize(29, records).isEmpty())
        val result = ProcessExitDiagnostics.normalize(30, records)
        assertEquals(5, result.size)
        assertEquals(8L, result.first().timestampMillis)
        assertEquals(4L, result.last().timestampMillis)
    }

    @Test
    fun invalidTimestampsAreDiscarded() {
        val records = listOf(
            ProcessExitRecord(-1L, 4, 0, null),
            ProcessExitRecord(0L, 4, 0, null),
            ProcessExitRecord(1L, 4, 0, null)
        )
        assertEquals(listOf(1L), ProcessExitDiagnostics.normalize(35, records).map { it.timestampMillis })
    }

    @Test
    fun userRequestedDoesNotClaimTaskManagerUidtStop() {
        val label = ProcessExitDiagnostics.label(35, 10, 0)
        assertTrue(label.contains("ne prouve pas"))
        assertFalse(label.contains("arrêt UIDT confirmé"))
    }

    @Test
    fun apiSpecificReasonsAreGated() {
        assertTrue(ProcessExitDiagnostics.label(32, 14, 0).contains("non reconnu"))
        assertTrue(ProcessExitDiagnostics.label(33, 14, 0).contains("Freezer"))
        assertTrue(ProcessExitDiagnostics.label(33, 15, 0).contains("non reconnu"))
        assertTrue(ProcessExitDiagnostics.label(34, 15, 0).contains("État du paquet"))
        assertTrue(ProcessExitDiagnostics.label(34, 16, 0).contains("mise à jour"))
    }

    @Test
    fun descriptionsAreSanitizedAndBounded() {
        assertEquals(
            "détail système confirmé",
            ProcessExitDiagnostics.sanitizeDescription("  détail\u0000 système\n\t confirmé  ")
        )
        assertEquals(null, ProcessExitDiagnostics.sanitizeDescription(" \u0000 "))
        assertEquals(180, ProcessExitDiagnostics.sanitizeDescription("x".repeat(240))?.length)
    }

    @Test
    fun unknownReasonCodeIsNotMisclassified() {
        assertEquals(
            "Motif Android non reconnu (code 987654)",
            ProcessExitDiagnostics.label(35, 987654, 0)
        )
    }
}
