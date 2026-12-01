package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpsConnectivityProbeTest {
    @Test
    fun noContentResponseMeansTestEndpointReachable() {
        val result = HttpsConnectivityProbe.classify(204)
        assertEquals(HttpsProbeStatus.REACHABLE, result.status)
        assertTrue(result.message.contains("joignable"))
    }

    @Test
    fun redirectIsReportedAsPortalOrFilterSuspect() {
        val result = HttpsConnectivityProbe.classify(302)
        assertEquals(HttpsProbeStatus.REDIRECT_OR_CAPTIVE_PORTAL, result.status)
        assertTrue(result.message.contains("portail captif"))
    }

    @Test
    fun unexpectedSuccessResponseIsNotClaimedAsValidation() {
        val result = HttpsConnectivityProbe.classify(200)
        assertEquals(HttpsProbeStatus.UNEXPECTED_HTTP, result.status)
        assertTrue(result.message.contains("inattendue"))
    }

    @Test
    fun serverErrorIsReportedAsUnexpectedResponse() {
        val result = HttpsConnectivityProbe.classify(503)
        assertEquals(HttpsProbeStatus.UNEXPECTED_HTTP, result.status)
        assertEquals(503, result.httpCode)
    }

    @Test
    fun testUsesFixedHttpsEndpointOnly() {
        assertTrue(HttpsConnectivityProbe.ENDPOINT.startsWith("https://"))
        assertTrue(HttpsConnectivityProbe.ENDPOINT.contains("connectivitycheck.gstatic.com"))
    }
}
