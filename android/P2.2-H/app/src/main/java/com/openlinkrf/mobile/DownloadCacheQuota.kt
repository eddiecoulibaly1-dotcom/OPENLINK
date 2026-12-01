package com.openlinkrf.mobile

import java.io.File

data class DownloadQuotaPlan(val allowed: Boolean, val evictFiles: List<File>, val projectedBytes: Long, val projectedCount: Int)

/** Bounded private download cache: 100 MiB and 10 files; current target is preserved during replacement. */
object DownloadCacheQuota {
    const val MAX_CACHE_BYTES = 100L * 1024 * 1024
    const val MAX_FILES = 10
    const val MAX_ITEM_BYTES = 25L * 1024 * 1024

    fun plan(directoryFiles: List<File>, target: File, incomingMaxBytes: Long = MAX_ITEM_BYTES): DownloadQuotaPlan {
        if (incomingMaxBytes !in 1..MAX_ITEM_BYTES) return DownloadQuotaPlan(false, emptyList(), 0, 0)
        val cached = directoryFiles.filter { it.isFile && it.extension == "bin" }
        val targetExisting = cached.firstOrNull { it.canonicalFile == target.canonicalFile }
        var bytes = cached.sumOf { it.length() }
        var count = cached.size
        if (targetExisting != null) bytes -= targetExisting.length()
        if (targetExisting == null) count += 1
        bytes += incomingMaxBytes
        val victims = mutableListOf<File>()
        for (candidate in cached.filter { it.canonicalFile != target.canonicalFile }.sortedBy { it.lastModified() }) {
            if (bytes <= MAX_CACHE_BYTES && count <= MAX_FILES) break
            victims += candidate
            bytes -= candidate.length()
            count -= 1
        }
        return DownloadQuotaPlan(bytes <= MAX_CACHE_BYTES && count <= MAX_FILES, victims, bytes, count)
    }
}
