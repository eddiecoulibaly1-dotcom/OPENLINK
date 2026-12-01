package com.openlinkrf.mobile

fun main() {
    val cases = listOf(
        "unvalidated network avoids heavy transfer" to (DataOptimizer.advise(DataOptimizer.Input(false, true, DataOptimizer.SaverMode.DISABLED)).profile == DataOptimizer.Profile.NO_INTERNET),
        "metered plus data saver -> stronger recommendations" to (DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.ENABLED)).profile == DataOptimizer.Profile.DATA_SAVER),
        "metered without saver -> measured profile" to (DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.DISABLED)).profile == DataOptimizer.Profile.METERED),
        "unmetered low bandwidth detected" to (DataOptimizer.advise(DataOptimizer.Input(true, false, DataOptimizer.SaverMode.DISABLED, 450)).profile == DataOptimizer.Profile.LOW_BANDWIDTH),
        "unmetered normal -> no-metered advice" to (DataOptimizer.advise(DataOptimizer.Input(true, false, DataOptimizer.SaverMode.UNKNOWN, 1200)).profile == DataOptimizer.Profile.UNMETERED),
        "metered whitelisted still treated as measured" to (DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.WHITELISTED)).profile == DataOptimizer.Profile.METERED),
        "metered low bandwidth adds caution" to (DataOptimizer.advise(DataOptimizer.Input(true, true, DataOptimizer.SaverMode.DISABLED, 300)).recommendations.any { it.contains("Débit descendant faible") }),
    )
    cases.forEach { (name, pass) -> println("${if (pass) "PASS" else "FAIL"}: $name") }
    check(cases.all { it.second })
    println("PASS: ${cases.size} DataOptimizer cases")
}
