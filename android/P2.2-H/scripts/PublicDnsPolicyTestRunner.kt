package com.openlinkrf.mobile

import java.net.InetAddress
import java.net.UnknownHostException

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun ip(value: String) = InetAddress.getByName(value)

fun main() {
    test("canonical DNS hostname normalized to lowercase ASCII") {
        check(HostNamePolicy.canonicalize("ExAmPlE.test") == "example.test")
    }
    test("IDN converted to ASCII canonical form") {
        check(HostNamePolicy.canonicalize("bücher.example") == "xn--bcher-kva.example")
    }
    test("trailing dot rejected instead of normalized") { check(HostNamePolicy.canonicalize("example.test.") == null) }
    test("localhost and local suffixes rejected") {
        listOf("localhost", "a.localhost", "router.local", "host.internal", "host.lan", "host.home", "host.home.arpa", "host.intranet", "x.onion").forEach {
            check(HostNamePolicy.canonicalize(it) == null) { "$it unexpectedly accepted" }
        }
    }
    test("malformed DNS labels rejected") {
        listOf("-bad.example", "bad-.example", "a..b", "a b", "bad_host", "..bad").forEach {
            check(HostNamePolicy.canonicalize(it) == null) { "$it unexpectedly accepted" }
        }
    }
    test("strict IPv4 dotted quad accepted only when globally routable") {
        check(HostNamePolicy.canonicalize("8.8.8.8") == "8.8.8.8")
        check(HostNamePolicy.canonicalize("001.002.003.004") == null)
        check(HostNamePolicy.canonicalize("8.8.8") == null)
    }
    test("public IPv4 ranges accepted") {
        listOf("8.8.8.8", "1.1.1.1", "93.184.216.34").forEach { check(PublicAddressPolicy.isGloballyRoutable(ip(it))) }
    }
    test("private and special IPv4 ranges rejected") {
        listOf("0.1.2.3", "10.1.2.3", "100.64.0.1", "100.127.255.254", "127.0.0.1", "169.254.1.1", "172.16.0.1", "172.31.255.255", "192.0.0.8", "192.0.2.1", "192.88.99.1", "192.168.1.1", "192.52.193.1", "192.175.48.1", "198.18.0.1", "198.51.100.1", "203.0.113.1", "224.0.0.1", "240.0.0.1", "255.255.255.255").forEach {
            check(!PublicAddressPolicy.isGloballyRoutable(ip(it))) { "$it unexpectedly accepted" }
        }
    }
    test("bracketed public IPv6 URL literal canonicalizes") {
        check(HostNamePolicy.canonicalize("[2001:4860:4860::8888]")?.contains(":") == true)
    }
    test("global IPv6 accepted") { check(PublicAddressPolicy.isGloballyRoutable(ip("2001:4860:4860::8888"))) }
    test("IPv6 ULA, loopback, link-local and multicast rejected") {
        listOf("fc00::1", "fd00::1", "::1", "fe80::1", "ff02::1", "2001:db8::1", "2001:0::1", "2001:20::1", "2002::1", "3ffe::1", "3fff::1").forEach {
            check(!PublicAddressPolicy.isGloballyRoutable(ip(it))) { "$it unexpectedly accepted" }
        }
    }
    test("strict resolver canonicalizes before raw DNS") {
        var seen = ""
        val resolver = StrictPublicHostResolver(RawHostResolver { host -> seen = host; listOf(ip("8.8.8.8") ) })
        check(resolver.resolve("ExAmPlE.test").single().hostAddress == "8.8.8.8")
        check(seen == "example.test")
    }
    test("mixed public and private DNS answer fails closed") {
        val resolver = StrictPublicHostResolver(RawHostResolver { listOf(ip("8.8.8.8"), ip("192.168.1.2")) })
        check(runCatching { resolver.resolve("example.test") }.exceptionOrNull() is UnknownHostException)
    }
    test("empty DNS answer fails closed") {
        val resolver = StrictPublicHostResolver(RawHostResolver { emptyList() })
        check(runCatching { resolver.resolve("example.test") }.exceptionOrNull() is UnknownHostException)
    }
    test("literal public IP bypasses DNS but is policy checked") {
        var called = false
        val resolver = StrictPublicHostResolver(RawHostResolver { called = true; emptyList() })
        check(resolver.resolve("8.8.8.8").single().hostAddress == "8.8.8.8")
        check(!called)
        check(runCatching { resolver.resolve("192.168.1.2") }.exceptionOrNull() is UnknownHostException)
    }
    test("CIDR matcher checks IPv4 prefix boundaries") {
        val range = CidrRange.parse("192.31.196.0/24")
        check(range.contains(ip("192.31.196.1")))
        check(range.contains(ip("192.31.196.255")))
        check(!range.contains(ip("192.31.197.0")))
    }
    test("CIDR matcher checks IPv6 prefix boundaries") {
        val range = CidrRange.parse("2001:4:112::/48")
        check(range.contains(ip("2001:4:112::1")))
        check(!range.contains(ip("2001:4:113::1")))
    }
    test("IANA snapshot includes both address families and conservative global exceptions") {
        val ranges = IanaSpecialRanges.snapshotRanges()
        check(ranges.any { it.contains('.') })
        check(ranges.any { it.contains(':') })
        check(ranges.contains("192.31.196.0/24"))
        check(ranges.contains("2620:4f:8000::/48"))
    }
    test("IPv4 IANA special-purpose ranges are denied including globally reachable entries") {
        listOf("192.31.196.1", "192.52.193.2", "192.175.48.3", "192.0.0.9", "192.0.0.10").forEach {
            check(!PublicAddressPolicy.isGloballyRoutable(ip(it))) { "$it unexpectedly accepted" }
        }
    }
    test("IPv4 public neighbors outside special ranges remain eligible") {
        listOf("192.31.195.1", "192.31.197.1", "192.52.192.1", "192.52.194.1", "192.175.47.1", "192.175.49.1").forEach {
            check(PublicAddressPolicy.isGloballyRoutable(ip(it))) { "$it unexpectedly rejected" }
        }
    }
    test("IPv6 IANA special-purpose prefixes denied conservatively") {
        listOf("64:ff9b::1", "64:ff9b:1::1", "100::1", "100:0:0:1::1", "2001:3::1", "2001:4:112::1", "2620:4f:8000::1", "5f00::1", "3ffe::1").forEach {
            check(!PublicAddressPolicy.isGloballyRoutable(ip(it))) { "$it unexpectedly accepted" }
        }
    }
    test("global IPv6 address outside special prefixes remains eligible") {
        listOf("2001:4860:4860::8888", "2606:4700:4700::1111").forEach {
            check(PublicAddressPolicy.isGloballyRoutable(ip(it)))
        }
    }
    test("IPv4 and IPv6 registry range counts are non-empty") {
        check(IanaSpecialRanges.snapshotRanges().size >= 35)
    }
    test("CIDR invalid prefix fails validation") {
        check(runCatching { CidrRange.parse("192.0.2.0/33") }.isFailure)
        check(runCatching { CidrRange.parse("2001:db8::/129") }.isFailure)
    }
    test("resolver exceptions fail closed") {
        val resolver = StrictPublicHostResolver(RawHostResolver { throw UnknownHostException("test") })
        check(runCatching { resolver.resolve("example.test") }.exceptionOrNull() is UnknownHostException)
    }
    println("$passed public DNS policy tests passed")
}
