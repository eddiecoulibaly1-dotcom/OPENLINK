package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Private persistent metadata for a resumable partial. Only strong ETags are accepted. */
data class StoredResumeState(
    val sourceUrl: String,
    val effectiveUrl: String,
    val strongEtag: String,
    val totalBytes: Long,
    val partialBytes: Long
)

object DownloadResumeStore {
    fun partialFileFor(destination: File): File = File(destination.parentFile, ".${destination.name}.resume.part")
    fun metadataFileFor(destination: File): File = File(destination.parentFile, ".${destination.name}.resume.meta")

    fun load(destination: File, sourceUrl: String, maximumBytes: Long): StoredResumeState? {
        val partial = partialFileFor(destination)
        val metadata = metadataFileFor(destination)
        if (!partial.isFile || !metadata.isFile) return null
        val partialBytes = partial.length()
        if (partialBytes <= 0 || partialBytes >= maximumBytes) return null
        return try {
            val props = Properties().apply { metadata.inputStream().use(::load) }
            val savedSource = props.getProperty("sourceUrl") ?: return null
            val effective = props.getProperty("effectiveUrl") ?: return null
            val etag = props.getProperty("etag") ?: return null
            val total = props.getProperty("totalBytes")?.toLongOrNull() ?: return null
            if (savedSource != sourceUrl || !ResumeValidator.isStrongEtag(etag) || total !in (partialBytes + 1)..maximumBytes) return null
            StoredResumeState(savedSource, effective, etag.trim(), total, partialBytes)
        } catch (_: Exception) { null }
    }

    fun save(destination: File, sourceUrl: String, effectiveUrl: String, strongEtag: String, totalBytes: Long): Boolean {
        if (!ResumeValidator.isStrongEtag(strongEtag) || totalBytes <= 0) return false
        val metadata = metadataFileFor(destination)
        val temp = File(metadata.parentFile, metadata.name + ".tmp")
        return try {
            val props = Properties().apply {
                setProperty("sourceUrl", sourceUrl)
                setProperty("effectiveUrl", effectiveUrl)
                setProperty("etag", strongEtag.trim())
                setProperty("totalBytes", totalBytes.toString())
            }
            temp.outputStream().use { props.store(it, "OPENLINK resumable download metadata") }
            try { Files.move(temp.toPath(), metadata.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
            catch (_: Exception) { Files.move(temp.toPath(), metadata.toPath(), StandardCopyOption.REPLACE_EXISTING) }
            true
        } catch (_: Exception) { temp.delete(); false }
    }

    fun clear(destination: File) {
        partialFileFor(destination).delete()
        metadataFileFor(destination).delete()
        File(metadataFileFor(destination).parentFile, metadataFileFor(destination).name + ".tmp").delete()
    }

    /** Keep a partial only if its metadata still binds it to the URL, ETag and bounded total. */
    fun isSafePartial(destination: File, sourceUrl: String, maximumBytes: Long): Boolean =
        load(destination, sourceUrl, maximumBytes) != null
}
