package com.openlinkrf.mobile

import android.content.Context
import java.io.File
import java.time.LocalDate

/** Durable local budget ledger. File locking makes updates atomic across app processes. */
class DailyDownloadBudgetStore(context: Context) {
    private val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
    private val ledger = DailyDownloadBudgetLedger(File(context.filesDir, LEDGER_DIRECTORY))

    fun snapshot(): DailyBudgetSnapshot {
        val day = todayKey()
        return transact { state ->
            val cleaned = cleanupStale(normalizeDay(state, day), System.currentTimeMillis())
            cleaned to cleaned.toSnapshot()
        } ?: DailyBudgetSnapshot(day, 0L, 0L)
    }

    fun configureLimit(limitBytes: Long): Boolean {
        if (limitBytes !in 0L..DailyDownloadBudgetModel.MAX_LIMIT_BYTES) return false
        val day = todayKey()
        return transact { original ->
            val state = cleanupStale(normalizeDay(original, day), System.currentTimeMillis())
            val reserved = state.reservations.values.fold(0L) { total, item -> saturatedAdd(total, item.remainingBytes) }
            val committed = saturatedAdd(state.consumedBytes, reserved)
            if (limitBytes < committed) state to false else state.copy(limitBytes = limitBytes) to true
        } ?: false
    }

    /** Repeated reserve for the same active work ID is idempotent after process death/retry. */
    fun reserve(id: String, amountBytes: Long): Boolean {
        if (id.isBlank() || id.length > MAX_ID_LENGTH || amountBytes !in 1L..DailyDownloadBudgetModel.MAX_RESERVATION_BYTES) return false
        val day = todayKey()
        val now = System.currentTimeMillis()
        return transact { original ->
            val state = cleanupStale(normalizeDay(original, day), now)
            val existing = state.reservations[id]
            if (existing != null) {
                if (existing.amountBytes != amountBytes) state to false
                else state.copy(reservations = state.reservations + (id to existing.copy(createdAtMillis = now))) to true
            } else {
                when (DailyDownloadBudgetModel.reserve(state.toSnapshot(), id, amountBytes)) {
                    is BudgetOperation.Accepted -> {
                        val reservation = PersistedBudgetReservation(amountBytes, 0L, now)
                        state.copy(reservations = state.reservations + (id to reservation)) to true
                    }
                    is BudgetOperation.Rejected -> state to false
                }
            }
        } ?: false
    }

    fun charge(id: String, deltaBytes: Long): Boolean {
        val day = todayKey()
        val now = System.currentTimeMillis()
        return transact { original ->
            val state = cleanupStale(normalizeDay(original, day), now)
            when (val result = DailyDownloadBudgetModel.charge(state.toSnapshot(), id, deltaBytes)) {
                is BudgetOperation.Accepted -> {
                    val updated = result.snapshot.reservations[id]
                    if (updated == null) state to false
                    else state.copy(
                        consumedBytes = result.snapshot.consumedBytes,
                        reservations = state.reservations + (id to state.reservations.getValue(id).copy(
                            spentBytes = updated.spentBytes,
                            createdAtMillis = now
                        ))
                    ) to true
                }
                is BudgetOperation.Rejected -> state to false
            }
        } ?: false
    }

    fun reservationRemaining(id: String): Long {
        val day = todayKey()
        return transact { original ->
            val state = cleanupStale(normalizeDay(original, day), System.currentTimeMillis())
            state to (state.reservations[id]?.remainingBytes ?: 0L)
        } ?: 0L
    }

    fun release(id: String) {
        val day = todayKey()
        transact { original ->
            val state = cleanupStale(normalizeDay(original, day), System.currentTimeMillis())
            state.copy(reservations = state.reservations - id) to Unit
        }
    }

    private fun <T> transact(operation: (PersistedBudgetState) -> Pair<PersistedBudgetState, T>): T? =
        ledger.transact(initialState = ::readLegacyState, operation = operation).getOrNull()

    private fun readLegacyState(): PersistedBudgetState {
        val today = todayKey()
        val storedDay = legacyPrefs.getString(KEY_DAY, today) ?: today
        val limit = legacyPrefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES)
            .coerceIn(0L, DailyDownloadBudgetModel.MAX_LIMIT_BYTES)
        val reservations = linkedMapOf<String, PersistedBudgetReservation>()
        if (storedDay == today) {
            legacyPrefs.all.keys.filter { it.startsWith(PREFIX_AMOUNT) }.forEach { key ->
                val id = key.removePrefix(PREFIX_AMOUNT)
                val amount = legacyPrefs.getLong(key, 0L)
                val spent = legacyPrefs.getLong(spentKey(id), 0L).coerceIn(0L, amount.coerceAtLeast(0L))
                val created = legacyPrefs.getLong(createdKey(id), System.currentTimeMillis())
                if (id.isNotBlank() && id.length <= MAX_ID_LENGTH && amount in 1L..DailyDownloadBudgetModel.MAX_RESERVATION_BYTES) {
                    reservations[id] = PersistedBudgetReservation(amount, spent, created.coerceAtLeast(1L))
                }
            }
        }
        return PersistedBudgetState(
            dayKey = storedDay,
            limitBytes = limit,
            consumedBytes = if (storedDay == today) legacyPrefs.getLong(KEY_USED, 0L).coerceAtLeast(0L) else 0L,
            reservations = reservations
        )
    }

    private fun normalizeDay(state: PersistedBudgetState, day: String): PersistedBudgetState =
        if (state.dayKey == day) state.copy(limitBytes = state.limitBytes.coerceIn(0L, DailyDownloadBudgetModel.MAX_LIMIT_BYTES))
        else state.copy(dayKey = day, consumedBytes = 0L, reservations = emptyMap(),
            limitBytes = state.limitBytes.coerceIn(0L, DailyDownloadBudgetModel.MAX_LIMIT_BYTES))

    private fun cleanupStale(state: PersistedBudgetState, now: Long): PersistedBudgetState {
        val cutoff = now - RESERVATION_TTL_MS
        val retained = state.reservations.filterValues { it.createdAtMillis >= cutoff }
        return if (retained.size == state.reservations.size) state else state.copy(reservations = retained)
    }

    private fun PersistedBudgetState.toSnapshot(): DailyBudgetSnapshot = DailyBudgetSnapshot(
        dayKey = dayKey,
        limitBytes = limitBytes,
        consumedBytes = consumedBytes,
        reservations = reservations.mapValues { (_, value) -> BudgetReservation(value.amountBytes, value.spentBytes) }
    )

    private fun todayKey(): String = LocalDate.now().toString()
    private fun spentKey(id: String) = PREFIX_SPENT + id
    private fun createdKey(id: String) = PREFIX_CREATED + id
    private fun saturatedAdd(a: Long, b: Long): Long = try { Math.addExact(a, b) } catch (_: ArithmeticException) { Long.MAX_VALUE }

    companion object {
        private const val LEGACY_PREFS = "openlink_daily_download_budget"
        private const val LEDGER_DIRECTORY = "openlink_daily_budget_ledger"
        private const val KEY_DAY = "day"
        private const val KEY_LIMIT = "limit"
        private const val KEY_USED = "used"
        private const val PREFIX_AMOUNT = "reservation.amount."
        private const val PREFIX_SPENT = "reservation.spent."
        private const val PREFIX_CREATED = "reservation.created."
        private const val RESERVATION_TTL_MS = 12L * 60 * 60 * 1000
        private const val MAX_ID_LENGTH = 80
    }
}
