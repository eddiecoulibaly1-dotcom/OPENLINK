package com.openlinkrf.mobile

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.time.LocalDate
import java.util.Base64
import java.util.Properties
import java.util.UUID

internal data class PersistedBudgetReservation(
    val amountBytes: Long,
    val spentBytes: Long,
    val createdAtMillis: Long
) {
    val remainingBytes: Long get() = (amountBytes - spentBytes).coerceAtLeast(0L)
}

internal data class PersistedBudgetState(
    val dayKey: String,
    val limitBytes: Long,
    val consumedBytes: Long,
    val reservations: Map<String, PersistedBudgetReservation>
)

/**
 * Small app-private ledger with an OS file lock and atomic replacement.
 * The stable lock inode serializes writers across Android processes; the data file is replaced
 * atomically only after its temporary copy has been flushed. Corrupt or unsafe state fails closed.
 */
internal class DailyDownloadBudgetLedger(private val directory: File) {
    fun <T> transact(
        initialState: () -> PersistedBudgetState,
        operation: (PersistedBudgetState) -> Pair<PersistedBudgetState, T>
    ): Result<T> = runCatching {
        synchronized(processLock) {
            val root = ensureDirectory()
            val lockFile = File(root, LOCK_FILE)
            val stateFile = File(root, STATE_FILE)
            if (Files.isSymbolicLink(lockFile.toPath()) || Files.isSymbolicLink(stateFile.toPath())) {
                throw IOException("Lien symbolique interdit dans le registre de budget.")
            }
            FileChannel.open(
                lockFile.toPath(),
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS
            ).use { channel ->
                val fileLock = channel.lock()
                try {
                    if (Files.isSymbolicLink(stateFile.toPath())) {
                        throw IOException("Le fichier de budget est devenu un lien symbolique.")
                    }
                    val existed = stateFile.exists()
                    val current = if (existed) readState(stateFile) else initialState()
                    validate(current)
                    val (next, value) = operation(current)
                    validate(next)
                    if (!existed || next != current) writeState(root, stateFile, next)
                    value
                } finally {
                    fileLock.release()
                }
            }
        }
    }

    private fun ensureDirectory(): File {
        if (Files.isSymbolicLink(directory.toPath())) throw IOException("Dossier du registre symbolique refusé.")
        if (!directory.exists()) directory.mkdirs()
        if (Files.isSymbolicLink(directory.toPath()) || !directory.isDirectory || !directory.canRead() || !directory.canWrite()) {
            throw IOException("Dossier du registre de budget inaccessible.")
        }
        return directory.canonicalFile
    }

    private fun readState(file: File): PersistedBudgetState {
        if (!file.isFile || file.length() !in 1..MAX_FILE_BYTES) {
            throw IOException("Taille ou type du registre de budget invalide.")
        }
        val properties = Properties()
        FileInputStream(file).use(properties::load)
        if (properties.getProperty(KEY_VERSION) != VERSION) throw IOException("Version du registre de budget inconnue.")
        val day = properties.getProperty(KEY_DAY)?.also { LocalDate.parse(it) }
            ?: throw IOException("Jour du registre absent.")
        val limit = parseLong(properties, KEY_LIMIT)
        val consumed = parseLong(properties, KEY_CONSUMED)
        val reservations = linkedMapOf<String, PersistedBudgetReservation>()
        properties.stringPropertyNames().filter { it.startsWith(RESERVATION_PREFIX) && it.endsWith(AMOUNT_SUFFIX) }.forEach { amountKey ->
            if (reservations.size >= MAX_RESERVATIONS) throw IOException("Trop de réservations dans le registre.")
            val encodedId = amountKey.removePrefix(RESERVATION_PREFIX).removeSuffix(AMOUNT_SUFFIX)
            val id = try { String(Base64.getUrlDecoder().decode(encodedId), Charsets.UTF_8) }
            catch (_: IllegalArgumentException) { throw IOException("Identifiant de réservation illisible.") }
            val stem = "$RESERVATION_PREFIX$encodedId"
            val amount = parseLong(properties, amountKey)
            val spent = parseLong(properties, "$stem$SPENT_SUFFIX")
            val created = parseLong(properties, "$stem$CREATED_SUFFIX")
            if (id.isBlank() || id.length > MAX_ID_LENGTH || id in reservations) {
                throw IOException("Identifiant de réservation invalide ou dupliqué.")
            }
            reservations[id] = PersistedBudgetReservation(amount, spent, created)
        }
        return PersistedBudgetState(day, limit, consumed, reservations)
    }

    private fun writeState(root: File, stateFile: File, state: PersistedBudgetState) {
        if (Files.isSymbolicLink(stateFile.toPath())) throw IOException("Écriture vers un lien symbolique refusée.")
        val properties = Properties().apply {
            setProperty(KEY_VERSION, VERSION)
            setProperty(KEY_DAY, state.dayKey)
            setProperty(KEY_LIMIT, state.limitBytes.toString())
            setProperty(KEY_CONSUMED, state.consumedBytes.toString())
            state.reservations.toSortedMap().forEach { (id, reservation) ->
                val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(id.toByteArray(Charsets.UTF_8))
                val stem = "$RESERVATION_PREFIX$encoded"
                setProperty("$stem$AMOUNT_SUFFIX", reservation.amountBytes.toString())
                setProperty("$stem$SPENT_SUFFIX", reservation.spentBytes.toString())
                setProperty("$stem$CREATED_SUFFIX", reservation.createdAtMillis.toString())
            }
        }
        val temporary = File(root, ".budget-${UUID.randomUUID()}.tmp")
        if (!temporary.createNewFile()) throw IOException("Impossible de créer le fichier temporaire du budget.")
        try {
            FileOutputStream(temporary).use { output ->
                properties.store(output, "OPENLINK daily transfer budget")
                output.fd.sync()
            }
            Files.move(
                temporary.toPath(), stateFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun validate(state: PersistedBudgetState) {
        LocalDate.parse(state.dayKey)
        require(state.limitBytes in 0L..DailyDownloadBudgetModel.MAX_LIMIT_BYTES)
        require(state.consumedBytes in 0L..DailyDownloadBudgetModel.MAX_LIMIT_BYTES)
        require(state.reservations.size <= MAX_RESERVATIONS)
        state.reservations.forEach { (id, reservation) ->
            require(id.isNotBlank() && id.length <= MAX_ID_LENGTH)
            require(reservation.amountBytes in 1L..DailyDownloadBudgetModel.MAX_RESERVATION_BYTES)
            require(reservation.spentBytes in 0L..reservation.amountBytes)
            require(reservation.createdAtMillis > 0L)
        }
    }

    private fun parseLong(properties: Properties, key: String): Long =
        properties.getProperty(key)?.toLongOrNull() ?: throw IOException("Valeur numérique absente ou invalide: $key")

    companion object {
        private val processLock = Any()
        private const val LOCK_FILE = "budget.lock"
        private const val STATE_FILE = "budget.properties"
        private const val VERSION = "1"
        private const val KEY_VERSION = "version"
        private const val KEY_DAY = "day"
        private const val KEY_LIMIT = "limit"
        private const val KEY_CONSUMED = "consumed"
        private const val RESERVATION_PREFIX = "reservation."
        private const val AMOUNT_SUFFIX = ".amount"
        private const val SPENT_SUFFIX = ".spent"
        private const val CREATED_SUFFIX = ".created"
        private const val MAX_FILE_BYTES = 256L * 1024L
        private const val MAX_RESERVATIONS = 256
        private const val MAX_ID_LENGTH = 80
    }
}
