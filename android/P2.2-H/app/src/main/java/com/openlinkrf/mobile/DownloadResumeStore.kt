package com.openlinkrf.mobile

import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.Properties

data class StoredResumeState(
    val sourceUrl: String,
    val effectiveUrl: String,
    val strongEtag: String,
    val totalBytes: Long,
    val partialBytes: Long
)

/** Private persistent metadata for a resumable partial. Only strong ETags are accepted. */
object DownloadResumeStore {
    fun partialFileFor(destination: File): File = File(destination.parentFile, ".${destination.name}.resume.part")
    fun metadataFileFor(destination: File): File = File(destination.parentFile, ".${destination.name}.resume.meta")

    private data class ResumePaths(val partial: File, val metadata: File, val temporary: File)

    /** Refuse symlinked/non-canonical parents so metadata operations stay inside the real cache directory. */
    private fun safePaths(destination: File): ResumePaths? {
        val parentPath = destination.absoluteFile.toPath().parent ?: return null
        val normalizedParent = parentPath.toAbsolutePath().normalize()
        if (!Files.isDirectory(normalizedParent, LinkOption.NOFOLLOW_LINKS) ||
            Files.isSymbolicLink(normalizedParent)) return null
        val realParent = runCatching { normalizedParent.toRealPath() }.getOrNull() ?: return null
        if (realParent != normalizedParent) return null
        val name = destination.name
        if (name.isBlank() || name == "." || name == "..") return null
        val parent = realParent.toFile()
        val metadata = File(parent, ".$name.resume.meta")
        return ResumePaths(File(parent, ".$name.resume.part"), metadata, File(parent, metadata.name + ".tmp"))
    }

    private fun isRegularNoFollow(file: File): Boolean =
        !Files.isSymbolicLink(file.toPath()) && Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)

    private fun isAbsentOrRegularNoFollow(file: File): Boolean =
        !Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS) || isRegularNoFollow(file)

    private fun sizeOfRegularNoFollow(file: File): Long? {
        if (!isRegularNoFollow(file)) return null
        return runCatching {
            FileChannel.open(file.toPath(), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS).use { it.size() }
        }.getOrNull()
    }

    fun load(destination: File, sourceUrl: String, maximumBytes: Long): StoredResumeState? {
        if (maximumBytes <= 0) return null
        val paths = safePaths(destination) ?: return null
        val partialBytes = sizeOfRegularNoFollow(paths.partial) ?: return null
        if (partialBytes <= 0 || partialBytes >= maximumBytes || !isRegularNoFollow(paths.metadata)) return null
        return try {
            val props = Properties().apply {
                Files.newInputStream(paths.metadata.toPath(), LinkOption.NOFOLLOW_LINKS).use(::load)
            }
            val savedSource = props.getProperty("sourceUrl") ?: return null
            val effective = props.getProperty("effectiveUrl") ?: return null
            val etag = props.getProperty("etag") ?: return null
            val total = props.getProperty("totalBytes")?.toLongOrNull() ?: return null
            if (savedSource != sourceUrl || !ResumeValidator.isStrongEtag(etag) ||
                total !in (partialBytes + 1)..maximumBytes) return null
            // Recheck the partial after metadata parsing; a changed size invalidates the snapshot.
            if (sizeOfRegularNoFollow(paths.partial) != partialBytes) return null
            StoredResumeState(savedSource, effective, etag.trim(), total, partialBytes)
        } catch (_: Exception) { null }
    }

    fun save(destination: File, sourceUrl: String, effectiveUrl: String, strongEtag: String, totalBytes: Long): Boolean {
        if (sourceUrl.isBlank() || effectiveUrl.isBlank() ||
            !ResumeValidator.isStrongEtag(strongEtag) || totalBytes <= 0) return false
        val paths = safePaths(destination) ?: return false
        if (!isAbsentOrRegularNoFollow(paths.metadata) || !isAbsentOrRegularNoFollow(paths.temporary)) return false
        return try {
            val props = Properties().apply {
                setProperty("sourceUrl", sourceUrl)
                setProperty("effectiveUrl", effectiveUrl)
                setProperty("etag", strongEtag.trim())
                setProperty("totalBytes", totalBytes.toString())
            }
            Files.newOutputStream(
                paths.temporary.toPath(),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS
            ).use { props.store(it, "OPENLINK resumable download metadata") }
            if (!isRegularNoFollow(paths.temporary)) return false
            try {
                Files.move(paths.temporary.toPath(), paths.metadata.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(paths.temporary.toPath(), paths.metadata.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            isRegularNoFollow(paths.metadata)
        } catch (_: Exception) {
            if (isRegularNoFollow(paths.temporary)) runCatching { Files.deleteIfExists(paths.temporary.toPath()) }
            false
        }
    }

    fun clear(destination: File) {
        val paths = safePaths(destination) ?: return
        listOf(paths.partial, paths.metadata, paths.temporary).forEach { file ->
            val path = file.toPath()
            // Deleting a symlink removes only the link itself; never follow it to an external target.
            if (Files.isSymbolicLink(path) || isRegularNoFollow(file)) {
                runCatching { Files.deleteIfExists(path) }
            }
        }
    }

    fun isSafePartial(destination: File, sourceUrl: String, maximumBytes: Long): Boolean =
        load(destination, sourceUrl, maximumBytes) != null
}
