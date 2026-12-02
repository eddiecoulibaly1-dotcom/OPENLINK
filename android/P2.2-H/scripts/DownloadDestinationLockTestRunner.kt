package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try {
        block()
        passed++
        println("PASS: " + name)
    } catch (error: Throwable) {
        System.err.println("FAIL: " + name + " — " + error.message)
        throw error
    }
}

private fun lease(file: File): DownloadDestinationLock.Lease =
    (DownloadDestinationLock.tryAcquire(file) as? DownloadDestinationLockAttempt.Acquired)?.lease
        ?: error("Destination lock was not acquired")

fun main(args: Array<String>) {
    if (args.firstOrNull() == "hold") {
        val directory = File(args[1])
        val target = File(directory, args[2])
        val held = lease(target)
        println("LOCKED")
        System.out.flush()
        readLine()
        held.close()
        return
    }

    val root = Files.createTempDirectory("openlink-destination-lock-").toFile()
    try {
        test("same canonical destination is exclusive across threads") {
            val target = File(root, "same.bin")
            val held = lease(target)
            val executor = Executors.newSingleThreadExecutor()
            try {
                val first = executor.submit<DownloadDestinationLockAttempt> {
                    DownloadDestinationLock.tryAcquire(target)
                }
                check(first.get(2, TimeUnit.SECONDS) === DownloadDestinationLockAttempt.Busy)
                val alias = executor.submit<DownloadDestinationLockAttempt> {
                    DownloadDestinationLock.tryAcquire(File(root, "./same.bin"))
                }
                check(alias.get(2, TimeUnit.SECONDS) === DownloadDestinationLockAttempt.Busy)
            } finally {
                held.close()
                executor.shutdownNow()
            }
        }
        test("different destinations can run independently") {
            val first = lease(File(root, "one.bin"))
            val second = lease(File(root, "two.bin"))
            second.close()
            first.close()
        }
        test("same-thread nested acquisition is reentrant") {
            val target = File(root, "nested.bin")
            val outer = lease(target)
            val inner = lease(target)
            inner.close()
            val nestedAgain = lease(target)
            nestedAgain.close()
            outer.close()
        }
        test("lock is released after an exception") {
            val target = File(root, "exception.bin")
            try {
                lease(target).use { throw IllegalStateException("expected test exception") }
            } catch (_: IllegalStateException) { }
            lease(target).close()
        }
        test("another thread cannot enter an active destination") {
            val target = File(root, "thread.bin")
            val held = lease(target)
            val executor = Executors.newSingleThreadExecutor()
            try {
                val future = executor.submit<DownloadDestinationLockAttempt> {
                    DownloadDestinationLock.tryAcquire(target)
                }
                check(future.get(2, TimeUnit.SECONDS) === DownloadDestinationLockAttempt.Busy)
            } finally {
                held.close()
                executor.shutdownNow()
            }
        }
        test("lease close is idempotent") {
            val target = File(root, "idempotent.bin")
            val held = lease(target)
            held.close()
            held.close()
            lease(target).close()
        }
        test("a new transfer can acquire the destination after release") {
            val target = File(root, "reacquire.bin")
            lease(target).close()
            lease(target).close()
        }
        test("OS lock file is retained and safely reused") {
            val target = File(root, "persistent.bin")
            val held = lease(target)
            val lockDirectory = File(root, ".openlink-locks")
            check(lockDirectory.isDirectory)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(target.canonicalPath.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
            val lockFile = File(lockDirectory, digest + ".lck")
            check(lockFile.isFile)
            held.close()
            check(lockFile.isFile) { "Lock inode must remain stable after release" }
            lease(target).close()
            check(lockFile.isFile)
        }
        test("symlinked lock directory is rejected fail-closed") {
            val separate = Files.createTempDirectory("openlink-lock-outside-").toFile()
            val isolated = Files.createTempDirectory("openlink-lock-symlink-").toFile()
            try {
                val link = File(isolated, ".openlink-locks")
                Files.createSymbolicLink(link.toPath(), separate.toPath())
                val result = DownloadDestinationLock.tryAcquire(File(isolated, "symlink-target.bin"))
                check(result is DownloadDestinationLockAttempt.Failed)
            } finally {
                isolated.deleteRecursively()
                separate.deleteRecursively()
            }
        }
        test("a different process cannot lock the same destination; process death releases it") {
            val target = File(root, "cross-process.bin")
            val java = File(System.getProperty("java.home"), "bin/java").absolutePath
            val process = ProcessBuilder(
                java, "-cp", System.getProperty("java.class.path"),
                "com.openlinkrf.mobile.DownloadDestinationLockTestRunnerKt",
                "hold", root.absolutePath, target.name
            ).redirectErrorStream(true).start()
            val reader = process.inputStream.bufferedReader()
            try {
                val marker = reader.readLine()
                check(marker == "LOCKED") { "Child process failed to acquire OS lock: " + marker }
                check(DownloadDestinationLock.tryAcquire(target) === DownloadDestinationLockAttempt.Busy)
            } finally {
                process.destroyForcibly()
                check(process.waitFor(5, TimeUnit.SECONDS)) { "Child process did not terminate" }
                reader.close()
            }
            lease(target).close()
        }
    } finally {
        root.deleteRecursively()
    }
    println("DownloadDestinationLockTestRunner: " + passed + "/10 PASS")
}
