package com.openlinkrf.mobile

import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.InetAddress

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private data class FakeResponse(
    val status: Int,
    val contentLength: Long? = null,
    val etag: String? = null,
    val lastModified: String? = null,
    val location: String? = null,
    val contentRange: String? = null,
    val body: ByteArray? = null,
    val failAfterBytes: Int? = null,
    val maxChunkBytes: Int? = null
)
private class FakeClient(var responses: MutableList<FakeResponse>) : DownloadHttpClient {
    val requested = mutableListOf<Pair<String, Map<String, String>>>()
    override fun open(url: String, headers: Map<String, String>, connectTimeoutMs: Int, readTimeoutMs: Int): DownloadHttpResponse {
        requested += url to headers
        val response = responses.removeAt(0)
        return object : DownloadHttpResponse {
            override val status = response.status
            override val contentLength = response.contentLength
            override val contentRange = response.contentRange
            override val etag = response.etag
            override val lastModified = response.lastModified
            override val location = response.location
            override val body: InputStream? = response.body?.let { bytes ->
                val base = ByteArrayInputStream(bytes)
                val failAfter = response.failAfterBytes
                val maxChunk = response.maxChunkBytes
                if (failAfter == null && maxChunk == null) base else object : InputStream() {
                    private var readSoFar = 0
                    override fun read(): Int {
                        if (failAfter != null && readSoFar >= failAfter) throw java.io.IOException("scripted interruption")
                        val value = base.read()
                        if (value >= 0) readSoFar++
                        return value
                    }
                    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                        if (failAfter != null && readSoFar >= failAfter) throw java.io.IOException("scripted interruption")
                        val failLimit = failAfter?.minus(readSoFar) ?: length
                        val chunkLimit = maxChunk ?: length
                        val permitted = minOf(length, failLimit, chunkLimit)
                        if (permitted <= 0) return -1
                        val count = base.read(buffer, offset, permitted)
                        if (count > 0) readSoFar += count
                        return count
                    }
                    override fun close() = base.close()
                }
            }
            override fun close() { body?.close() }
        }
    }
}
private fun publicResolver(host: String): PublicHostResolver = PublicHostResolver { requested ->
    if (requested == host) listOf(InetAddress.getByName("8.8.8.8")) else throw IllegalArgumentException("unknown host")
}
private fun policy(expected: Long = 100): DownloadPolicyInput = DownloadPolicyInput(
    networkConnected = true, internetValidated = true, metered = false, expectedBytes = expected
)
private fun tempDir(): File = kotlin.io.path.createTempDirectory("openlink-download-test-").toFile()

