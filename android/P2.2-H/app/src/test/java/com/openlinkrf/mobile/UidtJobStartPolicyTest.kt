package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class UidtJobStartPolicyTest {
    @Test fun disabledNotificationsPreventUidtStart() {
        assertEquals(
            UidtJobStartDecision.NOTIFICATIONS_DISABLED,
            UidtJobStartPolicy.decide(notificationsEnabled = false, jobNetworkAvailable = true)
        )
    }

    @Test fun missingSchedulerNetworkPreventsUidtStart() {
        assertEquals(
            UidtJobStartDecision.NETWORK_UNAVAILABLE,
            UidtJobStartPolicy.decide(notificationsEnabled = true, jobNetworkAvailable = false)
        )
    }

    @Test fun bothPrerequisitesAllowUidtStart() {
        assertEquals(
            UidtJobStartDecision.START,
            UidtJobStartPolicy.decide(notificationsEnabled = true, jobNetworkAvailable = true)
        )
    }

    @Test fun notificationFailureTakesPrecedence() {
        assertEquals(
            UidtJobStartDecision.NOTIFICATIONS_DISABLED,
            UidtJobStartPolicy.decide(notificationsEnabled = false, jobNetworkAvailable = false)
        )
    }
}
