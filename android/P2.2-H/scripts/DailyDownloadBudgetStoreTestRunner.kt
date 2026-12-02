package com.openlinkrf.mobile

import android.content.Context
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "child-reserve") {
        val context = Context(File(args[1]))
        val id = args[2]
        val gate = File(args[4])
        File(gate, "ready-$id").createNewFile()
        val deadline = System.currentTimeMillis() + 10_000L
        while (!File(gate, "start").exists() && System.currentTimeMillis() < deadline) Thread.sleep(5L)
        if (!File(gate, "start").exists()) error("Concurrent reservation gate timed out")
        val accepted = DailyDownloadBudgetStore(context).reserve(id, args[3].toLong())
        println(if (accepted) "RESERVED" else "REJECTED")
        return
    }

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

    test("ledger survives a new store and Context instance") {
        val persistentContext = Context()
        val first = DailyDownloadBudgetStore(persistentContext)
        check(first.configureLimit(10_000) && first.reserve("resume", 6000) && first.charge("resume", 2000))
        val reopened = DailyDownloadBudgetStore(Context(persistentContext.filesDir))
        val snapshot = reopened.snapshot()
        check(snapshot.consumedBytes == 2000L)
        check(snapshot.reservations["resume"] == BudgetReservation(6000L, 2000L))
        check(reopened.reservationRemaining("resume") == 4000L)
    }
    test("same work ID reservation is idempotent after process restart") {
        val persistentContext = Context()
        val first = DailyDownloadBudgetStore(persistentContext)
        check(first.configureLimit(8000) && first.reserve("work-id", 5000) && first.charge("work-id", 1200))
        val reopened = DailyDownloadBudgetStore(Context(persistentContext.filesDir))
        check(reopened.reserve("work-id", 5000))
        check(reopened.reservationRemaining("work-id") == 3800L)
        check(!reopened.reserve("work-id", 4000))
    }
    test("legacy SharedPreferences are migrated once into the durable ledger") {
        val legacyContext = Context()
        val today = java.time.LocalDate.now().toString()
        legacyContext.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE).edit()
            .putString("day", today).putLong("limit", 12_000).putLong("used", 1000)
            .putLong("reservation.amount.legacy", 4000).putLong("reservation.spent.legacy", 500)
            .putLong("reservation.created.legacy", System.currentTimeMillis()).commit()
        val migrated = DailyDownloadBudgetStore(legacyContext).snapshot()
        check(migrated.limitBytes == 12_000L && migrated.consumedBytes == 1000L)
        check(migrated.reservations["legacy"] == BudgetReservation(4000L, 500L))
        val reopened = DailyDownloadBudgetStore(Context(legacyContext.filesDir)).snapshot()
        check(reopened == migrated)
    }
    test("daily rollover clears legacy consumed bytes and reservations") {
        val oldContext = Context()
        val prefs = oldContext.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE)
        prefs.edit().putString("day", "2000-01-01").putLong("limit", 9000).putLong("used", 999)
            .putLong("reservation.amount.old", 1000).putLong("reservation.spent.old", 100)
            .putLong("reservation.created.old", System.currentTimeMillis()).commit()
        val fresh = DailyDownloadBudgetStore(oldContext).snapshot()
        check(fresh.consumedBytes == 0L && fresh.reservations.isEmpty() && fresh.dayKey != "2000-01-01")
    }
    test("stale legacy reservation is cleaned after TTL") {
        val staleContext = Context()
        val old = System.currentTimeMillis() - 13L * 60 * 60 * 1000
        staleContext.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE).edit()
            .putString("day", java.time.LocalDate.now().toString()).putLong("limit", 9000)
            .putLong("reservation.amount.stale", 1000).putLong("reservation.spent.stale", 0)
            .putLong("reservation.created.stale", old).commit()
        check("stale" !in DailyDownloadBudgetStore(staleContext).snapshot().reservations)
    }
    test("corrupt durable ledger fails closed") {
        val corruptContext = Context()
        val dir = File(corruptContext.filesDir, "openlink_daily_budget_ledger")
        check(dir.mkdirs())
        File(dir, "budget.properties").writeText("version=999\nday=2026-12-02\nlimit=10000\nconsumed=0\n")
        val corrupt = DailyDownloadBudgetStore(corruptContext)
        check(corrupt.snapshot().remainingBytes == 0L)
        check(!corrupt.reserve("unsafe", 1))
    }
    test("symbolic lock file fails closed") {
        val unsafeContext = Context()
        val dir = File(unsafeContext.filesDir, "openlink_daily_budget_ledger")
        check(dir.mkdirs())
        val external = Files.createTempFile("openlink-external-budget-lock", ".tmp")
        Files.createSymbolicLink(File(dir, "budget.lock").toPath(), external)
        val unsafe = DailyDownloadBudgetStore(unsafeContext)
        check(unsafe.snapshot().remainingBytes == 0L)
        check(!unsafe.reserve("unsafe", 1))
        Files.deleteIfExists(external)
    }
    test("three processes cannot reserve beyond one shared daily limit") {
        val sharedDir = Files.createTempDirectory("openlink-budget-multiprocess-").toFile()
        val parent = DailyDownloadBudgetStore(Context(sharedDir))
        check(parent.configureLimit(10_000))
        val gate = Files.createTempDirectory("openlink-budget-race-gate-").toFile()
        val java = File(System.getProperty("java.home"), "bin/java").absolutePath
        val classpath = System.getProperty("java.class.path")
        val processes = (1..3).map { index ->
            ProcessBuilder(java, "-cp", classpath, "com.openlinkrf.mobile.DailyDownloadBudgetStoreTestRunnerKt",
                "child-reserve", sharedDir.absolutePath, "child-$index", "4000", gate.absolutePath)
                .redirectErrorStream(true).start()
        }
        val readyDeadline = System.currentTimeMillis() + 10_000L
        while (gate.listFiles()?.count { it.name.startsWith("ready-") } != 3 && System.currentTimeMillis() < readyDeadline) Thread.sleep(10L)
        check(gate.listFiles()?.count { it.name.startsWith("ready-") } == 3) { "Child processes did not reach the shared start barrier" }
        File(gate, "start").createNewFile()
        val outputs = processes.map { process ->
            val output = process.inputStream.bufferedReader().readText().trim()
            check(process.waitFor(20, TimeUnit.SECONDS)) { "Child process timed out" }
            check(process.exitValue() == 0) { "Child process failed: $output" }
            output
        }
        check(outputs.count { it == "RESERVED" } == 2) { "Unexpected child outcomes: $outputs" }
        val snapshot = parent.snapshot()
        check(snapshot.reservedBytes == 8000L && snapshot.remainingBytes == 2000L)
    }

    println("$passed DailyDownloadBudgetStore tests passed")
}
