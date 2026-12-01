package com.openlinkrf.mobile

import java.io.File
import java.nio.charset.Charset
import java.security.MessageDigest
import java.util.Base64
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Offline cache for user-selected plain-text material. No network fetching is performed here. */
data class CachedTextEntry(
    val id: String,
    val title: String,
    val createdAtMs: Long,
    val lastAccessAtMs: Long,
    val expiresAtMs: Long,
    val pinned: Boolean,
    val bytes: Long
)

data class CacheStats(val entries: Int, val bytesUsed: Long, val maxBytes: Long, val maxEntries: Int)

enum class CacheSaveStatus { SAVED, UPDATED, EMPTY_CONTENT, INVALID_TITLE, TOO_LARGE, STORAGE_FULL, IO_ERROR }

data class CacheSaveResult(val status: CacheSaveStatus, val id: String? = null)

class LocalContentCache(
    private val directory: File,
    private val maxBytes: Long = 5L * 1024L * 1024L,
    private val maxEntries: Int = 40,
    private val maxEntryBytes: Long = 1L * 1024L * 1024L,
    private val ttlMs: Long = 30L * 24L * 60L * 60L * 1000L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val charset: Charset = Charsets.UTF_8
    private val indexFile = File(directory, "index.tsv")
    private val records = linkedMapOf<String, CachedTextEntry>()

    init {
        directory.mkdirs()
        loadIndex()
        pruneExpired(clock())
    }

    fun save(title: String, content: String, nowMs: Long = clock()): CacheSaveResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 200) return CacheSaveResult(CacheSaveStatus.INVALID_TITLE)
        if (content.isBlank()) return CacheSaveResult(CacheSaveStatus.EMPTY_CONTENT)
        val body = content.toByteArray(charset)
        if (body.size.toLong() > maxEntryBytes || body.size.toLong() > maxBytes) return CacheSaveResult(CacheSaveStatus.TOO_LARGE)
        pruneExpired(nowMs)
        val id = sha256((cleanTitle + "\u0000" + content).toByteArray(charset))
        val existing = records[id]
        if (existing != null) {
            val existingBody = bodyFile(id)
            if (!existingBody.exists() || !existingBody.readBytes().contentEquals(body)) {
                val repairTemp = File(directory, "$id.repair.tmp")
                try {
                    repairTemp.writeBytes(body)
                    try {
                        Files.move(repairTemp.toPath(), existingBody.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                    } catch (_: Exception) {
                        Files.move(repairTemp.toPath(), existingBody.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                } catch (_: Exception) { repairTemp.delete(); return CacheSaveResult(CacheSaveStatus.IO_ERROR) }
            }
            val updated = existing.copy(lastAccessAtMs = nowMs, expiresAtMs = nowMs + ttlMs, bytes = body.size.toLong())
            records[id] = updated
            if (!persistIndex()) { records[id] = existing; return CacheSaveResult(CacheSaveStatus.IO_ERROR) }
            return CacheSaveResult(CacheSaveStatus.UPDATED, id)
        }

        // Plan eviction first. Do not discard old content unless the new entry and index commit.
        val victims = mutableListOf<CachedTextEntry>()
        var projectedBytes = records.values.sumOf { it.bytes }
        var projectedCount = records.size
        for (candidate in records.values.filter { !it.pinned }.sortedBy { it.lastAccessAtMs }) {
            if (projectedCount < maxEntries && projectedBytes + body.size <= maxBytes) break
            victims.add(candidate)
            projectedBytes -= candidate.bytes
            projectedCount--
        }
        if (projectedCount >= maxEntries || projectedBytes + body.size > maxBytes) return CacheSaveResult(CacheSaveStatus.STORAGE_FULL)

        val file = bodyFile(id)
        val temp = File(directory, "$id.tmp")
        val snapshot = records.toMap()
        return try {
            temp.writeBytes(body)
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            records[id] = CachedTextEntry(id, cleanTitle, nowMs, nowMs, nowMs + ttlMs, false, body.size.toLong())
            victims.forEach { records.remove(it.id) }
            if (!persistIndex()) {
                records.clear(); records.putAll(snapshot)
                file.delete()
                CacheSaveResult(CacheSaveStatus.IO_ERROR)
            } else {
                victims.forEach { bodyFile(it.id).delete() }
                CacheSaveResult(CacheSaveStatus.SAVED, id)
            }
        } catch (_: Exception) {
            temp.delete()
            records.clear(); records.putAll(snapshot)
            file.delete()
            CacheSaveResult(CacheSaveStatus.IO_ERROR)
        }
    }

    fun list(nowMs: Long = clock()): List<CachedTextEntry> {
        pruneExpired(nowMs)
        // Do not expose expired unpinned entries if pruning could not persist the index.
        return records.values.filter { it.pinned || it.expiresAtMs > nowMs }.sortedByDescending { it.lastAccessAtMs }
    }

    fun read(id: String, nowMs: Long = clock()): String? {
        if (!isSafeId(id)) return null
        pruneExpired(nowMs)
        val entry = records[id] ?: return null
        // Retention remains fail-closed if the index cannot be written during pruning.
        if (!entry.pinned && entry.expiresAtMs <= nowMs) return null
        val file = bodyFile(id)
        if (!file.exists()) {
            records.remove(id)
            persistIndex()
            return null
        }
        val body = try { file.readText(charset) } catch (_: Exception) { return null }
        if (sha256((entry.title + "\u0000" + body).toByteArray(charset)) != id) {
            records.remove(id)
            persistIndex()
            file.delete()
            return null
        }
        records[id] = entry.copy(lastAccessAtMs = nowMs)
        if (!persistIndex()) records[id] = entry
        return body
    }

    fun pin(id: String, pinned: Boolean): Boolean {
        if (!isSafeId(id)) return false
        val now = clock()
        // Do not allow stale records to be rescued if index pruning fails.
        pruneExpired(now)
        val entry = records[id] ?: return false
        if (pinned && !entry.pinned && entry.expiresAtMs <= now) return false
        val updated = entry.copy(pinned = pinned)
        records[id] = updated
        if (!persistIndex()) { records[id] = entry; return false }
        return true
    }

    fun remove(id: String): Boolean {
        if (!isSafeId(id)) return false
        val entry = records.remove(id) ?: return false
        if (!persistIndex()) { records[id] = entry; return false }
        bodyFile(id).delete()
        return true
    }

    fun clear() {
        records.keys.toList().forEach { bodyFile(it).delete() }
        records.clear()
        indexFile.delete()
    }

    fun stats(): CacheStats = CacheStats(records.size, records.values.sumOf { it.bytes }, maxBytes, maxEntries)

    fun pruneExpired(nowMs: Long = clock()): Int {
        val expired = records.values.filter { !it.pinned && it.expiresAtMs <= nowMs }
        if (expired.isEmpty()) return 0
        val snapshot = records.toMap()
        expired.forEach { records.remove(it.id) }
        if (!persistIndex()) { records.clear(); records.putAll(snapshot); return 0 }
        expired.forEach { bodyFile(it.id).delete() }
        return expired.size
    }

    private fun bodyFile(id: String) = File(directory, "$id.txt")
    private fun isSafeId(id: String) = id.matches(Regex("[a-f0-9]{64}"))

    private fun loadIndex() {
        if (!indexFile.exists()) return
        indexFile.readLines(charset).forEach { line ->
            val parts = line.split('|')
            if (parts.size == 7 && isSafeId(parts[0])) {
                try {
                    val title = String(Base64.getDecoder().decode(parts[1]), charset)
                    val entry = CachedTextEntry(parts[0], title, parts[2].toLong(), parts[3].toLong(), parts[4].toLong(), parts[5].toBooleanStrict(), parts[6].toLong())
                    val body = bodyFile(entry.id)
                    if (body.exists() && body.length() == entry.bytes && entry.bytes >= 0 && entry.title.length <= 200) records[entry.id] = entry
                } catch (_: Exception) { /* Ignore corrupt metadata and continue loading valid entries. */ }
            }
        }
    }

    private fun persistIndex(): Boolean {
        val temp = File(directory, "index.tmp")
        return try {
            val lines = records.values.joinToString("\n") { entry ->
                val title = Base64.getEncoder().encodeToString(entry.title.toByteArray(charset))
                "${entry.id}|$title|${entry.createdAtMs}|${entry.lastAccessAtMs}|${entry.expiresAtMs}|${entry.pinned}|${entry.bytes}"
            }
            temp.writeText(lines, charset)
            try {
                Files.move(temp.toPath(), indexFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: Exception) {
                Files.move(temp.toPath(), indexFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } catch (_: Exception) {
            temp.delete()
            false
        }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
