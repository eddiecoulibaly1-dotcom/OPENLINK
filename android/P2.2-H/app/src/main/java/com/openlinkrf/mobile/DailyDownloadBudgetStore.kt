package com.openlinkrf.mobile

import android.content.Context
import java.time.LocalDate

/** SharedPreferences-backed local budget ledger; conservative reservations prevent parallel overspend. */
class DailyDownloadBudgetStore(context: Context) {
    private val prefs = context.getSharedPreferences("openlink_daily_download_budget", Context.MODE_PRIVATE)
    private val lock = Companion.lock

    fun snapshot(): DailyBudgetSnapshot = synchronized(lock) {
        val day = todayKey()
        val configured = prefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES).coerceIn(0L, DailyDownloadBudgetModel.MAX_LIMIT_BYTES)
        val storedDay = prefs.getString(KEY_DAY, day) ?: day
        if (storedDay != day) {
            prefs.edit().clear().putString(KEY_DAY, day).putLong(KEY_LIMIT, configured).putLong(KEY_USED, 0L).commit()
        }
        cleanupStaleReservationsLocked(day)
        readSnapshotLocked(day, configured)
    }

    fun configureLimit(limitBytes: Long): Boolean = synchronized(lock) {
        if (limitBytes !in 0L..DailyDownloadBudgetModel.MAX_LIMIT_BYTES) return@synchronized false
        val day = todayKey()
        ensureDayLocked(day)
        cleanupStaleReservationsLocked(day)
        val current = readSnapshotLocked(day, prefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES))
        if (limitBytes < current.consumedBytes + current.reservedBytes) return@synchronized false
        prefs.edit().putLong(KEY_LIMIT, limitBytes).commit()
        true
    }

    fun reserve(id: String, amountBytes: Long): Boolean = synchronized(lock) {
        val day = todayKey(); ensureDayLocked(day); cleanupStaleReservationsLocked(day)
        val current = readSnapshotLocked(day, prefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES))
        val result = DailyDownloadBudgetModel.reserve(current, id, amountBytes)
        if (result !is BudgetOperation.Accepted) return@synchronized false
        prefs.edit().putLong(reservationKey(id), amountBytes).putLong(spentKey(id), 0L).putLong(createdKey(id), System.currentTimeMillis()).commit()
    }

    fun charge(id: String, deltaBytes: Long): Boolean = synchronized(lock) {
        if (deltaBytes == 0L) return@synchronized true
        val day = todayKey(); ensureDayLocked(day); cleanupStaleReservationsLocked(day)
        val current = readSnapshotLocked(day, prefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES))
        val result = DailyDownloadBudgetModel.charge(current, id, deltaBytes)
        if (result !is BudgetOperation.Accepted) return@synchronized false
        val reservation = current.reservations[id] ?: return@synchronized false
        prefs.edit().putLong(KEY_USED, result.snapshot.consumedBytes)
            .putLong(spentKey(id), reservation.spentBytes + deltaBytes).commit()
    }

    fun reservationRemaining(id: String): Long = synchronized(lock) {
        val amount = prefs.getLong(reservationKey(id), 0L)
        val spent = prefs.getLong(spentKey(id), 0L)
        (amount - spent).coerceAtLeast(0L)
    }

    fun release(id: String) = synchronized(lock) {
        prefs.edit().remove(reservationKey(id)).remove(spentKey(id)).remove(createdKey(id)).commit()
    }

    private fun readSnapshotLocked(day: String, limit: Long): DailyBudgetSnapshot {
        val reservations = mutableMapOf<String, BudgetReservation>()
        prefs.all.keys.filter { it.startsWith(PREFIX_AMOUNT) }.forEach { key ->
            val id = key.removePrefix(PREFIX_AMOUNT)
            val amount = prefs.getLong(key, 0L)
            val spent = prefs.getLong(spentKey(id), 0L).coerceIn(0L, amount)
            if (amount > 0) reservations[id] = BudgetReservation(amount, spent)
        }
        return DailyBudgetSnapshot(day, limit, prefs.getLong(KEY_USED, 0L).coerceAtLeast(0L), reservations)
    }

    private fun ensureDayLocked(day: String) {
        val stored = prefs.getString(KEY_DAY, null)
        if (stored != day) {
            val limit = prefs.getLong(KEY_LIMIT, DailyDownloadBudgetModel.DEFAULT_LIMIT_BYTES)
            prefs.edit().clear().putString(KEY_DAY, day).putLong(KEY_LIMIT, limit).putLong(KEY_USED, 0L).commit()
        }
    }

    private fun cleanupStaleReservationsLocked(day: String) {
        val cutoff = System.currentTimeMillis() - RESERVATION_TTL_MS
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(PREFIX_CREATED) }.forEach { key ->
            if (prefs.getLong(key, 0L) < cutoff) {
                val id = key.removePrefix(PREFIX_CREATED)
                editor.remove(reservationKey(id)).remove(spentKey(id)).remove(key)
            }
        }
        editor.commit()
    }

    private fun todayKey(): String = LocalDate.now().toString()
    private fun reservationKey(id: String) = PREFIX_AMOUNT + id
    private fun spentKey(id: String) = PREFIX_SPENT + id
    private fun createdKey(id: String) = PREFIX_CREATED + id


    companion object {
        private val lock = Any()
        private const val KEY_DAY = "day"
        private const val KEY_LIMIT = "limit"
        private const val KEY_USED = "used"
        private const val PREFIX_AMOUNT = "reservation.amount."
        private const val PREFIX_SPENT = "reservation.spent."
        private const val PREFIX_CREATED = "reservation.created."
        private const val RESERVATION_TTL_MS = 12L * 60 * 60 * 1000
    }
}
