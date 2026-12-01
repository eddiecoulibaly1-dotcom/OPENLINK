package com.openlinkrf.mobile

import java.io.File

/** Metadata-neutral inventory for OPENLINK's private binary cache. */
data class DownloadedFileRecord(val id: String, val file: File, val bytes: Long, val modifiedAtMs: Long, val label: String)

class DownloadedFileManager(private val directory: File, private val labelProvider: (String) -> String = { "Téléchargement HTTPS" }) {
    fun list(): List<DownloadedFileRecord> = directory.listFiles()
        .orEmpty()
        .filter { it.isFile && it.extension == "bin" && it.nameWithoutExtension.matches(Regex("[a-f0-9]{64}")) }
        .map { file -> DownloadedFileRecord(file.nameWithoutExtension, file, file.length(), file.lastModified(), labelProvider(file.nameWithoutExtension)) }
        .sortedByDescending { it.modifiedAtMs }

    fun delete(id: String, metadataCleanup: (String) -> Unit = {}): Boolean {
        if (!id.matches(Regex("[a-f0-9]{64}"))) return false
        val target = File(directory, "$id.bin")
        if (!target.isFile) return false
        if (!target.delete()) return false
        DownloadResumeStore.clear(target)
        metadataCleanup(id)
        return true
    }
}
