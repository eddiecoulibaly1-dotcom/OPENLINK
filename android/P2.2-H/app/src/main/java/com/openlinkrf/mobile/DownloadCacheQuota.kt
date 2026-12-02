package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files

data class DownloadQuotaPlan(val allowed: Boolean, val evictFiles: List<File>, val projectedBytes: Long, val projectedCount: Int)

object DownloadCacheQuota {
    const val MAX_CACHE_BYTES = 100L * 1024 * 1024
    const val MAX_FILES = 10
    const val MAX_ITEM_BYTES = 25L * 1024 * 1024
    private const val PARTIAL_SUFFIX = ".resume.part"

    private data class CachePayload(val file: File, val targetPath: String, val completed: Boolean)

    fun plan(
        directoryFiles: List<File>,
        target: File,
        incomingMaxBytes: Long = MAX_ITEM_BYTES,
        reservedAdditionalBytes: Long = 0L,
        reservedAdditionalCount: Int = 0,
        protectedTargets: Set<String> = emptySet()
    ): DownloadQuotaPlan {
        if (incomingMaxBytes !in 1..MAX_ITEM_BYTES || reservedAdditionalBytes < 0L || reservedAdditionalCount < 0) {
            return DownloadQuotaPlan(false, emptyList(), 0L, 0)
        }
        val targetPath = canonicalPath(target) ?: return DownloadQuotaPlan(false, emptyList(), 0L, 0)
        val targetDirectory = File(targetPath).parent ?: return DownloadQuotaPlan(false, emptyList(), 0L, 0)

        val payloads = directoryFiles.mapNotNull { cachePayload(it, targetDirectory) }
        val otherPayloads = payloads.filter { it.targetPath != targetPath }

        // Persisted partial payloads count against the shared cache quota. For the requested
        // destination, an existing .bin and its .resume.part are one logical replacement slot.
        var bytes = otherPayloads.fold(0L) { total, payload ->
            saturatedAdd(total, payload.file.length().coerceAtLeast(0L))
        }
        var count = otherPayloads.size
        bytes = saturatedAdd(bytes, incomingMaxBytes)
        count += 1
        bytes = saturatedAdd(bytes, reservedAdditionalBytes)
        count += reservedAdditionalCount

        // Never evict partials automatically. Also protect a completed file when its sibling
        // partial exists, because that pair may be needed to recover a resumable replacement.
        val partialTargets = payloads.asSequence().filter { !it.completed }.map { it.targetPath }.toSet()
        val candidates = payloads.asSequence()
            .filter { it.completed }
            .filter { it.targetPath != targetPath }
            .filter { it.targetPath !in protectedTargets }
            .filter { it.targetPath !in partialTargets }
            .sortedBy { it.file.lastModified() }
            .toList()

        val victims = mutableListOf<File>()
        for (candidate in candidates) {
            if (bytes <= MAX_CACHE_BYTES && count <= MAX_FILES) break
            victims += candidate.file
            bytes = (bytes - candidate.file.length().coerceAtLeast(0L)).coerceAtLeast(0L)
            count -= 1
        }
        return DownloadQuotaPlan(bytes <= MAX_CACHE_BYTES && count <= MAX_FILES, victims, bytes, count)
    }

    private fun cachePayload(file: File, targetDirectory: String): CachePayload? {
        if (!file.isFile || Files.isSymbolicLink(file.toPath())) return null
        val filePath = canonicalPath(file) ?: return null
        if (File(filePath).parent != targetDirectory) return null
        if (file.extension == "bin") return CachePayload(file, filePath, completed = true)
        if (!file.name.startsWith(".") || !file.name.endsWith(PARTIAL_SUFFIX)) return null
        val targetName = file.name.removePrefix(".").removeSuffix(PARTIAL_SUFFIX)
        if (!targetName.endsWith(".bin")) return null
        val logicalTarget = canonicalPath(File(file.parentFile, targetName)) ?: return null
        if (File(logicalTarget).parent != targetDirectory) return null
        return CachePayload(file, logicalTarget, completed = false)
    }

    private fun canonicalPath(file: File): String? = runCatching { file.canonicalPath }.getOrNull()

    private fun saturatedAdd(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (_: ArithmeticException) {
        if (b >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }
}
