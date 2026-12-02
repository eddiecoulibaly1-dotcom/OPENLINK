package com.openlinkrf.mobile

fun main() {
    check(UidtJobStartPolicy.decide(false, true) == UidtJobStartDecision.NOTIFICATIONS_DISABLED)
    check(UidtJobStartPolicy.decide(true, false) == UidtJobStartDecision.NETWORK_UNAVAILABLE)
    check(UidtJobStartPolicy.decide(true, true) == UidtJobStartDecision.START)
    check(UidtJobStartPolicy.decide(false, false) == UidtJobStartDecision.NOTIFICATIONS_DISABLED)
    println("UIDT job-start policy: 4/4 PASS")
}
