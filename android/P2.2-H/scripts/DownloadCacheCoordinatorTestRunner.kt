package com.openlinkrf.mobile

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private var passed = 0
private fun test(name: String, block: (File) -> Unit) {
    val directory = Files.createTempDirectory("openlink-cache-coordinator-case-").toFile()
    try {
        block(directory)
        passed++
        println("PASS: $name")
    } catch (error: Throwable) {
        System.err.println("FAIL: $name — ${error.message}")
        throw error
    } finally {
        directory.deleteRecursively()
    }
}
private fun file(directory: File, name: String, bytes: Long, modified: Long = 1L): File {
    val result = File(directory, name)
    RandomAccessFile(result, "rw").use { it.setLength(bytes) }
    result.setLastModified(modified)
    return result
}
private fun partial(directory: File, name: String, bytes: Long, modified: Long = 1L) =
    file(directory, ".$name.resume.part", bytes, modified)
private fun reserve(directory: File, target: File, bytes: Long, available: Long = Long.MAX_VALUE): DownloadCacheCoordinator.Lease =
    (DownloadCacheCoordinator.tryReserve(directory, target, bytes, available) as? DownloadCacheReservationAttempt.Acquired)?.lease
        ?: error("Cache reservation was not acquired")

private fun childHold(directory: File, targetName: String, maximumBytes: Long) {
    when (val result = DownloadCacheCoordinator.tryReserve(directory, File(directory, targetName), maximumBytes, Long.MAX_VALUE)) {
        is DownloadCacheReservationAttempt.Acquired -> {
            println("LOCKED")
            System.out.flush()
            readLine()
            result.lease.close()
        }
        DownloadCacheReservationAttempt.Busy -> println("BUSY")
        is DownloadCacheReservationAttempt.Rejected -> println("REJECTED: ${result.reason}")
    }
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "hold-cache") {
        childHold(File(args[1]), args[2], args[3].toLong())
        return
    }

    test("concurrent reservations account for the shared 100 MiB quota") { d ->
        val leases = (0 until 4).map { reserve(d, File(d, "slot$it.bin"), 25L * 1024 * 1024) }
        check(DownloadCacheCoordinator.tryReserve(d, File(d, "slot4.bin"), 25L * 1024 * 1024) is DownloadCacheReservationAttempt.Rejected)
        leases.first().close()
        reserve(d, File(d, "slot4.bin"), 25L * 1024 * 1024).close()
        leases.drop(1).forEach { it.close() }
    }
    test("same destination cannot be reserved twice") { d ->
        val target = File(d, "same.bin")
        val held = reserve(d, target, 1024L)
        check(DownloadCacheCoordinator.tryReserve(d, target, 2048L) === DownloadCacheReservationAttempt.Busy)
        held.close()
    }
    test("existing target replacement reserves only its growth") { d ->
        val target = file(d, "replace.bin", 20L * 1024 * 1024)
        file(d, "other.bin", 70L * 1024 * 1024, 2L)
        reserve(d, target, 25L * 1024 * 1024).close()
    }
    test("active target is protected while another transfer commits eviction") { d ->
        val protected = file(d, "protected.bin", 25L * 1024 * 1024, 0L)
        val oldest = file(d, "oldest.bin", 25L * 1024 * 1024, 1L)
        file(d, "middle.bin", 25L * 1024 * 1024, 2L)
        file(d, "newest.bin", 25L * 1024 * 1024, 3L)
        val held = reserve(d, protected, 25L * 1024 * 1024)
        val target = File(d, "incoming.bin")
        val incoming = reserve(d, target, 25L * 1024 * 1024)
        file(d, target.name, 25L * 1024 * 1024, 4L)
        check(incoming.commit(25L * 1024 * 1024) is DownloadCacheCommitResult.Committed)
        check(protected.exists() && !oldest.exists())
        check(d.listFiles()?.filter { it.isFile && it.extension == "bin" }?.sumOf { it.length() } == DownloadCacheQuota.MAX_CACHE_BYTES)
        held.close()
    }
    test("release without commit frees the reservation") { d ->
        val leases = (0 until 4).map { reserve(d, File(d, "release$it.bin"), 25L * 1024 * 1024) }
        check(DownloadCacheCoordinator.tryReserve(d, File(d, "blocked.bin"), 1L) is DownloadCacheReservationAttempt.Rejected)
        leases[2].close()
        reserve(d, File(d, "available.bin"), 25L * 1024 * 1024).close()
        leases.filterIndexed { i, _ -> i != 2 }.forEach { it.close() }
    }
    test("target outside cache directory is rejected") { d ->
        val outside = File(d.parentFile, "outside-openlink-${System.nanoTime()}.bin")
        check(DownloadCacheCoordinator.tryReserve(d, outside, 1024L) is DownloadCacheReservationAttempt.Rejected)
    }
    test("commit rejects bytes beyond the reserved maximum") { d ->
        val lease = reserve(d, File(d, "cap.bin"), 1024L)
        check(lease.commit(1025L) is DownloadCacheCommitResult.Rejected)
        lease.close()
    }
    test("same-target reservation remains exclusive across threads") { d ->
        val target = File(d, "thread.bin")
        val held = reserve(d, target, 1024L)
        val executor = Executors.newSingleThreadExecutor()
        try {
            val result = executor.submit<DownloadCacheReservationAttempt> { DownloadCacheCoordinator.tryReserve(d, target, 1024L) }
                .get(2, TimeUnit.SECONDS)
            check(result === DownloadCacheReservationAttempt.Busy)
        } finally { held.close(); executor.shutdownNow() }
    }
    test("external symlink is never selected for cache eviction") { d ->
        val outside = file(d.parentFile, "outside-cache-${System.nanoTime()}", 1L)
        try {
            val link = File(d, "external-link.bin")
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            val ordinary = (0 until 10).map { file(d, "ordinary$it.bin", 1L, it.toLong() + 1L) }
            val plan = DownloadCacheQuota.plan(ordinary + link, File(d, "new.bin"), 1L)
            check(plan.allowed && link !in plan.evictFiles)
        } finally { outside.delete() }
    }
    test("orphan partial payloads count against shared reservations") { d ->
        (0 until 4).forEach { partial(d, "orphan$it.bin", 25L * 1024 * 1024, it.toLong()) }
        check(DownloadCacheCoordinator.tryReserve(d, File(d, "new.bin"), 1L) is DownloadCacheReservationAttempt.Rejected)
    }
    test("disk preflight models old target plus only the remaining partial payload") { d ->
        val target = file(d, "replace.bin", 20L * 1024 * 1024)
        partial(d, target.name, 10L * 1024 * 1024)
        check(DownloadCacheCoordinator.tryReserve(d, target, 25L * 1024 * 1024, 31L * 1024 * 1024 - 1) is DownloadCacheReservationAttempt.Rejected)
        val allowed = DownloadCacheCoordinator.tryReserve(d, target, 25L * 1024 * 1024, 31L * 1024 * 1024)
        check(allowed is DownloadCacheReservationAttempt.Acquired)
        (allowed as DownloadCacheReservationAttempt.Acquired).lease.close()
    }
    test("active disk reservation shrinks as the persisted prefix grows") { d ->
        val first = reserve(d, File(d, "active.bin"), 25L * 1024 * 1024, 100L * 1024 * 1024)
        try {
            partial(d, "active.bin", 10L * 1024 * 1024)
            val second = DownloadCacheCoordinator.tryReserve(d, File(d, "next.bin"), 25L * 1024 * 1024, 90L * 1024 * 1024)
            check(second is DownloadCacheReservationAttempt.Acquired)
            (second as DownloadCacheReservationAttempt.Acquired).lease.close()
        } finally { first.close() }
    }
    test("completed replacement target releases its already written disk reservation") { d ->
        val target = file(d, "active.bin", 20L * 1024 * 1024, 1L)
        val first = reserve(d, target, 25L * 1024 * 1024, 100L * 1024 * 1024)
        try {
            file(d, "active.bin", 15L * 1024 * 1024, 2L)
            val second = DownloadCacheCoordinator.tryReserve(d, File(d, "next.bin"), 1L * 1024 * 1024, 32L * 1024 * 1024)
            check(second is DownloadCacheReservationAttempt.Acquired)
            (second as DownloadCacheReservationAttempt.Acquired).lease.close()
        } finally { first.close() }
    }
    test("negative filesystem availability fails closed") { d ->
        check(DownloadCacheCoordinator.tryReserve(d, File(d, "no-space.bin"), 1L, -1L) is DownloadCacheReservationAttempt.Rejected)
    }
    test("disk policy requires payload plus safety margin") { _ ->
        val mib = 1024L * 1024L
        val plan = DownloadDiskSpacePolicy.plan(41 * mib, 25 * mib, 0, 0)
        check(plan.allowed && plan.remainingBytes == 25 * mib && plan.requiredAvailableBytes == 41 * mib)
    }
    test("disk policy counts old target and prefix once") { _ ->
        val mib = 1024L * 1024L
        val plan = DownloadDiskSpacePolicy.plan(31 * mib, 25 * mib, 20 * mib, 10 * mib)
        check(plan.allowed && plan.remainingBytes == 15 * mib && plan.projectedPeakBytes == 45 * mib)
    }
    test("disk policy includes remaining bytes of other reservations") { _ ->
        val mib = 1024L * 1024L
        val plan = DownloadDiskSpacePolicy.plan(56 * mib, 25 * mib, 0, 0, otherReservedRemainingBytes = 15 * mib)
        check(plan.allowed && plan.requiredAvailableBytes == 56 * mib)
    }
    test("disk policy rejects insufficient free space") { _ ->
        val mib = 1024L * 1024L
        check(!DownloadDiskSpacePolicy.plan(41 * mib - 1, 25 * mib, 0, 0).allowed)
    }
    test("disk policy fails closed for invalid input and saturates overflow") { _ ->
        check(!DownloadDiskSpacePolicy.plan(-1, 1, 0, 0).allowed)
        val plan = DownloadDiskSpacePolicy.plan(Long.MAX_VALUE, 1, Long.MAX_VALUE, 0,
            otherReservedRemainingBytes = Long.MAX_VALUE, safetyMarginBytes = Long.MAX_VALUE)
        check(plan.requiredAvailableBytes == Long.MAX_VALUE)
    }
    test("cache reservation is busy across processes and stale reservation is pruned after process death") { d ->
        val java = File(System.getProperty("java.home"), "bin/java").absolutePath
        val process = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
            "com.openlinkrf.mobile.DownloadCacheCoordinatorTestRunnerKt", "hold-cache", d.absolutePath,
            "cross-process.bin", "1024").redirectErrorStream(true).start()
        val reader = process.inputStream.bufferedReader()
        try {
            check(reader.readLine() == "LOCKED")
            check(DownloadCacheCoordinator.tryReserve(d, File(d, "cross-process.bin"), 1024L) === DownloadCacheReservationAttempt.Busy)
        } finally {
            process.destroyForcibly()
            check(process.waitFor(5, TimeUnit.SECONDS))
            reader.close()
        }
        reserve(d, File(d, "cross-process.bin"), 1024L).close()
    }
    test("aggregate cache quota is enforced across processes and stale capacity is recovered") { d ->
        val java = File(System.getProperty("java.home"), "bin/java").absolutePath
        val maximum = 25L * 1024 * 1024
        val process = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
            "com.openlinkrf.mobile.DownloadCacheCoordinatorTestRunnerKt", "hold-cache", d.absolutePath,
            "child-slot.bin", maximum.toString()).redirectErrorStream(true).start()
        val reader = process.inputStream.bufferedReader()
        val parentLeases = mutableListOf<DownloadCacheCoordinator.Lease>()
        try {
            check(reader.readLine() == "LOCKED")
            repeat(3) { parentLeases += reserve(d, File(d, "parent-$it.bin"), maximum) }
            check(DownloadCacheCoordinator.tryReserve(d, File(d, "overflow.bin"), 1L) is DownloadCacheReservationAttempt.Rejected)
        } finally {
            process.destroyForcibly()
            check(process.waitFor(5, TimeUnit.SECONDS))
            reader.close()
        }
        val recovered = DownloadCacheCoordinator.tryReserve(d, File(d, "overflow.bin"), 1L)
        check(recovered is DownloadCacheReservationAttempt.Acquired)
        (recovered as DownloadCacheReservationAttempt.Acquired).lease.close()
        parentLeases.forEach { it.close() }
    }
    test("corrupt persisted cache ledger fails closed") { d ->
        val ledgerDirectory = File(d, "durable-ledger")
        val first = DownloadCacheCoordinator.tryReserve(d, File(d, "first.bin"), 1024L, Long.MAX_VALUE, ledgerDirectory)
            as? DownloadCacheReservationAttempt.Acquired ?: error("Initial reservation was not acquired")
        first.lease.close()
        val state = File(ledgerDirectory, "reservations.properties")
        check(state.isFile)
        state.writeText("version=999\n")
        check(DownloadCacheCoordinator.tryReserve(d, File(d, "second.bin"), 1024L, Long.MAX_VALUE, ledgerDirectory)
            is DownloadCacheReservationAttempt.Rejected)
    }
    test("symbolic cache ledger directory fails closed") { d ->
        val outside = Files.createTempDirectory("openlink-ledger-external-").toFile()
        try {
            val link = File(d, "ledger-link")
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            check(DownloadCacheCoordinator.tryReserve(d, File(d, "symlink-ledger.bin"), 1024L,
                Long.MAX_VALUE, link) is DownloadCacheReservationAttempt.Rejected)
        } finally { outside.deleteRecursively() }
    }
    test("persistent cache ledger can live outside the evictable payload directory") { d ->
        val payloadDirectory = File(d, "payloads").apply { mkdirs() }
        val filesDirectory = File(d, "filesDir/openlink_cache_reservations")
        val acquired = DownloadCacheCoordinator.tryReserve(payloadDirectory, File(payloadDirectory, "durable.bin"),
            1024L, Long.MAX_VALUE, filesDirectory) as? DownloadCacheReservationAttempt.Acquired
            ?: error("Reservation with a separate durable ledger was not acquired")
        check(File(filesDirectory, "reservations.properties").isFile)
        check(!File(payloadDirectory, ".openlink-cache-ledger").exists())
        acquired.lease.close()
    }

    println("DownloadCacheCoordinatorTestRunner: $passed/24 PASS")
}
