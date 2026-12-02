package com.openlinkrf.mobile

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.io.path.createTempDirectory

private var passed = 0
private fun test(name: String, block: (File) -> Unit) {
    val dir = createTempDirectory("openlink-quota-").toFile()
    try { block(dir); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
    finally { dir.deleteRecursively() }
}
private fun file(dir: File, name: String, bytes: Long, age: Long): File {
    val f = File(dir, name); RandomAccessFile(f, "rw").use { it.setLength(bytes) }; f.setLastModified(age); return f
}
private fun partial(dir: File, targetName: String, bytes: Long, age: Long): File =
    file(dir, ".$targetName.resume.part", bytes, age)

fun main() {
    test("empty cache allows first bounded item") { d -> check(DownloadCacheQuota.plan(emptyList(), File(d, "a.bin")).allowed) }
    test("10 files evicts oldest for new item") { d ->
        val files = (0 until 10).map { file(d, "$it.bin", 1, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(d, "new.bin"), 10)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.evictFiles.single().name == "0.bin" && plan.projectedCount == 10)
    }
    test("existing target replacement does not count as extra file") { d ->
        val target = file(d, "same.bin", 10, 100)
        val files = (0 until 9).map { file(d, "old$it.bin", 10, it.toLong()) } + target
        val plan = DownloadCacheQuota.plan(files, target, 20)
        check(plan.allowed && plan.projectedCount == 10 && plan.evictFiles.isEmpty())
    }
    test("byte quota evicts least recently used until within 100 MiB") { d ->
        val files = (0 until 4).map { file(d, "big$it.bin", 25L * 1024 * 1024, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(d, "new.bin"), 25L * 1024 * 1024)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.projectedBytes <= DownloadCacheQuota.MAX_CACHE_BYTES)
    }
    test("current target protected from eviction") { d ->
        val target = file(d, "target.bin", 25L * 1024 * 1024, 0)
        val files = listOf(target, file(d, "a.bin", 25L * 1024 * 1024, 1), file(d, "b.bin", 25L * 1024 * 1024, 2), file(d, "c.bin", 25L * 1024 * 1024, 3), file(d, "d.bin", 25L * 1024 * 1024, 4))
        val plan = DownloadCacheQuota.plan(files, target, 25L * 1024 * 1024)
        check(plan.allowed && target !in plan.evictFiles && plan.evictFiles.size == 1)
    }
    test("incoming size outside item cap refused") { d ->
        val plan = DownloadCacheQuota.plan(emptyList(), File(d, "x.bin"), 26L * 1024 * 1024)
        check(!plan.allowed)
    }
    test("quota evicts least-recent candidate to fit a new item") { d ->
        val files = (0 until 4).map { file(d, "max$it.bin", 25L * 1024 * 1024, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(d, "fresh.bin"), 25L * 1024 * 1024)
        check(plan.allowed && plan.evictFiles.size == 1 && plan.projectedBytes == 100L * 1024 * 1024)
    }
    test("orphan partial payloads count against bytes and are never eviction candidates") { d ->
        val files = (0 until 4).map { partial(d, "orphan$it.bin", 25L * 1024 * 1024, it.toLong()) }
        val plan = DownloadCacheQuota.plan(files, File(d, "new.bin"), 1L)
        check(!plan.allowed && plan.evictFiles.isEmpty() && plan.projectedBytes > DownloadCacheQuota.MAX_CACHE_BYTES)
    }
    test("partial for the requested destination shares one logical cache slot") { d ->
        val others = (0 until 9).map { file(d, "old$it.bin", 10L, it.toLong()) }
        val target = File(d, "resume.bin")
        val existing = file(d, target.name, 10L, 90L)
        val part = partial(d, target.name, 20L, 100L)
        val plan = DownloadCacheQuota.plan(others + existing + part, target, 25L)
        check(plan.allowed && plan.projectedCount == 10 && plan.evictFiles.isEmpty())
    }
    test("completed file with a partial sibling is protected from eviction") { d ->
        val oldest = file(d, "oldest.bin", 25L * 1024 * 1024, 0L)
        val sibling = partial(d, oldest.name, 25L * 1024 * 1024, 1L)
        val others = (1..3).map { file(d, "other$it.bin", 25L * 1024 * 1024, it.toLong() + 1L) }
        val plan = DownloadCacheQuota.plan(listOf(oldest, sibling) + others, File(d, "new.bin"), 25L * 1024 * 1024)
        check(plan.allowed && oldest !in plan.evictFiles && plan.evictFiles.size == 2)
    }
    test("external partial symlink is excluded from accounting and eviction") { d ->
        val outside = file(d.parentFile, "outside-partial-" + System.nanoTime(), 100L * 1024 * 1024, 0L)
        try {
            val link = File(d, ".external.bin.resume.part")
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            val ordinary = (0 until 10).map { file(d, "ordinary$it.bin", 1L, it.toLong() + 1L) }
            val plan = DownloadCacheQuota.plan(ordinary + link, File(d, "new.bin"), 1L)
            check(plan.allowed && link !in plan.evictFiles && plan.evictFiles.size == 1)
        } finally { outside.delete() }
    }
    println("$passed DownloadCacheQuota tests passed")
}
