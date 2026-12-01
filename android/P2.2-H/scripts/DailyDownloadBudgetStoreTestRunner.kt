package com.openlinkrf.mobile

import android.content.Context

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}

fun main() {
    val context = Context()
    val store = DailyDownloadBudgetStore(context)
    test("configure budget limit") { check(store.configureLimit(10_000)) }
    test("reserve and snapshot") { check(store.reserve("a", 6000) && store.snapshot().remainingBytes == 4000L) }
    test("parallel reservation cannot overspend") { check(!store.reserve("b", 4001)) }
    test("exact remaining reservation allowed") { check(store.reserve("b", 4000) && store.snapshot().remainingBytes == 0L) }
    test("charge payload bytes updates consumed and remaining reservation") {
        check(store.charge("a", 2500) && store.snapshot().consumedBytes == 2500L && store.reservationRemaining("a") == 3500L)
    }
    test("charge beyond reservation rejected") { check(!store.charge("a", 3501)) }
    test("negative charge rejected") { check(!store.charge("a", -1)) }
    test("unknown reservation charge rejected") { check(!store.charge("missing", 1)) }
    test("zero-byte charge still validates reservation ID") { check(!store.charge("missing", 0) && store.charge("a", 0)) }
    test("configure below active reservation rejected") { check(!store.configureLimit(2000)) }
    test("release keeps consumed payload bytes") { store.release("a"); check(store.snapshot().consumedBytes == 2500L && store.reservationRemaining("a") == 0L) }
    test("released reservation permits remaining capacity") { check(store.reserve("c", 3500) && store.snapshot().remainingBytes == 0L) }
    test("limit equal consumed leaves no remaining capacity") { check(!store.configureLimit(2000)) }
    test("release remaining reservation and set zero limit") { store.release("b"); store.release("c"); check(store.configureLimit(2500) && store.reserve("z", 1).not()) }
    test("daily rollover clears used and reservations") {
        val prefs = context.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE)
        prefs.edit().putString("day", "2000-01-01").putLong("used", 999L).putLong("reservation.amount.old", 1000L).putLong("reservation.spent.old", 100L).putLong("reservation.created.old", System.currentTimeMillis()).commit()
        val fresh = store.snapshot()
        check(fresh.consumedBytes == 0L && fresh.reservations.isEmpty() && fresh.dayKey != "2000-01-01")
    }
    test("stale reservation cleaned after TTL") {
        val prefs = context.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE)
        val old = System.currentTimeMillis() - 13L * 60 * 60 * 1000
        prefs.edit().putLong("reservation.amount.stale", 1000L).putLong("reservation.spent.stale", 0L).putLong("reservation.created.stale", old).commit()
        check("stale" !in store.snapshot().reservations)
    }
    println("$passed DailyDownloadBudgetStore tests passed")
}
