package com.openlinkrf.mobile

fun main() {
    val cases = listOf(
        "all 204 -> internet" to (NetworkDiagnostic.classify(3, 3, 0, listOf(20, 30, 40), listOf(204, 204, 204), false).status == NetworkDiagnostic.Status.INTERNET_OK),
        "redirect -> captive suspicion" to (NetworkDiagnostic.classify(3, 0, 3, emptyList(), listOf(302, 302, 302), false).status == NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED),
        "200 non-204 -> captive suspicion" to (NetworkDiagnostic.classify(3, 0, 0, listOf(30), listOf(200), false).status == NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED),
        "Android portal flag overrides" to (NetworkDiagnostic.classify(3, 2, 1, listOf(10, 12), listOf(204, 204, -1), true).status == NetworkDiagnostic.Status.CAPTIVE_PORTAL_SUSPECTED),
        "mixed success -> partial" to (NetworkDiagnostic.classify(3, 1, 2, listOf(50), listOf(204, -1, -1), false).status == NetworkDiagnostic.Status.PARTIAL_OR_UNEXPECTED),
        "all failures -> no internet" to (NetworkDiagnostic.classify(3, 0, 3, emptyList(), listOf(-1, -1, -1), false).status == NetworkDiagnostic.Status.NO_INTERNET),
        "no active network" to (NetworkDiagnostic.classify(0, 0, 0, emptyList(), emptyList(), false, false).status == NetworkDiagnostic.Status.NETWORK_UNAVAILABLE),
        "even median" to (NetworkDiagnostic.classify(2, 2, 0, listOf(20, 40), listOf(204, 204), false).medianLatencyMs == 30L),
    )
    cases.forEach { (name, pass) -> println("${if (pass) "PASS" else "FAIL"}: $name") }
    check(cases.all { it.second })
    println("PASS: ${cases.size} NetworkDiagnostic classifier cases")
}
