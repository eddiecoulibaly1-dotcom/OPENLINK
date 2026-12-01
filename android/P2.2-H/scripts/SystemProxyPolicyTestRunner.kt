package com.openlinkrf.mobile

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

private class FixedProxySelector(
    private val routes: List<Proxy>,
    private val fail: Boolean = false
) : ProxySelector() {
    override fun select(uri: URI): List<Proxy> {
        if (fail) throw IllegalStateException("selector unavailable")
        return routes
    }

    override fun connectFailed(uri: URI, sa: SocketAddress, ioe: IOException) = Unit
}

fun main() {
    val uri = URI("https://example.com/file.bin")
    var count = 0
    fun check(name: String, expected: Boolean, selector: ProxySelector?) {
        val actual = SystemProxyPolicy.evaluate(uri, selector).allowDirectTransport
        check(actual == expected) { "$name: expected $expected, got $actual" }
        println("PASS: $name")
        count++
    }

    check("missing system selector fails closed", false, null)
    check("explicit DIRECT route permits pinned transport", true, FixedProxySelector(listOf(Proxy.NO_PROXY)))
    check("HTTP proxy blocks direct transport", false, FixedProxySelector(listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 8080)))))
    check("SOCKS proxy blocks direct transport", false, FixedProxySelector(listOf(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", 1080)))))
    check("mixed direct and proxy routes fail closed", false, FixedProxySelector(listOf(Proxy.NO_PROXY, Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 8080)))))
    check("empty system route list fails closed", false, FixedProxySelector(emptyList()))
    check("proxy selector exception fails closed", false, FixedProxySelector(emptyList(), fail = true))

    println("$count SystemProxyPolicy tests passed")
}
