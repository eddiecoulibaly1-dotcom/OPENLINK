package com.openlinkrf.mobile

import java.io.File
import java.nio.charset.Charset
import java.util.Base64
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Records only user-confirmed access and a manual HTTPS probe; never stores SSID, IP or location. */
data class HotspotValidationRecord(
    val leadId: String,
    val accessAuthorized: Boolean,
    val internetTested: Boolean,
    val internetConfirmed: Boolean,
    val costVerified: Boolean,
    val costNote: String,
    val timestampMs: Long,
    val transport: String,
    val userNote: String = ""
)

object HotspotValidationRecordRules {
    private val allowedTransport = setOf("wifi", "cellular", "vpn", "ethernet", "other")
    const val RETENTION_MS = 30L * 24L * 60L * 60L * 1000L

    fun isValid(record: HotspotValidationRecord, knownIds: Set<String>, nowMs: Long): Boolean {
        if (record.leadId !in knownIds) return false
        if (record.timestampMs <= 0 || record.timestampMs > nowMs || nowMs - record.timestampMs > RETENTION_MS) return false
        if (record.userNote.length > 500 || record.costNote.length > 200) return false
        if (record.transport !in allowedTransport) return false
        if (record.internetTested && !record.accessAuthorized) return false
        if (record.internetConfirmed && !record.internetTested) return false
        if (record.costVerified && record.costNote.isBlank()) return false
        return true
    }
}

class HotspotValidationStore(
    private val file: File,
    private val knownLeadIds: Set<String>,
    private val maxRecords: Int = 20,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val charset: Charset = Charsets.UTF_8
    private val records = linkedMapOf<String, HotspotValidationRecord>()

    init { load(); prune(clock()) }

    fun get(leadId: String, nowMs: Long = clock()): HotspotValidationRecord? {
        prune(nowMs)
        return records[leadId]
    }

    fun list(nowMs: Long = clock()): List<HotspotValidationRecord> {
        prune(nowMs)
        return records.values.sortedByDescending { it.timestampMs }
    }

    fun save(record: HotspotValidationRecord, nowMs: Long = clock()): Boolean {
        if (!HotspotValidationRecordRules.isValid(record, knownLeadIds, nowMs)) return false
        val snapshot = records.toMap()
        records[record.leadId] = record
        while (records.size > maxRecords) {
            val oldest = records.values.minByOrNull { it.timestampMs } ?: break
            records.remove(oldest.leadId)
        }
        if (!persist()) { records.clear(); records.putAll(snapshot); return false }
        return true
    }

    fun remove(leadId: String): Boolean {
        val record = records.remove(leadId) ?: return false
        if (!persist()) { records[leadId] = record; return false }
        return true
    }

    fun clear() { records.clear(); file.delete() }

    fun prune(nowMs: Long = clock()): Int {
        val old = records.values.filter { nowMs - it.timestampMs > HotspotValidationRecordRules.RETENTION_MS }
        if (old.isEmpty()) return 0
        val snapshot = records.toMap()
        old.forEach { records.remove(it.leadId) }
        if (!persist()) { records.clear(); records.putAll(snapshot); return 0 }
        return old.size
    }

    private fun load() {
        if (!file.exists()) return
        file.readLines(charset).forEach { line ->
            val p = line.split('|')
            if (p.size == 9) try {
                val lead = String(Base64.getDecoder().decode(p[0]), charset)
                val note = String(Base64.getDecoder().decode(p[7]), charset)
                val costNote = String(Base64.getDecoder().decode(p[5]), charset)
                val r = HotspotValidationRecord(lead, p[1].toBooleanStrict(), p[2].toBooleanStrict(), p[3].toBooleanStrict(), p[4].toBooleanStrict(), costNote, p[6].toLong(), p[8], note)
                if (HotspotValidationRecordRules.isValid(r, knownLeadIds, clock())) records[lead] = r
            } catch (_: Exception) { /* skip malformed record */ }
        }
    }

    private fun persist(): Boolean {
        val temp = File(file.parentFile, "${file.name}.tmp")
        return try {
            val lines = records.values.joinToString("\n") { r ->
                val lead = Base64.getEncoder().encodeToString(r.leadId.toByteArray(charset))
                val cost = Base64.getEncoder().encodeToString(r.costNote.toByteArray(charset))
                val note = Base64.getEncoder().encodeToString(r.userNote.toByteArray(charset))
                "$lead|${r.accessAuthorized}|${r.internetTested}|${r.internetConfirmed}|${r.costVerified}|$cost|${r.timestampMs}|$note|${r.transport}"
            }
            temp.writeText(lines, charset)
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (_: Exception) { temp.delete(); false }
    }
}
