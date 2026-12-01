package com.openlinkrf.mobile

import java.io.File
import java.io.RandomAccessFile
import kotlin.io.path.createTempDirectory

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") } catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun file(dir: File, name: String, bytes: Long, age: Long): File {
    val f = File(dir, name); RandomAccessFile(f, "rw").use { it.setLength(bytes) }; f.setLastModified(age); return f
}
fun main() {
    val dir = createTempDirectory("openlink-quota-").toFile()
    test("empty cache allows first bounded item") { check(DownloadCacheQuota.plan(emptyList(), File(dir, "a.bin")).allowed) }
    test("10 files evicts oldest for new item") {
        val files = (0 until 10).map { file(dir, "$it.bin", 1, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(dir, "new.bin"), 10)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.evictFiles.single().name == "0.bin" && plan.projectedCount == 10)
    }
    test("existing target replacement does not count as extra file") {
        val target = file(dir, "same.bin", 10, 100)
        val files = (0 until 9).map { file(dir, "old$it.bin", 10, it.toLong()) } + target
        val plan = DownloadCacheQuota.plan(files, target, 20)
        check(plan.allowed && plan.projectedCount == 10 && plan.evictFiles.isEmpty())
    }
    test("byte quota evicts least recently used until within 100 MiB") {
        val files = (0 until 4).map { file(dir, "big$it.bin", 25L * 1024 * 1024, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(dir, "new.bin"), 25L * 1024 * 1024)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.projectedBytes <= DownloadCacheQuota.MAX_CACHE_BYTES)
    }
    test("current target protected from eviction") {
        val target = file(dir, "target.bin", 25L * 1024 * 1024, 0)
        val files = listOf(target, file(dir, "a.bin", 25L * 1024 * 1024, 1), file(dir, "b.bin", 25L * 1024 * 1024, 2), file(dir, "c.bin", 25L * 1024 * 1024, 3), file(dir, "d.bin", 25L * 1024 * 1024, 4))
        val plan = DownloadCacheQuota.plan(files, target, 25L * 1024 * 1024)
        check(plan.allowed && target !in plan.evictFiles && plan.evictFiles.size == 1)
    }
    test("incoming size outside item cap refused") {
        val plan = DownloadCacheQuota.plan(emptyList(), File(dir, "x.bin"), 26L * 1024 * 1024)
        check(!plan.allowed)
    }
    test("quota evicts least-recent candidate to fit a new item") {
        val files = (0 until 4).map { file(dir, "max$it.bin", 25L * 1024 * 1024, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(dir, "fresh.bin"), 25L * 1024 * 1024)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.projectedBytes == 100L * 1024 * 1024)
    }
    dir.deleteRecursively()
    println("$passed DownloadCacheQuota tests passed")
}
