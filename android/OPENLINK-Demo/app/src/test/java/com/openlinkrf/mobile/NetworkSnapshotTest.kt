package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSnapshotTest {
    @Test
    fun bandwidthEstimateValuesAreNormalizedToPositiveOrUnknown() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            wifi = true,
            estimatedDownstreamKbps = 2_500,
            estimatedUpstreamKbps = -1
        )
        assertEquals(2_500, snapshot.estimatedDownstreamKbps)
        assertEquals(null, snapshot.estimatedUpstreamKbps)
    }

    @Test
    fun offlineNetworkHasNoCapabilities() {
        val snapshot = NetworkSnapshot.from(hasNetwork = false)
        assertEquals(NetworkTransport.NONE, snapshot.transport)
        assertFalse(snapshot.validated)
        assertFalse(snapshot.hasInternetCapability)
        assertEquals(RoamingState.NOT_APPLICABLE, snapshot.roaming)
    }

    @Test
    fun validatedUnmeteredWifiIsRecognized() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            wifi = true,
            hasInternetCapability = true,
            validated = true,
            notMetered = true
        )
        assertEquals(NetworkTransport.WIFI, snapshot.transport)
        assertTrue(snapshot.validated)
        assertFalse(snapshot.meteredOrUnknown)
    }

    @Test
    fun cellularWithoutNotRoamingCapabilityIsNotAssumedSafe() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            cellular = true,
            hasInternetCapability = true,
            validated = true,
            notMetered = false,
            notRoaming = false
        )
        assertEquals(RoamingState.ROAMING_OR_UNKNOWN, snapshot.roaming)
        assertTrue(snapshot.meteredOrUnknown)
    }

    @Test
    fun confirmedNotRoamingCellularIsRecognized() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            cellular = true,
            notRoaming = true
        )
        assertEquals(RoamingState.NOT_ROAMING, snapshot.roaming)
    }

    @Test
    fun roamingDoesNotApplyToWifi() {
        val snapshot = NetworkSnapshot.from(
            hasNetwork = true,
            wifi = true,
            notRoaming = false
        )
        assertEquals(RoamingState.NOT_APPLICABLE, snapshot.roaming)
    }
}
