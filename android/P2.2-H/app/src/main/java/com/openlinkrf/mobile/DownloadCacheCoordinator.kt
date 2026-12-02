package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

sealed class DownloadCacheReservationAttempt {
    data class Acquired(val lease: DownloadCacheCoordinator.Lease) : DownloadCacheReservationAttempt()
    object Busy : DownloadCacheReservationAttempt()
    data class Rejected(val reason: String) : DownloadCacheReservationAttempt()
}
sealed class DownloadCacheCommitResult {
    data class Committed(val evictedFiles: List<File>) : DownloadCacheCommitResult()
    data class Rejected(val reason: String, val retryable: Boolean = false) : DownloadCacheCommitResult()
}

/** Process-wide logical-cache and transient-disk ledger shared by WorkManager and UIDT. */
object DownloadCacheCoordinator {
    private data class Reservation(
        val key: String, val directoryPath: String, val targetPath: String,
        val maximumBytes: Long, val initialBytes: Long, val initialLastModified: Long, val token: Any
    )
    private data class PendingTotals(
        val additionalBytes: Long, val additionalCount: Int,
        val protectedTargets: Set<String>, val remainingDiskBytes: Long
    )
    private val lock = ReentrantLock()
    private val reservations = LinkedHashMap<String, Reservation>()

    fun tryReserve(
        directory: File,
        target: File,
        maximumBytes: Long,
        availableBytes: Long = directory.usableSpace
    ): DownloadCacheReservationAttempt = lock.withLock {
        if (maximumBytes !in 1..DownloadCacheQuota.MAX_ITEM_BYTES) return@withLock DownloadCacheReservationAttempt.Rejected("Plafond de réservation cache invalide.")
        val directoryPath = canonicalPath(directory) ?: return@withLock DownloadCacheReservationAttempt.Rejected("Dossier cache non canonicalisable.")
        val targetPath = canonicalPath(target) ?: return@withLock DownloadCacheReservationAttempt.Rejected("Destination cache non canonicalisable.")
        if (!directory.isDirectory || !directory.canRead()) return@withLock DownloadCacheReservationAttempt.Rejected("Dossier cache absent ou illisible.")
        if (target.extension != "bin" || File(targetPath).parentFile?.let(::canonicalPath) != directoryPath) return@withLock DownloadCacheReservationAttempt.Rejected("Destination hors du dossier cache autorisé.")
        val key = "$directoryPath\u0000$targetPath"
        if (reservations.containsKey(key)) return@withLock DownloadCacheReservationAttempt.Busy
        val files = directory.listFiles()?.toList() ?: return@withLock DownloadCacheReservationAttempt.Rejected("Impossible de lire le contenu du cache.")
        val existing = files.firstOrNull { it.extension == "bin" && isSafePayload(it, directoryPath) && canonicalPath(it) == targetPath }
        val initialBytes = existing?.let { safePayloadLength(it, directoryPath) } ?: 0L
        val initialLastModified = existing?.lastModified() ?: 0L
        val partialBytes = safePayloadLength(DownloadResumeStore.partialFileFor(target), directoryPath)
        val totals = pendingTotals(directoryPath, null)
        val cachePlan = DownloadCacheQuota.plan(files, target, maximumBytes, totals.additionalBytes, totals.additionalCount, totals.protectedTargets)
        if (!cachePlan.allowed) return@withLock DownloadCacheReservationAttempt.Rejected("Quota cache insuffisant après prise en compte des transferts déjà réservés.")
        val diskPlan = DownloadDiskSpacePolicy.plan(
            availableBytes = availableBytes,
            maximumBytes = maximumBytes,
            existingTargetBytes = initialBytes,
            persistedPartialBytes = partialBytes,
            otherReservedRemainingBytes = totals.remainingDiskBytes
        )
        if (!diskPlan.allowed) return@withLock DownloadCacheReservationAttempt.Rejected(diskPlan.reason)
        val token = Any()
        reservations[key] = Reservation(key, directoryPath, targetPath, maximumBytes, initialBytes, initialLastModified, token)
        DownloadCacheReservationAttempt.Acquired(Lease(key, token))
    }

    class Lease internal constructor(internal val key: String, internal val token: Any) : AutoCloseable {
        private val closed = AtomicBoolean(false)
        fun commit(actualBytes: Long, onEvict: (File) -> Unit = {}): DownloadCacheCommitResult {
            if (closed.get()) return DownloadCacheCommitResult.Rejected("Réservation cache déjà fermée.")
            return commitReservation(this, actualBytes, onEvict)
        }
        internal fun markCommitted() { closed.set(true) }
        internal fun isClosed() = closed.get()
        override fun close() { if (closed.compareAndSet(false, true)) release(this) }
    }

