package com.openlinkrf.mobile

import java.io.File
import java.nio.file.Files

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun tempDir(name: String) = File(System.getProperty("java.io.tmpdir"), "openlink-resume-$name-${System.nanoTime()}").apply { mkdirs() }

fun main() {
    val source = "https://downloads.example.test/file.bin?token=sample"
    val effective = "https://cdn.example.test/file.bin"
    val etag = "\"stable-v1\""
    test("save metadata and load bound partial") {
        val dir = tempDir("save"); val dest = File(dir, "download.bin")
        check(DownloadResumeStore.save(dest, source, effective, etag, 100))
        DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(40))
        check(DownloadResumeStore.load(dest, source, 100) == StoredResumeState(source, effective, etag, 100, 40))
    }
    test("source URL mismatch does not resume") {
        val dir = tempDir("source"); val dest = File(dir, "download.bin")
        DownloadResumeStore.save(dest, source, effective, etag, 100); DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(40))
        check(DownloadResumeStore.load(dest, "https://other.example/file", 100) == null)
    }
    test("weak ETag and invalid total are refused") {
        val dest = File(tempDir("invalid"), "download.bin")
        check(!DownloadResumeStore.save(dest, source, effective, "W/\"weak\"", 100)); check(!DownloadResumeStore.save(dest, source, effective, etag, 0))
    }
    test("missing partial or metadata cannot load") {
        val dest = File(tempDir("missing"), "download.bin")
        DownloadResumeStore.save(dest, source, effective, etag, 100); check(DownloadResumeStore.load(dest, source, 100) == null)
        DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(20)); DownloadResumeStore.metadataFileFor(dest).delete()
        check(DownloadResumeStore.load(dest, source, 100) == null)
    }
    test("partial length and total must remain within maximum") {
        val dest = File(tempDir("bounds"), "download.bin")
        DownloadResumeStore.save(dest, source, effective, etag, 90); DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(90))
        check(DownloadResumeStore.load(dest, source, 100) == null); DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(95))
        check(DownloadResumeStore.load(dest, source, 100) == null)
    }
    test("corrupt properties are rejected") {
        val dest = File(tempDir("corrupt"), "download.bin")
        DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(10)); DownloadResumeStore.metadataFileFor(dest).writeText("not properties")
        check(DownloadResumeStore.load(dest, source, 100) == null)
    }
    test("clear removes partial, metadata, and temporary metadata") {
        val dest = File(tempDir("clear"), "download.bin"); val partial = DownloadResumeStore.partialFileFor(dest); val metadata = DownloadResumeStore.metadataFileFor(dest)
        partial.writeBytes(ByteArray(5)); metadata.writeText("x"); File(metadata.parentFile, metadata.name + ".tmp").writeText("temp")
        DownloadResumeStore.clear(dest)
        check(!partial.exists() && !metadata.exists() && !File(metadata.parentFile, metadata.name + ".tmp").exists())
    }
    test("safe-partial predicate follows load validation") {
        val dest = File(tempDir("safe"), "download.bin")
        DownloadResumeStore.save(dest, source, effective, etag, 100); DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(25))
        check(DownloadResumeStore.isSafePartial(dest, source, 100)); check(!DownloadResumeStore.isSafePartial(dest, source, 24))
    }
    test("symlinked partial is refused and clear does not touch its target") {
        val dir = tempDir("partial-link"); val dest = File(dir, "download.bin"); val outside = File(tempDir("outside-partial"), "payload").apply { writeText("external") }
        check(DownloadResumeStore.save(dest, source, effective, etag, 100)); Files.createSymbolicLink(DownloadResumeStore.partialFileFor(dest).toPath(), outside.toPath())
        check(DownloadResumeStore.load(dest, source, 100) == null); DownloadResumeStore.clear(dest)
        check(outside.readText() == "external")
    }
    test("symlinked metadata is refused and external target remains unchanged") {
        val dir = tempDir("metadata-link"); val dest = File(dir, "download.bin"); val outside = File(tempDir("outside-meta"), "metadata").apply { writeText("external") }
        DownloadResumeStore.partialFileFor(dest).writeBytes(ByteArray(10)); Files.createSymbolicLink(DownloadResumeStore.metadataFileFor(dest).toPath(), outside.toPath())
        check(DownloadResumeStore.load(dest, source, 100) == null); DownloadResumeStore.clear(dest)
        check(outside.readText() == "external")
    }
    test("symlinked metadata temp is not followed during save") {
        val dir = tempDir("temp-link"); val dest = File(dir, "download.bin"); val outside = File(tempDir("outside-temp"), "target").apply { writeText("external") }
        val temp = File(DownloadResumeStore.metadataFileFor(dest).parentFile, DownloadResumeStore.metadataFileFor(dest).name + ".tmp")
        Files.createSymbolicLink(temp.toPath(), outside.toPath())
        check(!DownloadResumeStore.save(dest, source, effective, etag, 100)); check(outside.readText() == "external")
    }
    test("symlinked parent is refused without writing outside") {
        val root = tempDir("parent-root"); val outside = tempDir("parent-outside"); val link = File(root, "linked")
        Files.createSymbolicLink(link.toPath(), outside.toPath()); val dest = File(link, "download.bin")
        check(!DownloadResumeStore.save(dest, source, effective, etag, 100)); check(DownloadResumeStore.load(dest, source, 100) == null)
        check(outside.listFiles().orEmpty().isEmpty()); DownloadResumeStore.clear(dest); check(outside.listFiles().orEmpty().isEmpty())
    }
    println("DownloadResumeStoreTestRunner: $passed/$passed PASS")
}
