package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

sealed class DownloadCacheReservationAttempt {
    data class Acquired(val lease: DownloadCacheCoordinator.Lease) : DownloadCacheReservationAttempt()
    object Busy : DownloadCacheReservationAttempt()
    data class Rejected(val reason: String) : DownloadCacheReservationAttempt()
}
sealed class DownloadCacheCommitResult {
    data class Committed(val evictedFiles: List<File>) : DownloadCacheCommitResult()
    data class Rejected(val reason: String, val retryable: Boolean = false) : DownloadCacheCommitResult()
}

/** Durable aggregate-cache and transient-disk ledger shared across WorkManager/UIDT processes. */
object DownloadCacheCoordinator {
    private data class PendingTotals(
        val additionalBytes: Long,
        val additionalCount: Int,
        val protectedTargets: Set<String>,
        val remainingDiskBytes: Long
    )

    fun tryReserve(
        directory: File,
        target: File,
        maximumBytes: Long,
        availableBytes: Long = directory.usableSpace,
        ledgerDirectory: File = File(directory, LEDGER_DIRECTORY)
    ): DownloadCacheReservationAttempt {
        if (maximumBytes !in 1..DownloadCacheQuota.MAX_ITEM_BYTES) {
            return DownloadCacheReservationAttempt.Rejected("Plafond de réservation cache invalide.")
        }
        if (Files.isSymbolicLink(directory.toPath()) || Files.isSymbolicLink(target.toPath())) {
            return DownloadCacheReservationAttempt.Rejected("Dossier ou destination cache symbolique refusé.")
        }
        val directoryPath = canonicalPath(directory)
            ?: return DownloadCacheReservationAttempt.Rejected("Dossier cache non canonicalisable.")
        val targetPath = canonicalPath(target)
            ?: return DownloadCacheReservationAttempt.Rejected("Destination cache non canonicalisable.")
        if (!directory.isDirectory || !directory.canRead() || !directory.canWrite()) {
            return DownloadCacheReservationAttempt.Rejected("Dossier cache absent, illisible ou non inscriptible.")
        }
        if (target.extension != "bin" || File(targetPath).parentFile?.let(::canonicalPath) != directoryPath) {
            return DownloadCacheReservationAttempt.Rejected("Destination hors du dossier cache autorisé.")
        }
        // Bounded lock-file maintenance shares the same registry gate as new acquisitions.
        // Gate contention skips this maintenance pass; active destination locks are never deleted.
        try {
            DownloadDestinationLock.cleanupOrphanedLockFiles(directory, maxEntries = 32, maxDeletes = 16)
        } catch (error: Exception) {
            return DownloadCacheReservationAttempt.Rejected(
                "Nettoyage des verrous cache refusé : " +
                    (error.message ?: error.javaClass.simpleName).take(120).replace('\n', ' ')
            )
        }
        val key = "$directoryPath\u0000$targetPath"
        val initialFiles = directory.listFiles()?.toList()
            ?: return DownloadCacheReservationAttempt.Rejected("Impossible de lire le contenu du cache.")
        val initialTarget = initialFiles.firstOrNull {
            it.extension == "bin" && isSafePayload(it, directoryPath) && canonicalPath(it) == targetPath
        }
        val initialBytes = initialTarget?.let { safePayloadLength(it, directoryPath) } ?: 0L
        val initialLastModified = initialTarget?.lastModified() ?: 0L
        val reservation = PersistedCacheReservation(
            id = UUID.randomUUID().toString(),
            key = key,
            directoryPath = directoryPath,
            targetPath = targetPath,
            maximumBytes = maximumBytes,
            initialBytes = initialBytes,
            initialLastModified = initialLastModified,
            createdAtMillis = System.currentTimeMillis().coerceAtLeast(1L)
        )
        val ledger = ledgerFor(ledgerDirectory)
        return when (val result = ledger.reserve(reservation) { active ->
            if (Files.isSymbolicLink(target.toPath())) return@reserve "La destination cache est devenue un lien symbolique."
            val files = directory.listFiles()?.toList()
                ?: return@reserve "Impossible de relire le contenu du cache."
            val currentTarget = files.firstOrNull {
                it.extension == "bin" && isSafePayload(it, directoryPath) && canonicalPath(it) == targetPath
            }
            val currentBytes = currentTarget?.let { safePayloadLength(it, directoryPath) } ?: 0L
            val currentModified = currentTarget?.lastModified() ?: 0L
            if (currentBytes != initialBytes || currentModified != initialLastModified) {
                return@reserve "La destination cache a changé pendant la réservation; réessayez."
            }
            val partialBytes = safePayloadLength(DownloadResumeStore.partialFileFor(target), directoryPath)
            val totals = pendingTotals(directoryPath, active, null)
            val cachePlan = DownloadCacheQuota.plan(
                files, target, maximumBytes, totals.additionalBytes, totals.additionalCount, totals.protectedTargets
            )
            if (!cachePlan.allowed) {
                "Quota cache insuffisant après prise en compte des réservations actives."
            } else {
                val diskPlan = DownloadDiskSpacePolicy.plan(
                    availableBytes = availableBytes,
                    maximumBytes = maximumBytes,
                    existingTargetBytes = initialBytes,
                    persistedPartialBytes = partialBytes,
                    otherReservedRemainingBytes = totals.remainingDiskBytes
                )
                if (diskPlan.allowed) null else diskPlan.reason
            }
        }) {
            is CacheReservationAcquireResult.Acquired -> DownloadCacheReservationAttempt.Acquired(
                Lease(ledger, result.handle, reservation)
            )
            CacheReservationAcquireResult.Busy -> DownloadCacheReservationAttempt.Busy
            is CacheReservationAcquireResult.Rejected -> DownloadCacheReservationAttempt.Rejected(result.reason)
        }
    }

