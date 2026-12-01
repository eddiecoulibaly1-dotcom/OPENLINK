package com.openlinkrf.mobile

/** Pure model for a local daily payload-byte budget. It counts OPENLINK file-body bytes only. */
data class BudgetReservation(val amountBytes: Long, val spentBytes: Long = 0L) {
    val remainingBytes: Long get() = amountBytes - spentBytes
}

data class DailyBudgetSnapshot(
    val dayKey: String,
    val limitBytes: Long,
    val consumedBytes: Long,
    val reservations: Map<String, BudgetReservation> = emptyMap()
) {
    val reservedBytes: Long get() = reservations.values.sumOf { it.remainingBytes }
    val remainingBytes: Long get() = (limitBytes - consumedBytes - reservedBytes).coerceAtLeast(0L)
}

sealed class BudgetOperation {
    data class Accepted(val snapshot: DailyBudgetSnapshot) : BudgetOperation()
    data class Rejected(val reason: String, val snapshot: DailyBudgetSnapshot) : BudgetOperation()
}

object DailyDownloadBudgetModel {
    const val DEFAULT_LIMIT_BYTES = 50L * 1024 * 1024
    const val MAX_LIMIT_BYTES = 1024L * 1024 * 1024
    const val MAX_RESERVATION_BYTES = 25L * 1024 * 1024

    fun rollover(snapshot: DailyBudgetSnapshot, todayKey: String, configuredLimit: Long): DailyBudgetSnapshot {
        val safeLimit = configuredLimit.coerceIn(0L, MAX_LIMIT_BYTES)
        return if (snapshot.dayKey == todayKey && snapshot.limitBytes == safeLimit) snapshot
        else DailyBudgetSnapshot(todayKey, safeLimit, if (snapshot.dayKey == todayKey) snapshot.consumedBytes else 0L,
            if (snapshot.dayKey == todayKey) snapshot.reservations else emptyMap())
    }

    fun reserve(snapshot: DailyBudgetSnapshot, id: String, amountBytes: Long): BudgetOperation {
        if (id.isBlank() || id.length > 80) return BudgetOperation.Rejected("Reservation ID invalide.", snapshot)
        if (amountBytes !in 1..MAX_RESERVATION_BYTES) return BudgetOperation.Rejected("Réservation hors limites (1 à 25 MiB).", snapshot)
        if (id in snapshot.reservations) return BudgetOperation.Rejected("Réservation déjà existante.", snapshot)
        if (amountBytes > snapshot.remainingBytes) return BudgetOperation.Rejected("Budget journalier disponible insuffisant.", snapshot)
        return BudgetOperation.Accepted(snapshot.copy(reservations = snapshot.reservations + (id to BudgetReservation(amountBytes))))
    }

    fun charge(snapshot: DailyBudgetSnapshot, id: String, deltaBytes: Long): BudgetOperation {
        if (deltaBytes < 0) return BudgetOperation.Rejected("Delta négatif refusé.", snapshot)
        val reservation = snapshot.reservations[id] ?: return BudgetOperation.Rejected("Réservation absente.", snapshot)
        if (deltaBytes == 0L) return BudgetOperation.Accepted(snapshot)
        if (snapshot.consumedBytes + snapshot.reservedBytes > snapshot.limitBytes ||
            deltaBytes > reservation.remainingBytes || deltaBytes > snapshot.limitBytes - snapshot.consumedBytes)
            return BudgetOperation.Rejected("Charge supérieure à la réservation ou au budget.", snapshot)
        val updated = reservation.copy(spentBytes = reservation.spentBytes + deltaBytes)
        return BudgetOperation.Accepted(snapshot.copy(consumedBytes = snapshot.consumedBytes + deltaBytes,
            reservations = snapshot.reservations + (id to updated)))
    }

    fun release(snapshot: DailyBudgetSnapshot, id: String): DailyBudgetSnapshot =
        snapshot.copy(reservations = snapshot.reservations - id)
}
