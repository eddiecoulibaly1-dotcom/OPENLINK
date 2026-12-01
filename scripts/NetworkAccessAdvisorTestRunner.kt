package com.openlinkrf.mobile

private fun expect(name: String, condition: Boolean) {
    if (!condition) error("FAIL: $name")
    println("PASS: $name")
}

fun main() {
    val base = NetworkAccessInput(
        networkAvailable = true, hasInternetCapability = true, internetValidated = true,
        captivePortal = false, restricted = false, transport = NetworkTransport.WIFI,
        metered = false, roaming = false, dataSaverEnabled = false,
        wifiOnlyMode = true, allowMeteredDownloads = false
    )
    expect("validated unmetered authorized network permits transfer", NetworkAccessAdvisor.advise(base).downloadAllowed)
    expect("no network directs user to system settings", NetworkAccessAdvisor.advise(base.copy(networkAvailable = false)).action == NetworkAccessAction.OPEN_NETWORK_SETTINGS)
    expect("restricted network defers", !NetworkAccessAdvisor.advise(base.copy(restricted = true)).downloadAllowed)
    expect("captive portal requires user sign-in", NetworkAccessAdvisor.advise(base.copy(captivePortal = true)).action == NetworkAccessAction.SIGN_IN_TO_CAPTIVE_PORTAL)
    expect("local-only network defers internet download", !NetworkAccessAdvisor.advise(base.copy(hasInternetCapability = false)).downloadAllowed)
    expect("unvalidated network permits only user-consented lightweight diagnostic", NetworkAccessAdvisor.advise(base.copy(internetValidated = false)).action == NetworkAccessAction.RUN_SMALL_DIAGNOSTIC_WITH_CONSENT)
    expect("roaming blocked even if unmetered", !NetworkAccessAdvisor.advise(base.copy(roaming = true, wifiOnlyMode = false)).downloadAllowed)
    expect("metered Wi-Fi is not treated as free", !NetworkAccessAdvisor.advise(base.copy(metered = true)).downloadAllowed)
    expect("Wi-Fi-only mode asks for authorized unmetered access when Wi-Fi is measured", NetworkAccessAdvisor.advise(base.copy(metered = true)).action == NetworkAccessAction.FIND_AUTHORIZED_UNMETERED_WIFI)
    expect("metered permission permits download when Data Saver off", NetworkAccessAdvisor.advise(base.copy(metered = true, wifiOnlyMode = false, allowMeteredDownloads = true)).downloadAllowed)
    expect("Data Saver blocks measured transfer", !NetworkAccessAdvisor.advise(base.copy(metered = true, wifiOnlyMode = false, allowMeteredDownloads = true, dataSaverEnabled = true)).downloadAllowed)
    expect("Wi-Fi-only preference blocks unmetered mobile", !NetworkAccessAdvisor.advise(base.copy(transport = NetworkTransport.MOBILE, metered = false)).downloadAllowed)
    expect("no automatic switch action exists", NetworkAccessAction.entries.none { it.name.contains("SWITCH") || it.name.contains("CONNECT") })
    println("13 NetworkAccessAdvisor checks passed")
}
