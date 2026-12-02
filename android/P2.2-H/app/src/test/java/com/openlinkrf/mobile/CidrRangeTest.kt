package com.openlinkrf.mobile

import java.net.Inet6Address
import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CidrRangeTest {
    @Test
    fun ipv4PrefixMatchesOnlyAddressesInsideRange() {
        val range = CidrRange.parse("192.0.2.0/24")
        assertTrue(range.contains(InetAddress.getByName("192.0.2.255")))
        assertFalse(range.contains(InetAddress.getByName("192.0.3.1")))
    }

    @Test
    fun ipv6PrefixMatchesOnlyAddressesInsideRange() {
        val range = CidrRange.parse("2001:db8::/32")
        assertTrue(range.contains(InetAddress.getByName("2001:db8:1234::1")))
        assertFalse(range.contains(InetAddress.getByName("2001:db9::1")))
    }

    @Test
    fun ipv4MappedIpv6PrefixRetainsSixteenByteFamily() {
        val range = CidrRange.parse("::ffff:192.0.2.0/120")
        val mappedBytes = byteArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
            0xff.toByte(), 0xff.toByte(),
            192.toByte(), 0, 2, 33
        )
        val mappedAddress = Inet6Address.getByAddress(null, mappedBytes, -1)
        assertTrue(range.contains(mappedAddress))
    }

    @Test
    fun equivalentNetworkAddressesHaveValueEquality() {
        val first = CidrRange.parse("192.0.2.0/24")
        val second = CidrRange.parse("192.0.2.99/24")
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun invalidPrefixIsRejected() {
        try {
            CidrRange.parse("192.0.2.0/33")
            throw AssertionError("Out-of-range prefix should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