    class Lease internal constructor(
        internal val ledger: DownloadCacheReservationLedger,
        internal val handle: CacheReservationHandle,
        internal val reservation: PersistedCacheReservation
    ) : AutoCloseable {
        private val closed = AtomicBoolean(false)

        fun commit(actualBytes: Long, onEvict: (File) -> Unit = {}): DownloadCacheCommitResult {
            if (closed.get()) return DownloadCacheCommitResult.Rejected("Réservation cache déjà fermée.")
            return commitReservation(this, actualBytes, onEvict)
        }

        internal fun markCommitted() {
            if (closed.compareAndSet(false, true)) handle.close()
        }

        internal fun isClosed() = closed.get()

        override fun close() {
            if (closed.compareAndSet(false, true)) ledger.release(handle)
        }
    }

    private fun commitReservation(
        lease: Lease,
        actualBytes: Long,
        onEvict: (File) -> Unit
    ): DownloadCacheCommitResult {
        val result = lease.ledger.update { active ->
            val current = active.firstOrNull { it.id == lease.reservation.id }
                ?: return@update active to DownloadCacheCommitResult.Rejected("Réservation cache absente ou expirée.")
            if (lease.isClosed()) {
                return@update active to DownloadCacheCommitResult.Rejected("Réservation cache déjà fermée.")
            }
            if (actualBytes !in 1..current.maximumBytes) {
                return@update active to DownloadCacheCommitResult.Rejected("Taille finale hors du plafond réservé.")
            }
            val directory = File(current.directoryPath)
            val target = File(current.targetPath)
            val files = directory.listFiles()?.toList()
                ?: return@update active to DownloadCacheCommitResult.Rejected("Impossible de relire le cache avant validation.", true)
            val totals = pendingTotals(current.directoryPath, active, current.id)
            val plan = DownloadCacheQuota.plan(
                files, target, actualBytes, totals.additionalBytes, totals.additionalCount, totals.protectedTargets
            )
            if (!plan.allowed) {
                return@update active to DownloadCacheCommitResult.Rejected("Le quota cache a changé pendant le transfert; validation différée.")
            }
            val evicted = mutableListOf<File>()
            for (victim in plan.evictFiles) {
                if (victim.exists() && !victim.delete()) {
                    return@update active to DownloadCacheCommitResult.Rejected("Impossible d'évincer un ancien fichier du cache.", true)
                }
                try {
                    onEvict(victim)
                } catch (_: Exception) {
                    return@update active to DownloadCacheCommitResult.Rejected("Nettoyage des métadonnées d'éviction impossible.", true)
                }
                evicted += victim
            }
            active.filterNot { it.id == current.id } to DownloadCacheCommitResult.Committed(evicted)
        }
        val commitResult = result.getOrElse {
            return DownloadCacheCommitResult.Rejected(it.message ?: "Registre cache inaccessible; validation différée.", true)
        }
        if (commitResult is DownloadCacheCommitResult.Committed) lease.markCommitted()
        return commitResult
    }

    private fun ledgerFor(ledgerDirectory: File): DownloadCacheReservationLedger =
        DownloadCacheReservationLedger(ledgerDirectory)

