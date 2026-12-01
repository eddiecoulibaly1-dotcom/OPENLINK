package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class CallConnectivityAdvisorTest {
    @Test fun appToAppWithValidatedInternetIsVoip() {
        assertEquals(CallConnectivityAdvisor.Path.APP_TO_APP_VOIP,
            CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.VALIDATED,
                CallConnectivityAdvisor.Destination.SAME_APP_USER).path)
    }
    @Test fun appToAppWithoutInternetHasNoCallPath() {
        assertEquals(CallConnectivityAdvisor.Path.NO_PATH,
            CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.NONE,
                CallConnectivityAdvisor.Destination.SAME_APP_USER).path)
    }
    @Test fun ordinaryNumberWithoutCarrierVoiceRequiresOperatorService() {
        assertEquals(CallConnectivityAdvisor.Path.OPERATOR_PROMOTION_REQUIRED,
            CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.VALIDATED,
                CallConnectivityAdvisor.Destination.ORDINARY_PHONE_NUMBER, false).path)
    }
    @Test fun carrierVoiceAvailableIsNotClaimedFree() {
        assertEquals(CallConnectivityAdvisor.Path.CARRIER_VOICE,
            CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.NONE,
                CallConnectivityAdvisor.Destination.ORDINARY_PHONE_NUMBER, true).path)
    }
}
