package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try {
        block()
        passed++
        println("PASS: $name")
    } catch (error: Throwable) {
        System.err.println("FAIL: $name — ${error.message}")
        throw error
    }
}
private fun acquire(file: File): DownloadDestinationLock.Lease =
    (DownloadDestinationLock.tryAcquire(file) as? DownloadDestinationLockAttempt.Acquired)?.lease
        ?: error("destination lock was not acquired")
private fun lockFile(root: File, target: File): File {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(target.canonicalPath.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
    return File(File(root, ".openlink-locks"), "$digest.lck")
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "hold") {
        val root = File(args[1])
        val held = acquire(File(root, args[2]))
        println("LOCKED"); System.out.flush(); readLine(); held.close(); return
    }
    if (args.firstOrNull() == "hold-gate") {
        val root = File(args[1])
        DestinationLockRegistry.withGate(root) {
            println("LOCKED"); System.out.flush(); readLine(); "released"
        } ?: error("registry gate was not acquired")
        return
    }

    val root = Files.createTempDirectory("openlink-destination-gc-").toFile()
    try {
        test("registry gate excludes concurrent processes") {
            val java = File(System.getProperty("java.home"), "bin/java").absolutePath
            val process = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "com.openlinkrf.mobile.DownloadDestinationLockGcTestRunnerKt",
                "hold-gate", root.absolutePath).redirectErrorStream(true).start()
            val reader = process.inputStream.bufferedReader()
            try {
                check(reader.readLine() == "LOCKED")
                check(DestinationLockRegistry.withGate(root) { "unexpected" } == null)
            } finally {
                process.destroyForcibly()
                check(process.waitFor(5, TimeUnit.SECONDS))
                reader.close()
            }
            check(DestinationLockRegistry.withGate(root) { "available" } == "available")
        }

        test("production destination acquisition remains reentrant under the registry gate") {
            val target = File(root, "nested.bin")
            val first = acquire(target)
            val second = acquire(target)
            second.close()
            val third = acquire(target)
            third.close()
            first.close()
        }

        test("cleanup removes stale locks but never an active same-process lease") {
            val stale = File(root, "stale.bin")
            val active = File(root, "active.bin")
            acquire(stale).close()
            val activeLease = acquire(active)
            try {
                val report = DownloadDestinationLock.cleanupOrphanedLockFiles(root, 32, 16)
                check(report.deleted >= 1)
                check(report.active == 1)
                check(report.failed == 0)
                check(!lockFile(root, stale).exists())
                check(lockFile(root, active).exists())
                check(File(File(root, ".openlink-locks"), ".registry.lck").isFile)
            } finally { activeLease.close() }
            val after = DownloadDestinationLock.cleanupOrphanedLockFiles(root, 32, 16)
            check(after.deleted == 1)
            check(!lockFile(root, active).exists())
        }

        test("cleanup is bounded and later passes reclaim the remaining lock files") {
            val boundedRoot = File(root, "bounded").apply { mkdir() }
            val targets = (1..5).map { File(boundedRoot, "batch-$it.bin") }
            targets.forEach { acquire(it).close() }
            val first = DownloadDestinationLock.cleanupOrphanedLockFiles(boundedRoot, 3, 2)
            check(first.inspected <= 3 && first.deleted == 2 && first.limitReached)
            var deleted = first.deleted
            var passes = 0
            var pending = true
            while (passes++ < 5 && pending) {
                val next = DownloadDestinationLock.cleanupOrphanedLockFiles(boundedRoot, 2, 2)
                deleted += next.deleted
                pending = next.limitReached
            }
            check(deleted == 5)
            check(targets.none { lockFile(boundedRoot, it).exists() })
        }

        test("cleanup preserves a child-process lock and reclaims it after process death") {
            val target = File(root, "child.bin")
            val file = lockFile(root, target)
            val java = File(System.getProperty("java.home"), "bin/java").absolutePath
            val process = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                "com.openlinkrf.mobile.DownloadDestinationLockGcTestRunnerKt",
                "hold", root.absolutePath, target.name).redirectErrorStream(true).start()
            val reader = process.inputStream.bufferedReader()
            try {
                check(reader.readLine() == "LOCKED")
                val report = DownloadDestinationLock.cleanupOrphanedLockFiles(root, 32, 16)
                check(report.deleted == 0 && report.active == 1)
                check(file.exists())
                check(DownloadDestinationLock.tryAcquire(target) === DownloadDestinationLockAttempt.Busy)
            } finally {
                process.destroyForcibly()
                check(process.waitFor(5, TimeUnit.SECONDS))
                reader.close()
            }
            val after = DownloadDestinationLock.cleanupOrphanedLockFiles(root, 32, 16)
            check(after.deleted == 1 && !file.exists())
            acquire(target).close()
        }

        test("symlinked lock directories fail closed and non-hashed files remain untouched") {
            val outside = Files.createTempDirectory("openlink-lock-outside-").toFile()
            val isolated = Files.createTempDirectory("openlink-lock-symlink-").toFile()
            try {
                Files.createSymbolicLink(File(isolated, ".openlink-locks").toPath(), outside.toPath())
                check(runCatching {
                    DownloadDestinationLock.cleanupOrphanedLockFiles(isolated, 4, 4)
                }.isFailure)
            } finally {
                isolated.deleteRecursively()
                outside.deleteRecursively()
            }
            val unknown = File(File(root, ".openlink-locks"), "keep-me.tmp")
            unknown.writeText("not a lock")
            DownloadDestinationLock.cleanupOrphanedLockFiles(root, 32, 16)
            check(unknown.isFile)
            check(File(File(root, ".openlink-locks"), ".registry.lck").isFile)
        }
    } finally {
        root.deleteRecursively()
    }
    println("DownloadDestinationLockGcTestRunner: $passed/6 PASS")
}
