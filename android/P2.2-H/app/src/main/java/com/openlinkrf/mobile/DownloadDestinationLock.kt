package com.openlinkrf.mobile

import java.io.File
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock

sealed class DownloadDestinationLockAttempt {
    data class Acquired(val lease: DownloadDestinationLock.Lease) : DownloadDestinationLockAttempt()
    object Busy : DownloadDestinationLockAttempt()
    data class Failed(val reason: String) : DownloadDestinationLockAttempt()
}

internal sealed class DestinationFileLockAttempt {
    data class Acquired(val lease: PersistentDestinationFileLock) : DestinationFileLockAttempt()
    object Busy : DestinationFileLockAttempt()
    data class Failed(val reason: String) : DestinationFileLockAttempt()
}

/**
 * OS-backed exclusive lock. Hashed lock files are retained until the registry-gated cleaner
 * proves that no lease owns them. The kernel releases FileLock automatically when a process dies.
 */
internal class PersistentDestinationFileLock private constructor(
    private val channel: FileChannel,
    private val fileLock: FileLock
) : AutoCloseable {
    override fun close() {
        runCatching { fileLock.release() }
        runCatching { channel.close() }
    }

    companion object {
        fun tryAcquire(destination: File): DestinationFileLockAttempt {
            var channel: FileChannel? = null
            return try {
                val rawParent = destination.absoluteFile.parentFile
                    ?: return DestinationFileLockAttempt.Failed("Destination sans dossier parent.")
                if (Files.isSymbolicLink(rawParent.toPath())) {
                    return DestinationFileLockAttempt.Failed("Dossier de destination symbolique refusé.")
                }
                if (!rawParent.exists() && !rawParent.mkdirs()) {
                    return DestinationFileLockAttempt.Failed("Impossible de créer le dossier de verrouillage.")
                }
                val parent = rawParent.canonicalFile
                if (!parent.isDirectory || !parent.canRead() || !parent.canWrite()) {
                    return DestinationFileLockAttempt.Failed("Dossier de destination indisponible.")
                }
                val canonicalTarget = destination.canonicalFile
                if (canonicalTarget.parentFile?.path != parent.path) {
                    return DestinationFileLockAttempt.Failed("Destination symbolique ou hors du dossier autorisé.")
                }

                val lockDirectory = File(parent, ".openlink-locks")
                if (Files.isSymbolicLink(lockDirectory.toPath())) {
                    return DestinationFileLockAttempt.Failed("Dossier de verrous symbolique refusé.")
                }
                if (!lockDirectory.exists() && !lockDirectory.mkdir()) {
                    return DestinationFileLockAttempt.Failed("Impossible de créer le dossier des verrous.")
                }
                val canonicalLockDirectory = lockDirectory.canonicalFile
                if (!canonicalLockDirectory.isDirectory || canonicalLockDirectory.parentFile?.path != parent.path) {
                    return DestinationFileLockAttempt.Failed("Dossier des verrous hors du cache autorisé.")
                }

                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonicalTarget.path.toByteArray(Charsets.UTF_8))
                    .joinToString("") { byte -> "%02x".format(byte) }
                val lockFile = File(canonicalLockDirectory, digest + ".lck")
                if (Files.isSymbolicLink(lockFile.toPath())) {
                    return DestinationFileLockAttempt.Failed("Fichier de verrou symbolique refusé.")
                }
                channel = FileChannel.open(
                    lockFile.toPath(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    LinkOption.NOFOLLOW_LINKS
                )
                if (Files.isSymbolicLink(lockFile.toPath())) {
                    channel.close()
                    channel = null
                    return DestinationFileLockAttempt.Failed("Fichier de verrou remplacé par un lien symbolique.")
                }
                val acquired = try {
                    channel.tryLock()
                } catch (_: OverlappingFileLockException) {
                    null
                }
                if (acquired == null) {
                    channel.close()
                    channel = null
                    DestinationFileLockAttempt.Busy
                } else {
                    val heldChannel = channel
                    channel = null
                    DestinationFileLockAttempt.Acquired(PersistentDestinationFileLock(heldChannel, acquired))
                }
            } catch (error: Exception) {
                runCatching { channel?.close() }
                DestinationFileLockAttempt.Failed(
                    "Verrou interprocessus indisponible : " +
                        (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
                )
            }
        }
    }
}

/**
 * Canonical-path lock shared by WorkManager, UIDT and DownloadEngine, with an OS file lock
 * that also excludes another OPENLINK process. Reentrant acquisition within the same thread
 * lets Worker/JobService wrappers protect the wider budget/cache operation and the engine.
 * The kernel releases the OS lock after abrupt process death; resumable payload + ETag metadata
 * remain on disk and can be validated by DownloadResumeStore on the next attempt.
 */
object DownloadDestinationLock {
    internal class Entry(
        val lock: ReentrantLock,
        val processLock: PersistentDestinationFileLock,
        var references: Int
    )

    private val monitor = Any()
    private val entries = HashMap<String, Entry>()

    fun tryAcquire(destination: File): DownloadDestinationLockAttempt {
        val key = try {
            destination.canonicalFile.path
        } catch (error: Exception) {
            return DownloadDestinationLockAttempt.Failed(
                "Impossible de canonicaliser la destination : " + safeMessage(error)
            )
        }
        if (key.isBlank()) return DownloadDestinationLockAttempt.Failed("Destination vide.")

        val entry = synchronized(monitor) {
            val current = entries[key]
            if (current != null) {
                current.references += 1
                current
            } else {
                val parent = File(key).parentFile
                    ?: return DownloadDestinationLockAttempt.Failed("Destination sans dossier parent.")
                val gatedResult = try {
                    DestinationLockRegistry.withGate(parent) {
                        PersistentDestinationFileLock.tryAcquire(File(key))
                    }
                } catch (error: Exception) {
                    return DownloadDestinationLockAttempt.Failed(
                        "Registre de verrous indisponible : " + safeMessage(error)
                    )
                } ?: return DownloadDestinationLockAttempt.Busy
                val processLock = when (gatedResult) {
                    is DestinationFileLockAttempt.Acquired -> gatedResult.lease
                    DestinationFileLockAttempt.Busy -> return DownloadDestinationLockAttempt.Busy
                    is DestinationFileLockAttempt.Failed -> return DownloadDestinationLockAttempt.Failed(gatedResult.reason)
                }
                Entry(ReentrantLock(), processLock, 1).also { entries[key] = it }
            }
        }

        if (!entry.lock.tryLock()) {
            releaseReference(key, entry)
            return DownloadDestinationLockAttempt.Busy
        }
        return DownloadDestinationLockAttempt.Acquired(Lease(key, entry))
    }

    internal fun cleanupOrphanedLockFiles(
        directory: File,
        maxEntries: Int = 64,
        maxDeletes: Int = 16
    ): DestinationLockCleanupReport =
        DestinationLockRegistry.cleanupOrphanedLockFiles(directory, maxEntries, maxDeletes)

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
                runCatching { entry.processLock.close() }
            }
        }
    }

    private fun safeMessage(error: Throwable): String =
        (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
}
