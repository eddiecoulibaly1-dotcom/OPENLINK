package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkDiagnosticTest {
    @Test fun allExpected204MeansInternetCheckPassed() {
        assertEquals(NetworkDiagnostic.Status.INTERNET_OK,
            NetworkDiagnostic.classify(3, 3, 0, listOf(15, 24, 36), listOf(204, 204, 204), false).status)
    }
    @Test fun redirectSuggestsPortal() {
        assertEquals(NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED,
            NetworkDiagnostic.classify(3, 0, 3, emptyList(), listOf(302, 302, 302), false).status)
    }
    @Test fun non204200SuggestsPortalOrInterception() {
        assertEquals(NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED,
            NetworkDiagnostic.classify(1, 0, 1, emptyList(), listOf(200), false).status)
    }
    @Test fun androidPortalSignalOverridesProbe() {
        assertEquals(NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED,
            NetworkDiagnostic.classify(3, 2, 1, listOf(10, 12), listOf(204, 204, -1), true).status)
    }
    @Test fun partial204IsPartial() {
        assertEquals(NetworkDiagnostic.Status.PARTIAL_OR_UNEXPECTED,
            NetworkDiagnostic.classify(3, 1, 2, listOf(50), listOf(204, -1, -1), false).status)
    }
    @Test fun allFailuresMeansNotConfirmed() {
        assertEquals(NetworkDiagnostic.Status.NO_INTERNET,
            NetworkDiagnostic.classify(3, 0, 3, emptyList(), listOf(-1, -1, -1), false).status)
    }
    @Test fun noActiveNetworkIsUnavailable() {
        assertEquals(NetworkDiagnostic.Status.NETWORK_UNAVAILABLE,
            NetworkDiagnostic.classify(0, 0, 0, emptyList(), emptyList(), false, false).status)
    }
    @Test fun medianHandlesEvenSample() {
        assertEquals(30L, NetworkDiagnostic.classify(2, 2, 0, listOf(20, 40), listOf(204, 204), false).medianLatencyMs)
    }
    @Test fun noSuccessHasNoLatency() {
        assertNull(NetworkDiagnostic.classify(2, 0, 2, emptyList(), listOf(-1, 500), false).medianLatencyMs)
    }
}
