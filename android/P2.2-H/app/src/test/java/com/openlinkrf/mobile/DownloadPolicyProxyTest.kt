package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadPolicyProxyTest {
    @Test fun configuredNetworkProxyFailsClosedBeforeDirectTransport() {
        val result = DownloadPolicy.evaluate(
            DownloadPolicyInput(
                networkConnected = true,
                internetValidated = true,
                metered = false,
                expectedBytes = 1024L,
                proxyConfigured = true
            )
        )
        assertEquals(TransferDecision.REJECT, result.decision)
        assertTrue(result.reason.contains("Proxy"))
        assertTrue(result.reason.contains("aucun contournement"))
    }
}
