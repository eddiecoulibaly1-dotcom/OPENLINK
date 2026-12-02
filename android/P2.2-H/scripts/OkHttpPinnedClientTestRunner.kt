package com.openlinkrf.mobile

import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.TestOkHttp
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.io.IOException

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private class DirectSelector : ProxySelector() {
    override fun select(uri: java.net.URI): List<Proxy> = listOf(Proxy.NO_PROXY)
    override fun connectFailed(uri: java.net.URI, sa: SocketAddress, ioe: IOException) = Unit
}
private class ProxySelectorStub : ProxySelector() {
    override fun select(uri: java.net.URI): List<Proxy> =
        listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("proxy.test", 8080)))
    override fun connectFailed(uri: java.net.URI, sa: SocketAddress, ioe: IOException) = Unit
}
private fun publicResolver() = StrictPublicHostResolver(
    RawHostResolver { listOf(InetAddress.getByName("8.8.8.8")) }
)

fun main() {
    val previous = ProxySelector.getDefault()
    ProxySelector.setDefault(DirectSelector())
    try {
        test("206 response body exposed for resume") {
            TestOkHttp.responseFactory = {
                Response(206, mapOf("Content-Length" to "4", "Content-Range" to "bytes 4-7/8", "ETag" to "\"v1\""),
                    ResponseBody("part".toByteArray()))
            }
            val response = OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file",
                mapOf("Range" to "bytes=4-", "If-Range" to "\"v1\""),
                1000,
                1000
            )
            check(response.status == 206 && response.body?.readBytes()?.decodeToString() == "part")
            check(response.contentRange == "bytes 4-7/8" && response.etag == "\"v1\"")
            response.close()
        }
        test("200 full response body exposed") {
            TestOkHttp.responseFactory = {
                Response(200, mapOf("Content-Length" to "5"), ResponseBody("hello".toByteArray()))
            }
            val response = OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file", emptyMap(), 1000, 1000
            )
            check(response.body?.readBytes()?.decodeToString() == "hello")
            response.close()
        }
        test("successful response with absent body remains explicit null") {
            TestOkHttp.responseFactory = { Response(200, emptyMap(), null) }
            val response = OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file", emptyMap(), 1000, 1000
            )
            check(response.status == 200 && response.body == null)
            response.close()
        }
        test("304 metadata response has no body") {
            TestOkHttp.responseFactory = {
                Response(304, mapOf("ETag" to "\"cached\""), ResponseBody(byteArrayOf()))
            }
            val response = OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file", mapOf("If-None-Match" to "\"old\""), 1000, 1000
            )
            check(response.status == 304 && response.body == null && response.etag == "\"cached\"")
            response.close()
        }
        test("redirect response has location and no body") {
            TestOkHttp.responseFactory = {
                Response(302, mapOf("Location" to "https://cdn.test/file"), ResponseBody(byteArrayOf()))
            }
            val response = OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file", emptyMap(), 1000, 1000
            )
            check(response.status == 302 && response.location == "https://cdn.test/file" && response.body == null)
            response.close()
        }
        test("only cache and resume headers forwarded") {
            TestOkHttp.responseFactory = { Response(200, emptyMap(), ResponseBody(byteArrayOf())) }
            OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                "https://example.test/file",
                mapOf(
                    "If-None-Match" to "v1",
                    "If-Modified-Since" to "date",
                    "Range" to "bytes=2-",
                    "If-Range" to "\"v1\"",
                    "Authorization" to "secret",
                    "Cookie" to "secret",
                    "X-Other" to "secret"
                ),
                1000,
                1000
            )
            val headers = TestOkHttp.lastRequest!!.headers
            check(
                headers["If-None-Match"] == "v1" &&
                    headers["If-Modified-Since"] == "date" &&
                    headers["Range"] == "bytes=2-" &&
                    headers["If-Range"] == "\"v1\""
            )
            check(headers.keys.none {
                it.equals("Authorization", true) ||
                    it.equals("Cookie", true) ||
                    it.equals("X-Other", true)
            })
            check(headers["Accept-Encoding"] == "identity")
        }
        test("private DNS answer fails before response creation") {
            TestOkHttp.responseFactory = { error("HTTP response must not be reached") }
            val resolver = StrictPublicHostResolver(
                RawHostResolver { listOf(InetAddress.getByName("192.168.1.1")) }
            )
            check(runCatching {
                OkHttpPinnedDownloadHttpClient(resolver).open(
                    "https://example.test/file", emptyMap(), 1000, 1000
                )
            }.isFailure)
        }
        test("configured system proxy blocks direct transport") {
            ProxySelector.setDefault(ProxySelectorStub())
            TestOkHttp.responseFactory = { error("HTTP response must not be reached") }
            check(runCatching {
                OkHttpPinnedDownloadHttpClient(publicResolver()).open(
                    "https://example.test/file", emptyMap(), 1000, 1000
                )
            }.isFailure)
        }
    } finally {
        ProxySelector.setDefault(previous)
    }
    println("$passed pinned OkHttp adapter tests passed")
}