    private fun commitReservation(lease: Lease, actualBytes: Long, onEvict: (File) -> Unit): DownloadCacheCommitResult = lock.withLock {
        val r = reservations[lease.key] ?: return@withLock DownloadCacheCommitResult.Rejected("Réservation cache expirée.")
        if (r.token !== lease.token || lease.isClosed()) return@withLock DownloadCacheCommitResult.Rejected("Réservation cache non propriétaire.")
        if (actualBytes !in 1..r.maximumBytes) return@withLock DownloadCacheCommitResult.Rejected("Taille finale hors du plafond réservé.")
        val directory = File(r.directoryPath)
        val target = File(r.targetPath)
        val files = directory.listFiles()?.toList() ?: return@withLock DownloadCacheCommitResult.Rejected("Impossible de relire le cache avant validation.", true)
        val totals = pendingTotals(r.directoryPath, r.key)
        val plan = DownloadCacheQuota.plan(files, target, actualBytes, totals.additionalBytes, totals.additionalCount, totals.protectedTargets)
        if (!plan.allowed) return@withLock DownloadCacheCommitResult.Rejected("Le quota cache a changé pendant le transfert; validation différée.")
        val evicted = mutableListOf<File>()
        for (victim in plan.evictFiles) {
            if (victim.exists() && !victim.delete()) return@withLock DownloadCacheCommitResult.Rejected("Impossible d'évincer un ancien fichier du cache.", true)
            try { onEvict(victim) } catch (_: Exception) { return@withLock DownloadCacheCommitResult.Rejected("Nettoyage des métadonnées d'éviction impossible.", true) }
            evicted += victim
        }
        reservations.remove(r.key)
        lease.markCommitted()
        DownloadCacheCommitResult.Committed(evicted)
    }

    private fun pendingTotals(directoryPath: String, excludedKey: String?): PendingTotals {
        var bytes = 0L
        var count = 0
        var remainingDiskBytes = 0L
        val protected = linkedSetOf<String>()
        reservations.values.forEach { r ->
            if (r.directoryPath != directoryPath || r.key == excludedKey) return@forEach
            protected += r.targetPath
            val current = File(r.targetPath)
            val exists = isSafePayload(current, r.directoryPath)
            val currentBytes = if (exists) safePayloadLength(current, r.directoryPath) else 0L
            val modified = if (exists) current.lastModified() else 0L
            val replaced = exists && (r.initialBytes == 0L || currentBytes != r.initialBytes || modified != r.initialLastModified)
            val baseline = when { replaced -> currentBytes; exists -> r.initialBytes; else -> 0L }
            // A larger old target must not create negative growth that offsets another reservation.
            bytes = saturatedAdd(bytes, (r.maximumBytes - baseline).coerceAtLeast(0L))
            if (!exists) count += 1

            val partial = DownloadResumeStore.partialFileFor(current)
            val partialBytes = safePayloadLength(partial, r.directoryPath)
            val targetBytesAlreadyWritten = if (replaced) currentBytes else 0L
            val consumed = maxOf(partialBytes, targetBytesAlreadyWritten).coerceAtMost(r.maximumBytes)
            remainingDiskBytes = saturatedAdd(remainingDiskBytes, r.maximumBytes - consumed)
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
    private fun release(lease: Lease) = lock.withLock {
        if (reservations[lease.key]?.token === lease.token) reservations.remove(lease.key)
    }
    private fun canonicalPath(file: File): String? = runCatching { file.canonicalPath }.getOrNull()
    private fun saturatedAdd(a: Long, b: Long): Long = try { Math.addExact(a, b) } catch (_: ArithmeticException) {
        if (b >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }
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
        // The prefix or materialized replacement has already consumed blocks; use max, never sum.
        val consumed = maxOf(persistedPartialBytes, targetBytesAlreadyWritten).coerceAtMost(maximumBytes)
        val remaining = (maximumBytes - consumed).coerceAtLeast(0L)
        val required = saturatedAdd(saturatedAdd(remaining, otherReservedRemainingBytes), safetyMarginBytes)
        // Peak overlap = old target + one full incoming representation (prefix + remainder).
        val peak = saturatedAdd(existingTargetBytes, maximumBytes)
        val allowed = availableBytes >= required
        return DownloadDiskSpacePlan(allowed, availableBytes, existingTargetBytes, persistedPartialBytes,
            targetBytesAlreadyWritten, remaining, otherReservedRemainingBytes, safetyMarginBytes,
            required, peak, if (allowed) "Espace disque suffisant." else
                "Espace disque insuffisant : $remaining octets restants, $otherReservedRemainingBytes réservés, marge $safetyMarginBytes.")
    }
    private fun saturatedAdd(a: Long, b: Long): Long = try { Math.addExact(a, b) } catch (_: ArithmeticException) { Long.MAX_VALUE }
}
