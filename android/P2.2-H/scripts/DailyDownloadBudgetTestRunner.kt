package com.openlinkrf.mobile

import java.io.File

fun main() {
    var passed = 0
    fun check(name: String, condition: Boolean) { if (!condition) error("FAIL: $name"); println("PASS: $name"); passed++ }
    val day = "2026-12-01"
    val base = DailyBudgetSnapshot(day, 10_000, 0)
    val r1 = DailyDownloadBudgetModel.reserve(base, "a", 6_000)
    check("reserve within budget", r1 is BudgetOperation.Accepted)
    val afterA = (r1 as BudgetOperation.Accepted).snapshot
    check("reservation subtracts from available", afterA.remainingBytes == 4_000L)
    val r2 = DailyDownloadBudgetModel.reserve(afterA, "b", 4_001)
    check("parallel reservation over remaining denied", r2 is BudgetOperation.Rejected)
    val r3 = DailyDownloadBudgetModel.reserve(afterA, "b", 4_000)
    check("exact remaining boundary accepted", r3 is BudgetOperation.Accepted)
    val afterB = (r3 as BudgetOperation.Accepted).snapshot
    val charge = DailyDownloadBudgetModel.charge(afterB, "a", 2_500)
    check("charge within reservation succeeds", charge is BudgetOperation.Accepted)
    val charged = (charge as BudgetOperation.Accepted).snapshot
    check("consumed payload bytes counted", charged.consumedBytes == 2_500L)
    check("charged amount reduces same reservation", charged.reservations["a"]?.remainingBytes == 3_500L)
    check("total availability unchanged while reservation is active", charged.remainingBytes == 0L)
    check("charge over reservation rejected", DailyDownloadBudgetModel.charge(charged, "a", 3_501) is BudgetOperation.Rejected)
    check("exact remaining reservation can be charged", DailyDownloadBudgetModel.charge(charged, "a", 3_500).let { it is BudgetOperation.Accepted && it.snapshot.consumedBytes == 6_000L && it.snapshot.reservations["a"]?.remainingBytes == 0L })
    check("negative charge rejected", DailyDownloadBudgetModel.charge(charged, "a", -1) is BudgetOperation.Rejected)
    check("unknown reservation rejected", DailyDownloadBudgetModel.charge(charged, "missing", 1) is BudgetOperation.Rejected)
    check("duplicate reservation ID rejected", DailyDownloadBudgetModel.reserve(charged, "a", 1) is BudgetOperation.Rejected)
    val released = DailyDownloadBudgetModel.release(charged, "a")
    check("release reservation leaves usage charged", released.consumedBytes == 2_500L && "a" !in released.reservations)
    check("release frees unused reserved bytes", released.remainingBytes == 3_500L)
    check("zero-size reservation rejected", DailyDownloadBudgetModel.reserve(base, "z", 0) is BudgetOperation.Rejected)
    check("reservation above per-item cap rejected", DailyDownloadBudgetModel.reserve(base, "big", 25L * 1024 * 1024 + 1) is BudgetOperation.Rejected)
    check("blank reservation ID rejected", DailyDownloadBudgetModel.reserve(base, " ", 1) is BudgetOperation.Rejected)
    check("zero budget blocks reservation", DailyDownloadBudgetModel.reserve(base.copy(limitBytes = 0), "z", 1) is BudgetOperation.Rejected)
    check("day rollover resets usage and reservations", DailyDownloadBudgetModel.rollover(charged, "2026-12-02", 10_000).let { it.consumedBytes == 0L && it.reservations.isEmpty() })
    check("same-day limit update preserves usage", DailyDownloadBudgetModel.rollover(charged, day, 8_000).consumedBytes == 2_500L)
    check("limit lowered to below usage/reservation is represented with zero availability", charged.copy(limitBytes = 2_000).remainingBytes == 0L)

    val temp = java.nio.file.Files.createTempDirectory("openlink-file-manager-").toFile()
    try {
        val id1 = "a".repeat(64); val id2 = "b".repeat(64)
        File(temp, "$id1.bin").writeBytes(byteArrayOf(1, 2, 3))
        val partial = DownloadResumeStore.partialFileFor(File(temp, "$id1.bin")); partial.writeText("part")
        check("resume sidecar setup", DownloadResumeStore.save(File(temp, "$id1.bin"), "https://example.test/a", "https://example.test/a", "\"v1\"", 10))
        File(temp, "$id2.bin").writeBytes(byteArrayOf(4, 5))
        File(temp, "invalid.bin").writeBytes(byteArrayOf(6))
        File(temp, "ignored.txt").writeText("no")
        val manager = DownloadedFileManager(temp) { "source-$it" }
        check("file manager lists only hash-named binary files", manager.list().size == 2)
        check("file record includes size and source label", manager.list().first().let { it.bytes in 2L..3L && it.label.startsWith("source-") })
        check("invalid ID deletion rejected", !manager.delete("../invalid"))
        check("delete removes target and calls metadata cleanup", manager.delete(id1) { passed++ ; println("PASS: delete metadata callback") } && !File(temp, "$id1.bin").exists() && !partial.exists() && !DownloadResumeStore.metadataFileFor(File(temp, "$id1.bin")).exists())
        check("missing file delete safely fails", !manager.delete(id1))
        check("remaining entry visible after delete", manager.list().single().id == id2)
    } finally { temp.deleteRecursively() }
    println("$passed budget and download-manager checks passed")
}
