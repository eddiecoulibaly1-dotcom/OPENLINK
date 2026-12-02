package com.openlinkrf.mobile

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.util.Base64
import java.util.Properties
import java.util.UUID

internal data class PersistedCacheReservation(
    val id: String,
    val key: String,
    val directoryPath: String,
    val targetPath: String,
    val maximumBytes: Long,
    val initialBytes: Long,
    val initialLastModified: Long,
    val createdAtMillis: Long
)

internal class CacheReservationHandle internal constructor(
    val id: String,
    private val channel: FileChannel,
    private val fileLock: FileLock
) : AutoCloseable {
    private var closed = false
    @Synchronized override fun close() {
        if (closed) return
        closed = true
        runCatching { fileLock.release() }
        runCatching { channel.close() }
    }
}

internal sealed class CacheReservationAcquireResult {
    data class Acquired(val handle: CacheReservationHandle) : CacheReservationAcquireResult()
    object Busy : CacheReservationAcquireResult()
    data class Rejected(val reason: String) : CacheReservationAcquireResult()
}

/**
 * Durable aggregate cache-reservation ledger. A stable global lock serializes transactions;
 * a second OS lock is held for each live reservation. If a process dies, the kernel releases
 * its per-reservation lock and the next transaction safely prunes that stale record.
 */
internal class DownloadCacheReservationLedger(private val directory: File) {
    fun reserve(
        reservation: PersistedCacheReservation,
        evaluate: (List<PersistedCacheReservation>) -> String?
    ): CacheReservationAcquireResult {
        var acquired: CacheReservationHandle? = null
        val result = transact { root, current ->
            if (current.values.any { it.key == reservation.key }) {
                current to CacheReservationAcquireResult.Busy
            } else {
                val handle = acquireReservationLock(root, reservation.key, reservation.id)
                if (handle == null) {
                    current to CacheReservationAcquireResult.Busy
                } else {
                    acquired = handle
                    val reason = evaluate(current.values.toList())
                    if (reason != null) {
                        current to CacheReservationAcquireResult.Rejected(reason)
                    } else {
                        (current + (reservation.id to reservation)) to CacheReservationAcquireResult.Acquired(handle)
                    }
                }
            }
        }
        val value = result.getOrElse {
            acquired?.close()
            return CacheReservationAcquireResult.Rejected(it.message ?: "Registre cache inaccessible; réservation refusée.")
        }
        if (value !is CacheReservationAcquireResult.Acquired) acquired?.close()
        return value
    }

    fun snapshot(): Result<List<PersistedCacheReservation>> =
        transact { _, current -> current to current.values.toList() }

    fun <T> update(
        operation: (List<PersistedCacheReservation>) -> Pair<List<PersistedCacheReservation>, T>
    ): Result<T> = transact { _, current ->
        val (next, value) = operation(current.values.toList())
        next.associateBy(PersistedCacheReservation::id) to value
    }

    fun release(handle: CacheReservationHandle): Result<Unit> {
        return try {
            update { current -> current.filterNot { it.id == handle.id } to Unit }
        } finally {
            handle.close()
        }
    }

    private fun <T> transact(
        operation: (File, Map<String, PersistedCacheReservation>) -> Pair<Map<String, PersistedCacheReservation>, T>
    ): Result<T> = runCatching {
        synchronized(processLock) {
            val root = ensureDirectory()
            val lockFile = File(root, GLOBAL_LOCK_FILE)
            val stateFile = File(root, STATE_FILE)
            if (Files.isSymbolicLink(lockFile.toPath()) || Files.isSymbolicLink(stateFile.toPath())) {
                throw IOException("Lien symbolique interdit dans le registre de cache.")
            }
            FileChannel.open(
                lockFile.toPath(),
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS
            ).use { channel ->
                val globalLock = channel.lock()
                try {
                    val stored = if (stateFile.exists()) readState(stateFile) else emptyMap()
                    val active = pruneStale(root, stored)
                    val (next, value) = operation(root, active)
                    validate(next)
                    if (next != stored) writeState(root, stateFile, next)
                    value
                } finally {
                    globalLock.release()
                }
            }
        }
    }