fun main() {
    test("successful bounded download atomically replaces destination and returns SHA-256/validators") {
        val dir = tempDir(); val target = File(dir, "sample.bin"); target.writeText("old")
        val client = FakeClient(mutableListOf(FakeResponse(200, 5, "tag1", "date1", body = "hello".toByteArray())))
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/a", target, 100, cachedCopyExists = false))
        check(result is DownloadResult.Downloaded && result.bytes == 5L && result.sha256 == "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824")
        check(target.readText() == "hello" && result.metadata.etag == "tag1")
        dir.deleteRecursively()
    }
    test("conditional validators sent only when cache file exists") {
        val dir = tempDir(); val target = File(dir, "cached.bin"); target.writeText("old")
        val client = FakeClient(mutableListOf(FakeResponse(304, etag = "v2")))
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/file", target, 100, HttpCacheValidators("v1", "date"), true))
        check(result is DownloadResult.NotModified)
        check(client.requested.single().second == mapOf("If-None-Match" to "v1", "If-Modified-Since" to "date"))
        dir.deleteRecursively()
    }
    test("304 without cache fails and does not create a destination") {
        val dir = tempDir(); val target = File(dir, "none.bin")
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(304))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(!target.exists()); dir.deleteRecursively()
    }
    test("content length above cap rejected before body") {
        val dir = tempDir(); val target = File(dir, "cap.bin")
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 101, body = ByteArray(101)))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(!target.exists()); dir.deleteRecursively()
    }
    test("streaming body exceeding cap rejected and prior destination preserved") {
        val dir = tempDir(); val target = File(dir, "preserve.bin"); target.writeText("prior")
        var received = 0L
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, null, body = ByteArray(101)))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false, onProgress = { received = it })) is DownloadResult.Failed)
        check(received == 100L) // no payload byte read beyond the hard cap
        check(target.readText() == "prior"); dir.deleteRecursively()
    }
    test("policy denial occurs before request") {
        val dir = tempDir(); val client = FakeClient(mutableListOf(FakeResponse(200, 1, body = byteArrayOf(1))))
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy().copy(metered = true, wifiOnly = true) }
        check(engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 10, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("policy change during transfer aborts without replacing target") {
        val dir = tempDir(); val target = File(dir, "change.bin"); target.writeText("safe")
        var calls = 0
        val client = FakeClient(mutableListOf(FakeResponse(200, null, body = ByteArray(40))))
        val engine = DownloadEngine(client, publicResolver("example.test")) {
            calls++
            if (calls <= 2) policy() else policy().copy(networkConnected = false)
        }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(target.readText() == "safe"); dir.deleteRecursively()
    }
    test("HTTP 500 marked retryable") {
        val dir = tempDir(); val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(500))), publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 100, cachedCopyExists = false))
        check(result is DownloadResult.Failed && result.retryable && result.httpStatus == 500); dir.deleteRecursively()
    }
    test("redirect to another public HTTPS host accepted but validators not forwarded") {
        val dir = tempDir()
        val resolver = PublicHostResolver { host -> if (host in setOf("example.test", "cdn.test")) listOf(InetAddress.getByName("8.8.8.8")) else emptyList() }
        val client = FakeClient(mutableListOf(FakeResponse(302, location = "https://cdn.test/new"), FakeResponse(200, 3, body = "new".toByteArray())))
        val engine = DownloadEngine(client, resolver) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/old", File(dir, "redirect.bin"), 100, HttpCacheValidators("old"), false))
        check(result is DownloadResult.Downloaded)
        check(client.requested[0].second["If-None-Match"] == null && client.requested[1].second.isEmpty())
        dir.deleteRecursively()
    }
    test("redirect to HTTP downgrade refused") {
        val dir = tempDir(); val client = FakeClient(mutableListOf(FakeResponse(302, location = "http://example.test/plain")))
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/secure", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.size == 1); dir.deleteRecursively()
    }
    test("redirect count capped") {
        val dir = tempDir(); val responses = (0..4).map { FakeResponse(302, location = "https://example.test/$it") }.toMutableList()
        val engine = DownloadEngine(FakeClient(responses), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/start", File(dir, "x"), 100, cachedCopyExists = false, maxRedirects = 2)) is DownloadResult.Failed)
        dir.deleteRecursively()
    }
    test("private literal and localhost rejected before transport") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val engine = DownloadEngine(client, PublicHostResolver { InetAddress.getAllByName(it).toList() }) { policy() }
        check(engine.download(DownloadRequest("https://127.0.0.1/private", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(engine.download(DownloadRequest("https://localhost/private", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("trailing dot hostname, non-standard HTTPS port and URL fragment refused before transport") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val resolver = publicResolver("example.test")
        val engine = DownloadEngine(client, resolver) { policy() }
        listOf("https://example.test./file", "https://example.test:8443/file", "https://example.test/file#frag").forEach { url ->
            check(engine.download(DownloadRequest(url, File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        }
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("strict resolver rejects mixed address sets in engine preflight") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val resolver = StrictPublicHostResolver(RawHostResolver { listOf(InetAddress.getByName("8.8.8.8"), InetAddress.getByName("10.0.0.2")) })
        val engine = DownloadEngine(client, resolver) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("HTTP scheme and URL userinfo refused") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("http://example.test/plain", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(engine.download(DownloadRequest("https://user:pass@example.test/file", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("redirect without location fails") {
        val dir = tempDir(); val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(301))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/start", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        dir.deleteRecursively()
    }
    test("exact cap boundary allowed with declared content length") {
        val dir = tempDir(); val bytes = ByteArray(10)
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 10, body = bytes))), publicResolver("example.test")) { policy(10) }
        val result = engine.download(DownloadRequest("https://example.test/boundary", File(dir, "x"), 10, cachedCopyExists = false))
        check(result is DownloadResult.Downloaded && result.bytes == 10L); dir.deleteRecursively()
    }
    test("unknown-length body exactly at cap fails conservatively without overread") {
        val dir = tempDir(); var received = 0L
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, null, body = ByteArray(10)))), publicResolver("example.test")) { policy(10) }
        val result = engine.download(DownloadRequest("https://example.test/chunked-cap", File(dir, "x"), 10, cachedCopyExists = false, onProgress = { received = it }))
        check(result is DownloadResult.Failed && received == 10L && !File(dir, "x").exists()); dir.deleteRecursively()
    }
    test("body length mismatch fails without replacing previous cache") {
        val dir = tempDir(); val target = File(dir, "mismatch.bin"); target.writeText("old")
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 5, body = "tiny".toByteArray()))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(target.readText() == "old"); dir.deleteRecursively()
    }
    test("HTTP 429 marked retryable") {
        val dir = tempDir(); val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(429))), publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 100, cachedCopyExists = false))
        check(result is DownloadResult.Failed && result.retryable && result.httpStatus == 429); dir.deleteRecursively()
    }
    test("unresolvable host fails closed before transport") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val engine = DownloadEngine(client, PublicHostResolver { emptyList() }) { policy() }
        check(engine.download(DownloadRequest("https://bad.example/file", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("maximum byte cap above global 25 MiB limit rejected") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 26L * 1024 * 1024, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("policy per-item limit smaller than request limit enforced while streaming") {
        val dir = tempDir(); val target = File(dir, "smallcap.bin")
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 20, body = ByteArray(20)))), publicResolver("example.test")) { policy().copy(maxItemBytes = 10) }
        check(engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(!target.exists()); dir.deleteRecursively()
    }
    test("200 empty response is rejected as missing body") {
        val dir = tempDir(); val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 0, body = null))), publicResolver("example.test")) { policy() }
        check(engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        dir.deleteRecursively()
    }
    test("DNS resolving to private IP is blocked before HTTP request") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val resolver = PublicHostResolver { listOf(InetAddress.getByName("10.10.0.5")) }
        val engine = DownloadEngine(client, resolver) { policy() }
        check(engine.download(DownloadRequest("https://public-name.test/file", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("redirect to private destination blocked") {
        val dir = tempDir(); val client = FakeClient(mutableListOf(FakeResponse(302, location = "https://private.test/file")))
        val resolver = PublicHostResolver { host -> if (host == "example.test") listOf(InetAddress.getByName("8.8.8.8")) else listOf(InetAddress.getByName("192.168.1.2")) }
        val engine = DownloadEngine(client, resolver) { policy() }
        check(engine.download(DownloadRequest("https://example.test/start", File(dir, "x"), 100, cachedCopyExists = false)) is DownloadResult.Failed)
        check(client.requested.size == 1); dir.deleteRecursively()
    }
    test("cancel before network request prevents download") {
        val dir = tempDir(); val client = FakeClient(mutableListOf())
        val engine = DownloadEngine(client, publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/file", File(dir, "x"), 100, cachedCopyExists = false, shouldStop = { true }))
        check(result is DownloadResult.Failed && client.requested.isEmpty()); dir.deleteRecursively()
    }
    test("cancel mid-stream preserves prior cache") {
        val dir = tempDir(); val target = File(dir, "cancel.bin"); target.writeText("old")
        var stopCalls = 0
        val engine = DownloadEngine(FakeClient(mutableListOf(FakeResponse(200, 10, body = ByteArray(10)))), publicResolver("example.test")) { policy() }
        val result = engine.download(DownloadRequest("https://example.test/file", target, 100, cachedCopyExists = false, shouldStop = { ++stopCalls >= 2 }))
        check(result is DownloadResult.Failed && target.readText() == "old"); dir.deleteRecursively()
    }
    test("interrupted strong-ETag transfer preserves part and resumes with validated 206") {
        val dir = tempDir(); val target = File(dir, "resume.bin")
        val url = "https://example.test/resume"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        val engine1 = DownloadEngine(first, publicResolver("example.test")) { policy(10) }
        val interrupted = engine1.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(interrupted is DownloadResult.Failed && interrupted.retryable)
        val part = DownloadResumeStore.partialFileFor(target)
        check(part.readText() == "abcd")
        check(DownloadResumeStore.load(target, url, 10)?.partialBytes == 4L)
        val second = FakeClient(mutableListOf(FakeResponse(206, 6, etag = "\"v1\"", contentRange = "bytes 4-9/10", body = "efghij".toByteArray())))
        val engine2 = DownloadEngine(second, publicResolver("example.test")) { policy(10) }
        val fileProgress = mutableListOf<Long>()
        val completed = engine2.download(DownloadRequest(url, target, 10, cachedCopyExists = false, onFileProgress = { fileProgress += it }))
        check(completed is DownloadResult.Downloaded && completed.bytes == 10L && completed.networkBytes == 6L)
        check(target.readText() == "abcdefghij")
        check(fileProgress.last() == 10L)
        check(second.requested.single().second == mapOf("Range" to "bytes=4-", "If-Range" to "\"v1\""))
        check(!part.exists() && !DownloadResumeStore.metadataFileFor(target).exists())
        dir.deleteRecursively()
    }
    test("server ignores Range with 200; engine truncates partial and starts fresh") {
        val dir = tempDir(); val target = File(dir, "ignore-range.bin"); val url = "https://example.test/file"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(DownloadResumeStore.partialFileFor(target).readText() == "abcd")
        val second = FakeClient(mutableListOf(FakeResponse(200, 6, etag = "\"v2\"", body = "NEW123".toByteArray())))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Downloaded && result.bytes == 6L && result.networkBytes == 6L)
        check(target.readText() == "NEW123")
        check(second.requested.single().second["Range"] == "bytes=4-")
        dir.deleteRecursively()
    }
    test("changed or missing strong ETag on 206 discards partial and refuses append") {
        val dir = tempDir(); val target = File(dir, "etag-change.bin"); val url = "https://example.test/file"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        val second = FakeClient(mutableListOf(FakeResponse(206, 6, etag = "\"v2\"", contentRange = "bytes 4-9/10", body = "efghij".toByteArray())))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false)
        )
        check(result is DownloadResult.Failed && !result.retryable)
        check(!target.exists() && !DownloadResumeStore.partialFileFor(target).exists())
        dir.deleteRecursively()
    }
    test("416 clears invalid partial then retries once without Range") {
        val dir = tempDir(); val target = File(dir, "range-416.bin"); val url = "https://example.test/file"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        val second = FakeClient(mutableListOf(FakeResponse(416), FakeResponse(200, 5, etag = "\"v2\"", body = "fresh".toByteArray())))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Downloaded && target.readText() == "fresh")
        check(second.requested[0].second["Range"] == "bytes=4-")
        check(second.requested[1].second.isEmpty())
        dir.deleteRecursively()
    }
    test("resume rejects a partial metadata binding to a different source URL") {
        val dir = tempDir(); val target = File(dir, "source-bind.bin")
        val source = "https://example.test/a"; val other = "https://example.test/b"
        val part = DownloadResumeStore.partialFileFor(target); part.writeText("abcd")
        check(DownloadResumeStore.save(target, source, source, "\"v1\"", 10))
        check(DownloadResumeStore.load(target, other, 10) == null)
        val client = FakeClient(mutableListOf(FakeResponse(200, 4, etag = "\"v2\"", body = "new!".toByteArray())))
        val result = DownloadEngine(client, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(other, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Downloaded && target.readText() == "new!")
        check(client.requested.single().second.isEmpty())
        dir.deleteRecursively()
    }
    test("partial transfer interruption on resume keeps updated safe offset") {
        val dir = tempDir(); val target = File(dir, "second-interruption.bin"); val url = "https://example.test/file"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 3)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        val second = FakeClient(mutableListOf(FakeResponse(206, 7, etag = "\"v1\"", contentRange = "bytes 3-9/10", body = "defghij".toByteArray(), failAfterBytes = 2)))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Failed && result.retryable)
        check(DownloadResumeStore.partialFileFor(target).readText() == "abcde")
        check(DownloadResumeStore.load(target, url, 10)?.partialBytes == 5L)
        dir.deleteRecursively()
    }
    test("worker stop after partial payload keeps a safe resume state") {
        val dir = tempDir(); val target = File(dir, "worker-stop.bin"); val url = "https://example.test/stop"
        var stopChecks = 0
        val client = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"stop-v1\"", body = "abcdefghij".toByteArray(), maxChunkBytes = 4)))
        val result = DownloadEngine(client, publicResolver("example.test")) { policy(10) }.download(
            DownloadRequest(url, target, 10, cachedCopyExists = false, shouldStop = { ++stopChecks >= 4 })
        )
        check(result is DownloadResult.Failed && result.retryable)
        check(DownloadResumeStore.load(target, url, 10)?.partialBytes == 4L)
        dir.deleteRecursively()
    }
    test("transient 503 keeps a previously validated partial for retry") {
        val dir = tempDir(); val target = File(dir, "retry-503.bin"); val url = "https://example.test/retry"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        val second = FakeClient(mutableListOf(FakeResponse(503)))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Failed && result.retryable)
        check(DownloadResumeStore.load(target, url, 10)?.partialBytes == 4L)
        dir.deleteRecursively()
    }
    test("resume response with non-final range is rejected instead of append") {
        val dir = tempDir(); val target = File(dir, "nonfinal-range.bin"); val url = "https://example.test/nonfinal"
        val first = FakeClient(mutableListOf(FakeResponse(200, 10, etag = "\"v1\"", body = "abcdefghij".toByteArray(), failAfterBytes = 4)))
        DownloadEngine(first, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        val second = FakeClient(mutableListOf(FakeResponse(206, 3, etag = "\"v1\"", contentRange = "bytes 4-6/10", body = "efg".toByteArray())))
        val result = DownloadEngine(second, publicResolver("example.test")) { policy(10) }.download(DownloadRequest(url, target, 10, cachedCopyExists = false))
        check(result is DownloadResult.Failed && !result.retryable)
        check(!DownloadResumeStore.partialFileFor(target).exists())
        dir.deleteRecursively()
    }
    println("$passed DownloadEngine tests passed")
}
