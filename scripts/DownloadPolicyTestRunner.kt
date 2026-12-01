package com.openlinkrf.mobile

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun base() = DownloadPolicyInput(networkConnected = true, internetValidated = true, metered = false, expectedBytes = 1024)
fun main() {
    test("unmetered validated network allowed") { check(DownloadPolicy.evaluate(base()).decision == TransferDecision.ALLOW_NOW) }
    test("wifi only constraint recommended") { check(DownloadPolicy.evaluate(base()).networkConstraint == WorkNetworkConstraint.UNMETERED) }
    test("no connection deferred") { check(DownloadPolicy.evaluate(base().copy(networkConnected = false)).decision == TransferDecision.DEFER) }
    test("unvalidated internet deferred") { check(DownloadPolicy.evaluate(base().copy(internetValidated = false)).decision == TransferDecision.DEFER) }
    test("unknown size deferred") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = null)).decision == TransferDecision.DEFER) }
    test("negative size rejected") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = -1)).decision == TransferDecision.REJECT) }
    test("zero byte cap rejected") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = 0)).decision == TransferDecision.REJECT) }
    test("oversize item rejected") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = 30, maxItemBytes = 20)).cappedByItemSize) }
    test("daily budget overrun rejected") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = 30, dailyBudgetRemainingBytes = 20)).cappedByDailyBudget) }
    test("metered wifi-only deferred") { check(DownloadPolicy.evaluate(base().copy(metered = true)).decision == TransferDecision.DEFER) }
    test("metered denied when no override") { check(DownloadPolicy.evaluate(base().copy(metered = true, wifiOnly = false, allowMetered = false)).decision == TransferDecision.DEFER) }
    test("metered allowed when explicitly permitted") { check(DownloadPolicy.evaluate(base().copy(metered = true, wifiOnly = false, allowMetered = true)).decision == TransferDecision.ALLOW_NOW) }
    test("data saver defers metered even with permission") { check(DownloadPolicy.evaluate(base().copy(metered = true, wifiOnly = false, allowMetered = true, dataSaver = true)).decision == TransferDecision.DEFER) }
    test("roaming blocked by default") { check(DownloadPolicy.evaluate(base().copy(metered = true, roaming = true, wifiOnly = false, allowMetered = true)).decision == TransferDecision.DEFER) }
    test("low battery deferred") { check(DownloadPolicy.evaluate(base().copy(batteryLow = true)).decision == TransferDecision.DEFER) }
    test("low storage deferred") { check(DownloadPolicy.evaluate(base().copy(storageLow = true)).decision == TransferDecision.DEFER) }
    test("policy disabled rejected") { check(DownloadPolicy.evaluate(base().copy(enabled = false)).decision == TransferDecision.REJECT) }
    test("conditional cache uses ETag") { check(DownloadPolicy.shouldUseConditionalRequest("tag", null)) }
    test("conditional cache uses Last-Modified") { check(DownloadPolicy.shouldUseConditionalRequest(null, "date")) }
    test("conditional cache absent") { check(!DownloadPolicy.shouldUseConditionalRequest(null, null)) }
    test("ETag header produced") { check(HttpCacheValidators(etag = "v1").requestHeaders()["If-None-Match"] == "v1") }
    test("Last-Modified header produced") { check(HttpCacheValidators(lastModified = "date").requestHeaders()["If-Modified-Since"] == "date") }
    test("304 reuses cache only when copy exists") { check(ConditionalCachePolicy.action(304, true) == CachedResponseAction.REUSE_CACHED && ConditionalCachePolicy.action(304, false) == CachedResponseAction.NO_CACHE_AVAILABLE) }
    test("200 replaces cached response") { check(ConditionalCachePolicy.action(200, true) == CachedResponseAction.REPLACE_CACHED) }
    test("unexpected HTTP status fails") { check(ConditionalCachePolicy.action(500, true) == CachedResponseAction.FAIL) }
    test("wifi-only wins over measured permission") { check(DownloadPolicy.evaluate(base().copy(metered = true, wifiOnly = true, allowMetered = true)).decision == TransferDecision.DEFER) }
    test("connected constraint only for explicit measured use") { check(DownloadPolicy.evaluate(base().copy(wifiOnly = false, allowMetered = true)).networkConstraint == WorkNetworkConstraint.CONNECTED) }
    test("daily budget exact boundary allowed") { check(DownloadPolicy.evaluate(base().copy(expectedBytes = 10, dailyBudgetRemainingBytes = 10)).decision == TransferDecision.ALLOW_NOW) }
    println("${passed} download policy tests passed")
}
