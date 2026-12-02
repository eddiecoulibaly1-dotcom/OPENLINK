package com.openlinkrf.mobile

/** Preconditions that must hold before an UIDT progress notification is published. */
enum class UidtJobStartDecision {
    START,
    NOTIFICATIONS_DISABLED,
    NETWORK_UNAVAILABLE
}

object UidtJobStartPolicy {
    fun decide(notificationsEnabled: Boolean, jobNetworkAvailable: Boolean): UidtJobStartDecision = when {
        !notificationsEnabled -> UidtJobStartDecision.NOTIFICATIONS_DISABLED
        !jobNetworkAvailable -> UidtJobStartDecision.NETWORK_UNAVAILABLE
        else -> UidtJobStartDecision.START
    }
}
