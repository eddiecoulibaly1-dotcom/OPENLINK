package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultNetworkCallbackStateTest {
    @Test
    fun initialStateHasNoKnownDefaultNetwork() {
        assertEquals(
            DefaultNetworkCallbackState(false, false),
            DefaultNetworkCallbackState.INITIAL
        )
    }

    @Test
    fun availableWaitsForCapabilitiesCallback() {
        val state = DefaultNetworkCallbackState.INITIAL.onAvailable()
        assertTrue(state.hasDefaultNetwork)
        assertTrue(state.awaitingCapabilities)
    }

    @Test
    fun capabilitiesCallbackCompletesPendingSnapshot() {
        val state = DefaultNetworkCallbackState.INITIAL
            .onAvailable()
            .onCapabilitiesChanged()
        assertTrue(state.hasDefaultNetwork)
        assertFalse(state.awaitingCapabilities)
    }

    @Test
    fun lostClearsDefaultNetworkState() {
        val state = DefaultNetworkCallbackState.INITIAL
            .onAvailable()
            .onCapabilitiesChanged()
            .onLost()
        assertFalse(state.hasDefaultNetwork)
        assertFalse(state.awaitingCapabilities)
    }

    @Test
    fun replacementNetworkWaitsForItsOwnCapabilities() {
        val state = DefaultNetworkCallbackState.INITIAL
            .onAvailable()
            .onCapabilitiesChanged()
            .onLost()
            .onAvailable()
        assertTrue(state.hasDefaultNetwork)
        assertTrue(state.awaitingCapabilities)
    }
}
