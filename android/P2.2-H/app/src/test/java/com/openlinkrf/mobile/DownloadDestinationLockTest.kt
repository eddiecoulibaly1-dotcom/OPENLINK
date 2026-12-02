package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadDestinationLockTest {
    private fun root(): File = Files.createTempDirectory("openlink-lock-junit-").toFile()

    private fun acquire(file: File): DownloadDestinationLock.Lease =
        (DownloadDestinationLock.tryAcquire(file) as? DownloadDestinationLockAttempt.Acquired)?.lease
            ?: error("Expected destination lock acquisition")

    private fun lockFile(root: File, target: File): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(target.canonicalPath.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
        return File(File(root, ".openlink-locks"), "$digest.lck")
    }

    @Test
    fun sameCanonicalPathIsExclusiveAcrossThreads() {
        val directory = root()
        val target = File(directory, "same.bin")
        val held = acquire(target)
        val executor = Executors.newSingleThreadExecutor()
        try {
            assertSame(DownloadDestinationLockAttempt.Busy,
                executor.submit<DownloadDestinationLockAttempt> { DownloadDestinationLock.tryAcquire(target) }
                    .get(2, TimeUnit.SECONDS))
            assertSame(DownloadDestinationLockAttempt.Busy,
                executor.submit<DownloadDestinationLockAttempt> { DownloadDestinationLock.tryAcquire(File(directory, "./same.bin")) }
                    .get(2, TimeUnit.SECONDS))
        } finally {
            held.close()
            executor.shutdownNow()
            directory.deleteRecursively()
        }
    }

    @Test
    fun differentDestinationsDoNotBlockEachOther() {
        val directory = root()
        try {
            val first = acquire(File(directory, "one.bin"))
            val second = acquire(File(directory, "two.bin"))
            second.close()
            first.close()
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun sameThreadNestedAcquisitionIsReentrant() {
        val directory = root()
        try {
            val target = File(directory, "nested.bin")
            val outer = acquire(target)
            val inner = acquire(target)
            inner.close()
            acquire(target).close()
            outer.close()
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun leaseIsReleasedWhenCallerThrowsAndCloseIsIdempotent() {
        val directory = root()
        val target = File(directory, "exception.bin")
        try {
            val held = acquire(target)
            try { held.use { throw IllegalStateException("expected") } } catch (_: IllegalStateException) { }
            val next = acquire(target)
            next.close()
            next.close()
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun anotherThreadCannotEnterUntilTheLeaseIsReleased() {
        val directory = root()
        val target = File(directory, "thread.bin")
        val held = acquire(target)
        val executor = Executors.newSingleThreadExecutor()
        try {
            val future = executor.submit<DownloadDestinationLockAttempt> { DownloadDestinationLock.tryAcquire(target) }
            assertSame(DownloadDestinationLockAttempt.Busy, future.get(2, TimeUnit.SECONDS))
        } finally {
            held.close()
            executor.shutdownNow()
            directory.deleteRecursively()
        }
    }

    @Test
    fun releasedDestinationCanBeAcquiredAgain() {
        val directory = root()
        try {
            val target = File(directory, "reacquire.bin")
            acquire(target).close()
            acquire(target).close()
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun osLockFileIsRetainedAfterRelease() {
        val directory = root()
        try {
            val target = File(directory, "persistent.bin")
            val held = acquire(target)
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(target.canonicalPath.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
            val lockFile = File(File(directory, ".openlink-locks"), digest + ".lck")
            assertTrue(lockFile.isFile)
            held.close()
            assertTrue(lockFile.isFile)
            acquire(target).close()
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun symlinkedLockDirectoryFailsClosed() {
        val directory = root()
        val outside = root()
        try {
            Files.createSymbolicLink(File(directory, ".openlink-locks").toPath(), outside.toPath())
            val result = DownloadDestinationLock.tryAcquire(File(directory, "symlink-target.bin"))
            assertTrue(result is DownloadDestinationLockAttempt.Failed)
            assertTrue(runCatching {
                DownloadDestinationLock.cleanupOrphanedLockFiles(directory, 4, 4)
            }.isFailure)
        } finally {
            directory.deleteRecursively()
            outside.deleteRecursively()
        }
    }

    @Test
    fun orphanLockCleanupDeletesOnlyUnlockedFiles() {
        val directory = root()
        val stale = File(directory, "stale.bin")
        val active = File(directory, "active.bin")
        acquire(stale).close()
        val activeLease = acquire(active)
        try {
            val report = DownloadDestinationLock.cleanupOrphanedLockFiles(directory, 32, 16)
            assertEquals(1, report.deleted)
            assertEquals(1, report.active)
            assertEquals(0, report.failed)
            assertFalse(lockFile(directory, stale).exists())
            assertTrue(lockFile(directory, active).isFile)
            assertTrue(File(File(directory, ".openlink-locks"), ".registry.lck").isFile)
        } finally {
            activeLease.close()
        }
        val after = DownloadDestinationLock.cleanupOrphanedLockFiles(directory, 32, 16)
        assertEquals(1, after.deleted)
        assertFalse(lockFile(directory, active).exists())
        directory.deleteRecursively()
    }

    @Test
    fun orphanLockCleanupIsBoundedAndCanContinue() {
        val root = root()
        val directory = File(root, "bounded").apply { mkdir() }
        val targets = (1..5).map { File(directory, "batch-$it.bin") }
        targets.forEach { acquire(it).close() }
        val first = DownloadDestinationLock.cleanupOrphanedLockFiles(directory, 3, 2)
        assertEquals(2, first.deleted)
        assertTrue(first.limitReached)
        var deleted = first.deleted
        var passes = 0
        var pending = true
        while (passes++ < 5 && pending) {
            val next = DownloadDestinationLock.cleanupOrphanedLockFiles(directory, 3, 2)
            deleted += next.deleted
            pending = next.limitReached
        }
        assertEquals(5, deleted)
        assertTrue(targets.none { lockFile(directory, it).exists() })
        root.deleteRecursively()
    }


}