    private fun ensureDirectory(): File {
        if (Files.isSymbolicLink(directory.toPath())) throw IOException("Dossier du registre cache symbolique refusé.")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Création du registre cache impossible.")
        if (Files.isSymbolicLink(directory.toPath()) || !directory.isDirectory || !directory.canRead() || !directory.canWrite()) {
            throw IOException("Dossier du registre cache inaccessible.")
        }
        return directory.canonicalFile
    }

    private fun pruneStale(
        root: File,
        stored: Map<String, PersistedCacheReservation>
    ): Map<String, PersistedCacheReservation> {
        val active = linkedMapOf<String, PersistedCacheReservation>()
        stored.values.forEach { reservation ->
            val probe = acquireReservationLock(root, reservation.key, reservation.id)
            if (probe == null) {
                active[reservation.id] = reservation
            } else {
                // No owner holds this lock: the persisted record survived a process death.
                probe.close()
            }
        }
        return active
    }

    private fun acquireReservationLock(root: File, key: String, handleId: String): CacheReservationHandle? {
        val lockDirectory = File(root, LOCK_DIRECTORY)
        if (Files.isSymbolicLink(lockDirectory.toPath())) throw IOException("Dossier de verrous cache symbolique refusé.")
        if (!lockDirectory.exists() && !lockDirectory.mkdirs()) throw IOException("Création du dossier de verrous cache impossible.")
        if (!lockDirectory.isDirectory || Files.isSymbolicLink(lockDirectory.toPath())) {
            throw IOException("Dossier de verrous cache invalide.")
        }
        val lockFile = File(lockDirectory, sha256(key) + ".lck")
        if (Files.isSymbolicLink(lockFile.toPath())) throw IOException("Fichier de verrou cache symbolique refusé.")
        val channel = FileChannel.open(
            lockFile.toPath(),
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE,
            LinkOption.NOFOLLOW_LINKS
        )
        val lock = try {
            channel.tryLock()
        } catch (_: OverlappingFileLockException) {
            null
        } catch (error: Throwable) {
            channel.close()
            throw error
        }
        if (lock == null) {
            channel.close()
            return null
        }
        return CacheReservationHandle(handleId, channel, lock)
    }

    private fun readState(file: File): Map<String, PersistedCacheReservation> {
        if (!file.isFile || Files.isSymbolicLink(file.toPath()) || file.length() !in 1..MAX_FILE_BYTES) {
            throw IOException("Taille ou type du registre cache invalide.")
        }
        val properties = Properties()
        FileInputStream(file).use(properties::load)
        if (properties.getProperty(KEY_VERSION) != VERSION) throw IOException("Version du registre cache inconnue.")
        val reservations = linkedMapOf<String, PersistedCacheReservation>()
        properties.stringPropertyNames().filter { it.startsWith(RECORD_PREFIX) && it.endsWith(ID_SUFFIX) }.forEach { idKey ->
            if (reservations.size >= MAX_RESERVATIONS) throw IOException("Trop de réservations cache persistées.")
            val encodedId = idKey.removePrefix(RECORD_PREFIX).removeSuffix(ID_SUFFIX)
            val id = decode(encodedId)
            val stem = "$RECORD_PREFIX$encodedId"
            if (decode(required(properties, "$stem$ID_SUFFIX")) != id) {
                throw IOException("Identifiant de réservation cache incohérent.")
            }
            val record = PersistedCacheReservation(
                id = id,
                key = decode(required(properties, "$stem$KEY_SUFFIX")),
                directoryPath = decode(required(properties, "$stem$DIRECTORY_SUFFIX")),
                targetPath = decode(required(properties, "$stem$TARGET_SUFFIX")),
                maximumBytes = number(properties, "$stem$MAXIMUM_SUFFIX"),
                initialBytes = number(properties, "$stem$INITIAL_SUFFIX"),
                initialLastModified = number(properties, "$stem$MODIFIED_SUFFIX"),
                createdAtMillis = number(properties, "$stem$CREATED_SUFFIX")
            )
            if (reservations.put(id, record) != null) throw IOException("Identifiant de réservation cache dupliqué.")
        }
        validate(reservations)
        return reservations
    }

