package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class DataOptimizerTest {
    @Test fun noValidatedInternetAvoidsHeavyTransfer() = assertEquals(DataOptimizer.Profile.NO_INTERNET, DataOptimizer.advise(DataOptimizer.Input(false, true, DataOptimizer.SaverMode.DISABLED)).profile)
    @Test fun meteredDataSaverRecommendsStrongSavings() = assertEquals(DataOptimizer.Profile.DATA_SAVER, DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.ENABLED)).profile)
    @Test fun meteredWhitelistedStillMeasured() = assertEquals(DataOptimizer.Profile.METERED, DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.WHITELISTED)).profile)
    @Test fun lowUnmeteredBandwidthProfile() = assertEquals(DataOptimizer.Profile.LOW_BANDWIDTH, DataOptimizer.advise(DataOptimizer.Input(true, false, DataOptimizer.SaverMode.DISABLED, 400)).profile)
    @Test fun meteredLowBandwidthAddsCaution() = org.junit.Assert.assertTrue(DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.DISABLED, 300)).recommendations.any { it.contains("Débit descendant faible") })
    @Test fun unmeteredNormalProfile() = assertEquals(DataOptimizer.Profile.UNMETERED, DataOptimizer.advise(DataOptimizer.Input(true, false, DataOptimizer.SaverMode.UNKNOWN, 1500)).profile)
}
