package com.openlinkrf.mobile

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}

fun main() {
    val tag = ResumeValidator("\"v1\"")
    test("strong ETag accepted, weak and malformed ETags rejected") {
        check(ResumeValidator.from("\"abc\"") != null)
        check(ResumeValidator.from("W/\"abc\"") == null)
        check(ResumeValidator.from("abc") == null)
        check(ResumeValidator.from(null) == null)
    }
    test("Range and If-Range headers use byte offset and exact strong validator") {
        check(DownloadResumeProtocol.requestHeaders(120, tag) == mapOf("Range" to "bytes=120-", "If-Range" to "\"v1\""))
    }
    test("Content-Range canonical syntax parsed") {
        check(DownloadResumeProtocol.parseContentRange("bytes 100-199/500") == ParsedContentRange(100, 199, 500))
        check(DownloadResumeProtocol.parseContentRange(" bytes 0-0/1 ") == ParsedContentRange(0, 0, 1))
    }
    test("Content-Range malformed, overflow and invalid boundaries rejected") {
        listOf(null, "bytes */500", "bytes 1-0/500", "bytes 0-5/5", "bytes 0-5/*", "bytes 0-5/6x", "bytes 0-5/6/7", "bytes 9223372036854775808-9223372036854775809/9223372036854775810").forEach { check(DownloadResumeProtocol.parseContentRange(it) == null) }
    }
    test("206 accepted only with matching offset, ETag and segment length") {
        val accepted = DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 100-199/300", "\"v1\"", 100, 300)
        check(accepted is ResumeResponseDecision.Accept && accepted.range.total == 300L && accepted.range.segmentBytes == 100L)
    }
    test("server ignoring Range with 200 requests safe fresh restart") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 200, null, "\"v1\"", 300, 500) is ResumeResponseDecision.RestartFresh)
    }
    test("416 requests discard and restart rather than append") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 416, "bytes */90", "\"v1\"", 0, 500) is ResumeResponseDecision.RestartFresh)
    }
    test("wrong range offset rejected") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 99-199/300", "\"v1\"", 101, 300) is ResumeResponseDecision.Reject)
    }
    test("weak, missing or changed ETag rejected") {
        listOf("W/\"v1\"", null, "\"v2\"").forEach { etag ->
            check(DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 100-199/300", etag, 100, 300) is ResumeResponseDecision.Reject)
        }
    }
    test("declared segment length mismatch rejected") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 100-199/300", "\"v1\"", 99, 300) is ResumeResponseDecision.Reject)
    }
    test("remote total and segment cannot exceed hard cap") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 100-199/500", "\"v1\"", 100, 150) is ResumeResponseDecision.Reject)
        check(DownloadResumeProtocol.validateResponse(100, tag, 206, "bytes 100-199/300", "\"v1\"", 100, 150) is ResumeResponseDecision.Reject)
    }
    test("unexpected status rejected") {
        check(DownloadResumeProtocol.validateResponse(100, tag, 204, null, "\"v1\"", 0, 300) is ResumeResponseDecision.Reject)
    }
    println("$passed DownloadResumeProtocol tests passed")
}