    private fun pendingTotals(
        directoryPath: String,
        reservations: List<PersistedCacheReservation>,
        excludedId: String?
    ): PendingTotals {
        var bytes = 0L
        var count = 0
        var remainingDiskBytes = 0L
        val protected = linkedSetOf<String>()
        reservations.forEach { reservation ->
            if (reservation.directoryPath != directoryPath || reservation.id == excludedId) return@forEach
            protected += reservation.targetPath
            val current = File(reservation.targetPath)
            val exists = isSafePayload(current, reservation.directoryPath)
            val currentBytes = if (exists) safePayloadLength(current, reservation.directoryPath) else 0L
            val modified = if (exists) current.lastModified() else 0L
            val replaced = exists && (
                reservation.initialBytes == 0L ||
                    currentBytes != reservation.initialBytes ||
                    modified != reservation.initialLastModified
                )
            val baseline = when {
                replaced -> currentBytes
                exists -> reservation.initialBytes
                else -> 0L
            }
            bytes = saturatedAdd(bytes, (reservation.maximumBytes - baseline).coerceAtLeast(0L))
            if (!exists) count += 1

            val partial = DownloadResumeStore.partialFileFor(current)
            val partialBytes = safePayloadLength(partial, reservation.directoryPath)
            val targetBytesAlreadyWritten = if (replaced) currentBytes else 0L
            val consumed = maxOf(partialBytes, targetBytesAlreadyWritten).coerceAtMost(reservation.maximumBytes)
            remainingDiskBytes = saturatedAdd(remainingDiskBytes, reservation.maximumBytes - consumed)
        }
        return PendingTotals(bytes, count, protected, remainingDiskBytes)
    }

    private fun isSafePayload(file: File, directoryPath: String): Boolean {
        if (!file.isFile || Files.isSymbolicLink(file.toPath())) return false
        val path = canonicalPath(file) ?: return false
        return File(path).parent == directoryPath
    }

    private fun safePayloadLength(file: File, directoryPath: String): Long =
        if (isSafePayload(file, directoryPath)) file.length().coerceAtLeast(0L) else 0L

    private fun canonicalPath(file: File): String? = runCatching { file.canonicalPath }.getOrNull()

    private fun saturatedAdd(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (_: ArithmeticException) {
        if (b >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }

    private const val LEDGER_DIRECTORY = ".openlink-cache-ledger"
}

/** Preflight model for transient disk use while an old target and a resumable replacement coexist. */
data class DownloadDiskSpacePlan(
    val allowed: Boolean, val availableBytes: Long, val existingTargetBytes: Long,
    val persistedPartialBytes: Long, val targetBytesAlreadyWritten: Long, val remainingBytes: Long,
    val otherReservedRemainingBytes: Long, val safetyMarginBytes: Long,
    val requiredAvailableBytes: Long, val projectedPeakBytes: Long, val reason: String
)

object DownloadDiskSpacePolicy {
    const val DEFAULT_SAFETY_MARGIN_BYTES = 16L * 1024 * 1024
    fun plan(
        availableBytes: Long, maximumBytes: Long, existingTargetBytes: Long, persistedPartialBytes: Long,
        targetBytesAlreadyWritten: Long = 0L,
        otherReservedRemainingBytes: Long = 0L,
        safetyMarginBytes: Long = DEFAULT_SAFETY_MARGIN_BYTES
    ): DownloadDiskSpacePlan {
        if (availableBytes < 0L || maximumBytes !in 1L..DownloadCacheQuota.MAX_ITEM_BYTES ||
            existingTargetBytes < 0L || persistedPartialBytes < 0L || targetBytesAlreadyWritten < 0L ||
            otherReservedRemainingBytes < 0L || safetyMarginBytes < 0L) {
            return DownloadDiskSpacePlan(false, availableBytes, existingTargetBytes, persistedPartialBytes,
                targetBytesAlreadyWritten, 0L, otherReservedRemainingBytes, safetyMarginBytes,
                Long.MAX_VALUE, 0L, "Paramètres d'espace disque invalides; réservation refusée.")
        }
        val consumed = maxOf(persistedPartialBytes, targetBytesAlreadyWritten).coerceAtMost(maximumBytes)
        val remaining = (maximumBytes - consumed).coerceAtLeast(0L)
        val required = saturatedAdd(saturatedAdd(remaining, otherReservedRemainingBytes), safetyMarginBytes)
        val peak = saturatedAdd(existingTargetBytes, maximumBytes)
        val allowed = availableBytes >= required
        return DownloadDiskSpacePlan(allowed, availableBytes, existingTargetBytes, persistedPartialBytes,
            targetBytesAlreadyWritten, remaining, otherReservedRemainingBytes, safetyMarginBytes,
            required, peak, if (allowed) "Espace disque suffisant." else
                "Espace disque insuffisant : $remaining octets restants, $otherReservedRemainingBytes réservés, marge $safetyMarginBytes.")
    }
    private fun saturatedAdd(a: Long, b: Long): Long = try { Math.addExact(a, b) } catch (_: ArithmeticException) { Long.MAX_VALUE }
}
