package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BandwidthEstimateFormatterTest {
    @Test
    fun convertsKilobitsToMegabitsWithDecimal() {
        assertEquals("1.5 Mbit/s", BandwidthEstimateFormatter.formatKbps(1_500))
    }

    @Test
    fun retainsKilobitUnitForSmallEstimate() {
        assertEquals("512 kbit/s", BandwidthEstimateFormatter.formatKbps(512))
    }

    @Test
    fun zeroAndNegativeValuesAreUnavailable() {
        assertEquals(null, BandwidthEstimateFormatter.formatKbps(0))
        assertEquals(null, BandwidthEstimateFormatter.formatKbps(-20))
    }

    @Test
    fun summaryExplainsFirstHopEstimateIsNotAnInternetSpeedTest() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            wifi = true,
            estimatedDownstreamKbps = 1_500,
            estimatedUpstreamKbps = 512
        )
        val summary = BandwidthEstimateFormatter.summary(snapshot)
        assertTrue(summary.contains("1.5 Mbit/s"))
        assertTrue(summary.contains("512 kbit/s"))
        assertTrue(summary.contains("premier saut"))
        assertTrue(summary.contains("pas des mesures de débit Internet"))
    }

    @Test
    fun unknownEstimatesAreNotInvented() {
        val snapshot = NetworkSnapshot.from(hasNetwork = true, wifi = true)
        assertEquals(
            "Estimations de bande passante Android : indisponibles.",
            BandwidthEstimateFormatter.summary(snapshot)
        )
    }

    @Test
    fun offlineSnapshotHasNoBandwidthEstimates() {
        val snapshot = NetworkSnapshot.from(hasNetwork = false)
        assertEquals(null, snapshot.estimatedDownstreamKbps)
        assertEquals(null, snapshot.estimatedUpstreamKbps)
    }
}
