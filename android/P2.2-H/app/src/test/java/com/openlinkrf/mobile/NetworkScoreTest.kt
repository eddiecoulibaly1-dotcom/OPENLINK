package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkScoreTest {
    @Test fun noValidatedInternetNeverClaimsFavorable() {
        val result = NetworkScore.evaluate(false, true, true, 50_000, 10_000)
        assertEquals("Internet non validé", result.label)
        assertTrue(result.score in 0..100)
    }

    @Test fun validatedUnmeteredWifiScoresHigh() {
        val result = NetworkScore.evaluate(true, true, true, 50_000, 10_000)
        assertEquals(100, result.score)
        assertEquals("Très favorable", result.label)
    }

    @Test fun meteredMobileIsNotScoredAsUnmetered() {
        val result = NetworkScore.evaluate(true, false, false, 5_000, 1_000)
        assertTrue(result.score < 80)
        assertTrue(result.advice.contains("mesuré"))
    }
}
