package com.openlinkrf.mobile

/** Minimal local history record. Intentionally excludes SSID, IP, MAC, location and subscriber data. */
data class DiagnosticHistoryRecord(
    val timestampMs: Long,
    val status: String,
    val medianLatencyMs: Long?,
    val probeFailurePercent: Int,
    val metered: Boolean,
    val transport: String
) {
    fun encode(): String = listOf(
        timestampMs.toString(), statusToken(status), medianLatencyMs?.toString() ?: "-",
        probeFailurePercent.coerceIn(0, 100).toString(), if (metered) "1" else "0", transportToken(transport)
    ).joinToString("|")

    fun toJson(): String = "{\"timestampMs\":$timestampMs,\"status\":\"${jsonEscape(statusToken(status))}\",\"medianLatencyMs\":${medianLatencyMs ?: "null"},\"probeFailurePercent\":${probeFailurePercent.coerceIn(0, 100)},\"metered\":$metered,\"transport\":\"${jsonEscape(transportToken(transport))}\"}"

    companion object {
        fun decode(line: String): DiagnosticHistoryRecord? {
            val p = line.split('|')
            if (p.size != 6) return null
            val ts = p[0].toLongOrNull() ?: return null
            val status = p[1].takeIf { it in allowedStatuses } ?: return null
            val latency = p[2].takeIf { it != "-" }?.toLongOrNull()?.takeIf { it >= 0 }
            val fail = p[3].toIntOrNull()?.coerceIn(0, 100) ?: return null
            val metered = p[4] == "1"
            val transport = p[5].takeIf { it in allowedTransports } ?: "other"
            return DiagnosticHistoryRecord(ts, status, latency, fail, metered, transport)
        }

        private val allowedStatuses = setOf("INTERNET_OK", "CAPTIVE_PORTAL_SUSPECTED", "PARTIAL_OR_UNEXPECTED", "NO_INTERNET", "NETWORK_UNAVAILABLE")
        private val allowedTransports = setOf("wifi", "cellular", "vpn", "ethernet", "other")
        fun statusToken(value: String): String = value.takeIf { it in allowedStatuses } ?: "NO_INTERNET"
        fun transportToken(value: String): String = value.lowercase().takeIf { it in allowedTransports } ?: "other"
        private fun jsonEscape(value: String): String = value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")
    }
}

object DiagnosticHistoryPolicy {
    const val RETENTION_MS: Long = 7L * 24 * 60 * 60 * 1000
    const val MAX_RECORDS: Int = 50

    fun prune(records: List<DiagnosticHistoryRecord>, nowMs: Long): List<DiagnosticHistoryRecord> = records
        .filter { it.timestampMs <= nowMs && it.timestampMs >= nowMs - RETENTION_MS }
        .sortedByDescending { it.timestampMs }
        .take(MAX_RECORDS)

    fun exportJson(records: List<DiagnosticHistoryRecord>, nowMs: Long): String =
        "{\"schemaVersion\":1,\"exportedAtMs\":$nowMs,\"records\":[${prune(records, nowMs).joinToString(",") { it.toJson() }}]}"
}
