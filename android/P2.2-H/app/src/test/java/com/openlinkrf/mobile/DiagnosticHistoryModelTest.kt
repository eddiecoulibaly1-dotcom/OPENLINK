package com.openlinkrf.mobile

import org.junit.Assert.* 
import org.junit.Test

class DiagnosticHistoryModelTest {
    private val now = 1_800_000_000_000L
    private val sample = DiagnosticHistoryRecord(now - 1, "INTERNET_OK", 32, 0, false, "wifi")

    @Test fun recordRoundTrips() = assertEquals(sample, DiagnosticHistoryRecord.decode(sample.encode()))
    @Test fun malformedRecordRejected() = assertNull(DiagnosticHistoryRecord.decode("invalid"))
    @Test fun retentionAndLimit() = assertEquals(50, DiagnosticHistoryPolicy.prune((0..75).map { sample.copy(timestampMs = now - it) }, now).size)
    @Test fun sevenDayExpiry() = assertEquals(1, DiagnosticHistoryPolicy.prune(listOf(sample, sample.copy(timestampMs = now - DiagnosticHistoryPolicy.RETENTION_MS - 1)), now).size)
    @Test fun exportDoesNotIncludeIdentifiers() {
        val json = DiagnosticHistoryPolicy.exportJson(listOf(sample), now)
        assertTrue(json.contains("schemaVersion"))
        assertFalse(json.contains("ssid", ignoreCase = true))
        assertFalse(json.contains("ipAddress", ignoreCase = true))
    }
}
