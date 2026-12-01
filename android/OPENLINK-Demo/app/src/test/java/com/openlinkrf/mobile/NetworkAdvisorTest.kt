package com.openlinkrf.mobile

import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkAdvisorTest {
    @Test
    fun offlineAdvicePromptsUserToChooseAuthorizedNetwork() {
        val advice = NetworkAdvisor.evaluate(NetworkSnapshot.from(hasNetwork = false))
        assertTrue(advice.title.contains("Aucune connexion"))
        assertTrue(advice.explanation.contains("autorisé"))
    }

    @Test
    fun networkWithoutInternetCapabilityMentionsCaptivePortal() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(hasNetwork = true, wifi = true)
        )
        assertTrue(advice.title.contains("n'annonce pas Internet"))
        assertTrue(advice.explanation.contains("portail captif"))
    }

    @Test
    fun internetNotValidatedDoesNotClaimWorkingInternet() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(
                hasNetwork = true, wifi = true, hasInternetCapability = true,
                validated = false, notMetered = true
            )
        )
        assertTrue(advice.title.contains("pas encore validé"))
        assertTrue(advice.explanation.contains("n'a pas confirmé"))
    }

    @Test
    fun roamingUnknownWarnsBeforeLargeTransfers() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(
                hasNetwork = true, cellular = true, hasInternetCapability = true,
                validated = true, notMetered = false, notRoaming = false
            )
        )
        assertTrue(advice.title.contains("Itinérance"))
        assertTrue(advice.explanation.contains("frais"))
    }

    @Test
    fun meteredOrUnknownNetworkRecommendsSmallTransfers() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(
                hasNetwork = true, cellular = true, hasInternetCapability = true,
                validated = true, notMetered = false, notRoaming = true
            )
        )
        assertTrue(advice.title.contains("mesurée"))
        assertTrue(advice.explanation.contains("petits transferts"))
    }

    @Test
    fun validatedUnmeteredNetworkIsPresentedAsEconomicalNotGuaranteedFast() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(
                hasNetwork = true, wifi = true, hasInternetCapability = true,
                validated = true, notMetered = true
            )
        )
        assertTrue(advice.title.contains("favorable"))
        assertTrue(advice.explanation.contains("non mesuré"))
    }

    @Test
    fun vpnWarningIsAppendedWithoutAdvisingAutomaticDisable() {
        val advice = NetworkAdvisor.evaluate(
            NetworkSnapshot.from(
                hasNetwork = true, wifi = true, hasInternetCapability = true,
                validated = true, notMetered = true, vpn = true
            )
        )
        assertTrue(advice.explanation.contains("VPN"))
        assertTrue(advice.explanation.contains("Ne le désactive"))
    }
}