    private fun writeState(
        root: File,
        stateFile: File,
        reservations: Map<String, PersistedCacheReservation>
    ) {
        if (Files.isSymbolicLink(stateFile.toPath())) throw IOException("Écriture du registre cache vers un lien symbolique refusée.")
        val properties = Properties().apply {
            setProperty(KEY_VERSION, VERSION)
            reservations.toSortedMap().forEach { (id, record) ->
                val stem = "$RECORD_PREFIX${encode(id)}"
                setProperty("$stem$ID_SUFFIX", encode(id))
                setProperty("$stem$KEY_SUFFIX", encode(record.key))
                setProperty("$stem$DIRECTORY_SUFFIX", encode(record.directoryPath))
                setProperty("$stem$TARGET_SUFFIX", encode(record.targetPath))
                setProperty("$stem$MAXIMUM_SUFFIX", record.maximumBytes.toString())
                setProperty("$stem$INITIAL_SUFFIX", record.initialBytes.toString())
                setProperty("$stem$MODIFIED_SUFFIX", record.initialLastModified.toString())
                setProperty("$stem$CREATED_SUFFIX", record.createdAtMillis.toString())
            }
        }
        val temporary = File(root, ".cache-${UUID.randomUUID()}.tmp")
        if (!temporary.createNewFile()) throw IOException("Création du fichier temporaire cache impossible.")
        try {
            FileOutputStream(temporary).use { output ->
                properties.store(output, "OPENLINK aggregate cache reservations")
                output.fd.sync()
            }
            Files.move(temporary.toPath(), stateFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun validate(reservations: Map<String, PersistedCacheReservation>) {
        require(reservations.size <= MAX_RESERVATIONS)
        reservations.forEach { (id, record) ->
            require(id == record.id && id.length == 36)
            require(record.key == "${record.directoryPath}\u0000${record.targetPath}")
            require(record.directoryPath.isNotBlank() && record.targetPath.isNotBlank())
            require(File(record.targetPath).parent == record.directoryPath)
            require(File(record.directoryPath).canonicalPath == record.directoryPath)
            require(File(record.targetPath).canonicalPath == record.targetPath)
            require(!Files.isSymbolicLink(File(record.directoryPath).toPath()))
            require(!Files.isSymbolicLink(File(record.targetPath).toPath()))
            require(File(record.targetPath).name.endsWith(".bin"))
            require(record.maximumBytes in 1L..DownloadCacheQuota.MAX_ITEM_BYTES)
            require(record.initialBytes >= 0L && record.initialLastModified >= 0L && record.createdAtMillis > 0L)
        }
    }

    private fun required(properties: Properties, key: String): String =
        properties.getProperty(key) ?: throw IOException("Champ absent dans le registre cache: $key")

    private fun number(properties: Properties, key: String): Long =
        required(properties, key).toLongOrNull() ?: throw IOException("Valeur numérique invalide dans le registre cache: $key")

    private fun encode(value: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decode(value: String): String = try {
        String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
    } catch (_: IllegalArgumentException) {
        throw IOException("Champ Base64 invalide dans le registre cache.")
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    companion object {
        private val processLock = Any()
        private const val GLOBAL_LOCK_FILE = "cache.lock"
        private const val STATE_FILE = "reservations.properties"
        private const val LOCK_DIRECTORY = "locks"
        private const val VERSION = "1"
        private const val KEY_VERSION = "version"
        private const val RECORD_PREFIX = "reservation."
        private const val ID_SUFFIX = ".id"
        private const val KEY_SUFFIX = ".key"
        private const val DIRECTORY_SUFFIX = ".directory"
        private const val TARGET_SUFFIX = ".target"
        private const val MAXIMUM_SUFFIX = ".maximum"
        private const val INITIAL_SUFFIX = ".initial"
        private const val MODIFIED_SUFFIX = ".modified"
        private const val CREATED_SUFFIX = ".created"
        private const val MAX_FILE_BYTES = 512L * 1024L
        private const val MAX_RESERVATIONS = 128
    }
}
