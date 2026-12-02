package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try {
        block()
        passed++
        println("PASS: $name")
    } catch (error: Throwable) {
        System.err.println("FAIL: $name — \${error.message}")
        throw error
    }
}

private fun lease(file: File): DownloadDestinationLock.Lease =
    (DownloadDestinationLock.tryAcquire(file) as? DownloadDestinationLockAttempt.Acquired)?.lease
        ?: error("Destination lock was not acquired")

fun main() {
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
    } finally {
        root.deleteRecursively()
    }
    println("DownloadDestinationLockTestRunner: $passed/7 PASS")
}
