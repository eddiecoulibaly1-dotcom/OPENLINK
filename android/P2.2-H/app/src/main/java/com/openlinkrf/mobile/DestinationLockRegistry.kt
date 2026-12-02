package com.openlinkrf.mobile

import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardOpenOption

internal data class DestinationLockCleanupReport(
    val inspected: Int,
    val deleted: Int,
    val active: Int,
    val failed: Int,
    val limitReached: Boolean,
    val registryBusy: Boolean = false
)

/**
 * Serializes every new per-destination lock-file open with garbage collection.
 *
 * The registry gate is held only while a per-target FileLock is opened/acquired, not for the
 * transfer lifetime. A live lease then protects its own inode. Cleanup holds the same gate and
 * deletes a hashed lock file only after acquiring that file's exclusive lock itself.
 *
 * `.registry.lck` is intentionally permanent. All new versions must use this gate before opening
 * a hashed lock file; never delete the gate file or an active per-target lock.
 */
internal object DestinationLockRegistry {
    private const val LOCK_DIRECTORY = ".openlink-locks"
    private const val REGISTRY_LOCK_FILE = ".registry.lck"
    private val hashedLockName = Regex("^[0-9a-f]{64}\\.lck$")

    private class GateLease(
        private val channel: FileChannel,
        private val lock: FileLock
    ) : AutoCloseable {
        override fun close() {
            runCatching { lock.release() }
            runCatching { channel.close() }
        }
    }

    /**
     * Runs a short lock-file open/acquire operation under the registry gate.
     * Returns null when another process is performing acquisition or bounded cleanup.
     */
    fun <T : Any> withGate(parent: File, operation: () -> T): T? {
        val gate = acquireGate(parent) ?: return null
        return gate.use { operation() }
    }

    /**
     * Deletes only stale SHA-256 lock files. Work is bounded by both directory entries visited
     * and deletions; active locks, symlinks, non-regular files and the permanent gate are skipped.
     */
    fun cleanupOrphanedLockFiles(
        destinationDirectory: File,
        maxEntries: Int = 64,
        maxDeletes: Int = 16
    ): DestinationLockCleanupReport {
        require(maxEntries in 1..256) { "maxEntries must be in 1..256" }
        require(maxDeletes in 1..64) { "maxDeletes must be in 1..64" }

        if (Files.isSymbolicLink(destinationDirectory.toPath())) {
            throw IOException("Dossier de destinations symbolique refusé pour le nettoyage.")
        }
        if (!destinationDirectory.exists()) {
            return DestinationLockCleanupReport(0, 0, 0, 0, false)
        }
        if (!destinationDirectory.isDirectory || !destinationDirectory.canRead()) {
            throw IOException("Dossier de destinations indisponible pour le nettoyage.")
        }

        val gate = acquireGate(destinationDirectory)
            ?: return DestinationLockCleanupReport(0, 0, 0, 0, false, registryBusy = true)

        gate.use {
            val parent = destinationDirectory.canonicalFile
            val lockDirectory = File(parent, LOCK_DIRECTORY)
            if (Files.isSymbolicLink(lockDirectory.toPath()) ||
                !lockDirectory.isDirectory ||
                lockDirectory.canonicalFile.parentFile?.path != parent.path
            ) {
                throw IOException("Dossier de verrous invalide pendant le nettoyage.")
            }

            var inspected = 0
            var deleted = 0
            var active = 0
            var failed = 0
            var limitReached = false

            Files.newDirectoryStream(lockDirectory.toPath()).use { entries ->
                var visited = 0
                for (path in entries) {
                    if (visited >= maxEntries) {
                        limitReached = true
                        break
                    }
                    visited++
                    val name = path.fileName?.toString() ?: continue
                    if (!hashedLockName.matches(name)) continue
                    if (deleted >= maxDeletes) {
                        limitReached = true
                        break
                    }
                    inspected++

                    if (Files.isSymbolicLink(path) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                        failed++
                        continue
                    }

                    var channel: FileChannel? = null
                    var fileLock: FileLock? = null
                    try {
                        channel = FileChannel.open(
                            path,
                            StandardOpenOption.WRITE,
                            LinkOption.NOFOLLOW_LINKS
                        )
                        if (Files.isSymbolicLink(path) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                            failed++
                            continue
                        }
                        fileLock = try {
                            channel.tryLock()
                        } catch (_: OverlappingFileLockException) {
                            null
                        }
                        if (fileLock == null) {
                            active++
                            continue
                        }
                        if (Files.isSymbolicLink(path) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                            failed++
                            continue
                        }
                        if (Files.deleteIfExists(path)) deleted++ else failed++
                    } catch (_: Exception) {
                        failed++
                    } finally {
                        runCatching { fileLock?.release() }
                        runCatching { channel?.close() }
                    }
                }
            }

            return DestinationLockCleanupReport(
                inspected = inspected,
                deleted = deleted,
                active = active,
                failed = failed,
                limitReached = limitReached
            )
        }
    }

    private fun acquireGate(parentDirectory: File): GateLease? {
        val rawParent = parentDirectory.absoluteFile
        if (Files.isSymbolicLink(rawParent.toPath())) {
            throw IOException("Dossier parent symbolique refusé pour le registre de verrous.")
        }
        if (!rawParent.exists() && !rawParent.mkdirs()) {
            throw IOException("Création du dossier parent impossible pour le registre de verrous.")
        }
        val parent = rawParent.canonicalFile
        if (!parent.isDirectory || !parent.canRead() || !parent.canWrite()) {
            throw IOException("Dossier parent indisponible pour le registre de verrous.")
        }

        val lockDirectory = File(parent, LOCK_DIRECTORY)
        if (Files.isSymbolicLink(lockDirectory.toPath())) {
            throw IOException("Dossier de verrous symbolique refusé.")
        }
        if (!lockDirectory.exists() && !lockDirectory.mkdir()) {
            throw IOException("Création du dossier de verrous impossible.")
        }
        val canonicalLockDirectory = lockDirectory.canonicalFile
        if (!canonicalLockDirectory.isDirectory ||
            canonicalLockDirectory.parentFile?.path != parent.path
        ) {
            throw IOException("Dossier de verrous hors du parent autorisé.")
        }

        val registryFile = File(canonicalLockDirectory, REGISTRY_LOCK_FILE)
        if (Files.isSymbolicLink(registryFile.toPath())) {
            throw IOException("Fichier de registre symbolique refusé.")
        }

        var channel: FileChannel? = null
        return try {
            channel = FileChannel.open(
                registryFile.toPath(),
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS
            )
            if (Files.isSymbolicLink(registryFile.toPath())) {
                throw IOException("Fichier de registre remplacé par un lien symbolique.")
            }
            val lock = try {
                channel.tryLock()
            } catch (_: OverlappingFileLockException) {
                null
            }
            if (lock == null) {
                channel.close()
                channel = null
                null
            } else {
                val heldChannel = channel
                channel = null
                GateLease(heldChannel, lock)
            }
        } catch (error: Exception) {
            runCatching { channel?.close() }
            throw error
        }
    }
}
