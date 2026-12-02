package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyDownloadBudgetLedgerTest {
    @Test fun stateSurvivesASecondLedgerInstance() {
        val directory = Files.createTempDirectory("openlink-budget-ledger-junit-").toFile()
        try {
            val initial = PersistedBudgetState(LocalDate.now().toString(), 10_000L, 0L, emptyMap())
            val first = DailyDownloadBudgetLedger(directory)
            first.transact({ initial }) { state ->
                state.copy(reservations = state.reservations + ("work" to PersistedBudgetReservation(6000L, 1500L, System.currentTimeMillis()))) to Unit
            }.getOrThrow()
            val second = DailyDownloadBudgetLedger(directory)
            val loaded = second.transact({ error("Existing state must be read") }) { state -> state to state }.getOrThrow()
            assertEquals(10_000L, loaded.limitBytes)
            assertEquals(1500L, loaded.reservations.getValue("work").spentBytes)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun malformedStateIsRejectedInsteadOfReset() {
        val directory = Files.createTempDirectory("openlink-budget-corrupt-junit-").toFile()
        try {
            File(directory, "budget.properties").writeText("version=999\n")
            val ledger = DailyDownloadBudgetLedger(directory)
            val result = ledger.transact({ error("Corrupt existing state must not migrate") }) { it to true }
            assertTrue(result.isFailure)
        } finally {
            directory.deleteRecursively()
        }
    }
}
