package com.openlinkrf.mobile
private var callPassed = 0
private fun callTest(name: String, block: () -> Unit) { try { block(); callPassed++; println("PASS: $name") } catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e } }
fun main() {
    callTest("app-to-app validated internet -> VoIP") { check(CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.VALIDATED,CallConnectivityAdvisor.Destination.SAME_APP_USER).path==CallConnectivityAdvisor.Path.APP_TO_APP_VOIP) }
    callTest("app-to-app no internet -> no path") { check(CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.NONE,CallConnectivityAdvisor.Destination.SAME_APP_USER).path==CallConnectivityAdvisor.Path.NO_PATH) }
    callTest("ordinary number without carrier -> operator service") { check(CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.VALIDATED,CallConnectivityAdvisor.Destination.ORDINARY_PHONE_NUMBER,false).path==CallConnectivityAdvisor.Path.OPERATOR_PROMOTION_REQUIRED) }
    callTest("carrier voice not claimed free") { check(CallConnectivityAdvisor.advise(CallConnectivityAdvisor.InternetState.NONE,CallConnectivityAdvisor.Destination.ORDINARY_PHONE_NUMBER,true).path==CallConnectivityAdvisor.Path.CARRIER_VOICE) }
    println("$callPassed communication advisor cases passed")
}
