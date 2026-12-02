package com.openlinkrf.mobile

import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock

sealed class DownloadDestinationLockAttempt {
    data class Acquired(val lease: DownloadDestinationLock.Lease) : DownloadDestinationLockAttempt()
    object Busy : DownloadDestinationLockAttempt()
    data class Failed(val reason: String) : DownloadDestinationLockAttempt()
}

/**
 * Process-wide canonical-path lock shared by WorkManager, UIDT and DownloadEngine.
 * The current Worker and JobService use the app's default process (no android:process
 * override). The lock is intentionally non-persistent and is released if that process
 * dies. Reentrant acquisition lets the engine protect direct callers while Worker/UIDT
 * wrappers hold the wider lease across budget, cache metadata and eviction operations.
 */
object DownloadDestinationLock {
    internal class Entry(val lock: ReentrantLock, var references: Int)

    private val monitor = Any()
    private val entries = HashMap<String, Entry>()

    fun tryAcquire(destination: File): DownloadDestinationLockAttempt {
        val key = try {
            destination.canonicalFile.path
        } catch (error: Exception) {
            return DownloadDestinationLockAttempt.Failed(
                "Impossible de canonicaliser la destination : \${safeMessage(error)}"
            )
        }
        if (key.isBlank()) return DownloadDestinationLockAttempt.Failed("Destination vide.")

        val entry = synchronized(monitor) {
            val current = entries[key]
            if (current != null) {
                current.references += 1
                current
            } else {
                Entry(ReentrantLock(), 1).also { entries[key] = it }
            }
        }

        if (!entry.lock.tryLock()) {
            releaseReference(key, entry)
            return DownloadDestinationLockAttempt.Busy
        }
        return DownloadDestinationLockAttempt.Acquired(Lease(key, entry))
    }

    class Lease internal constructor(
        private val key: String,
        private val entry: Entry
    ) : AutoCloseable {
        private val closed = AtomicBoolean(false)
        private val ownerThread = Thread.currentThread()

        override fun close() {
            check(Thread.currentThread() === ownerThread) {
                "Le verrou de destination doit être libéré par son thread acquéreur."
            }
            if (!closed.compareAndSet(false, true)) return
            entry.lock.unlock()
            releaseReference(key, entry)
        }
    }

    private fun releaseReference(key: String, entry: Entry) {
        synchronized(monitor) {
            if (entry.references > 0) entry.references -= 1
            if (entry.references == 0 && !entry.lock.isLocked && !entry.lock.hasQueuedThreads() && entries[key] === entry) {
                entries.remove(key)
            }
        }
    }

    private fun safeMessage(error: Throwable): String =
        (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
}
