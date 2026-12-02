package com.openlinkrf.mobile

import java.net.InetAddress

/**
 * Immutable, byte-oriented CIDR matcher supporting IPv4 and IPv6.
 *
 * This is intentionally a regular class rather than a data class: a generated
 * data-class copy() method would expose the private constructor and allow callers
 * to create ranges with unvalidated prefix lengths or mutable network bytes.
 */
class CidrRange private constructor(
    network: ByteArray,
    val prefixLength: Int,
    val display: String
) {
    private val networkBytes: ByteArray = network.copyOf()

    fun contains(address: InetAddress): Boolean {
        val bytes = address.address
        if (bytes.size != networkBytes.size) return false
        val fullBytes = prefixLength / 8
        val remainingBits = prefixLength % 8
        for (index in 0 until fullBytes) {
            if (bytes[index] != networkBytes[index]) return false
        }
        if (remainingBits == 0) return true
        val mask = (0xff shl (8 - remainingBits)) and 0xff
        return (bytes[fullBytes].toInt() and mask) ==
            (networkBytes[fullBytes].toInt() and mask)
    }

    override fun equals(other: Any?): Boolean =
        other is CidrRange &&
            prefixLength == other.prefixLength &&
            networkBytes.contentEquals(other.networkBytes)

    override fun hashCode(): Int =
        31 * networkBytes.contentHashCode() + prefixLength

    override fun toString(): String = display

    companion object {
        fun parse(cidr: String): CidrRange {
            val parts = cidr.split('/')
            require(parts.size == 2) { "CIDR must include prefix: $cidr" }
            val network = parseAddressBytes(parts[0])
            val prefix = parts[1].toIntOrNull()
                ?: throw IllegalArgumentException("Invalid CIDR prefix: $cidr")
            require(prefix in 0..(network.size * 8)) { "Prefix out of range: $cidr" }

            val fullBytes = prefix / 8
            val remainingBits = prefix % 8
            if (remainingBits > 0 && fullBytes < network.size) {
                val mask = (0xff shl (8 - remainingBits)) and 0xff
                network[fullBytes] =
                    (network[fullBytes].toInt() and mask).toByte()
            }
            val firstZero = fullBytes + if (remainingBits > 0) 1 else 0
            for (index in firstZero until network.size) network[index] = 0
            return CidrRange(network, prefix, cidr)
        }

        private fun parseAddressBytes(value: String): ByteArray {
            require(!value.contains('%')) {
                "Scoped addresses are not valid CIDR networks"
            }
            if (!value.contains(':')) {
                val octets = value.split('.')
                require(octets.size == 4) { "Invalid IPv4 network: $value" }
                return octets.map { octet ->
                    val parsed = octet.toIntOrNull()
                    require(
                        parsed != null &&
                            parsed in 0..255 &&
                            octet == parsed.toString()
                    ) { "Invalid IPv4 octet: $octet" }
                    parsed.toByte()
                }.toByteArray()
            }

            // Parse IPv6 directly to 16 bytes so IPv4-mapped IPv6 prefixes are
            // not collapsed by InetAddress during CIDR parsing.
            val halves = value.split("::", limit = 2)
            require(halves.size <= 2) { "Invalid IPv6 compression: $value" }

            fun groups(text: String): List<Int> {
                if (text.isEmpty()) return emptyList()
                val tokens = text.split(':')
                val result = mutableListOf<Int>()
                for (token in tokens) {
                    if (token.contains('.')) {
                        val ipv4 = parseAddressBytes(token)
                        require(ipv4.size == 4) {
                            "Invalid embedded IPv4: $token"
                        }
                        result += ((ipv4[0].toInt() and 0xff) shl 8) or
                            (ipv4[1].toInt() and 0xff)
                        result += ((ipv4[2].toInt() and 0xff) shl 8) or
                            (ipv4[3].toInt() and 0xff)
                    } else {
                        require(
                            token.length in 1..4 &&
                                token.all {
                                    it.isDigit() || it.lowercaseChar() in 'a'..'f'
                                }
                        ) { "Invalid IPv6 group: $token" }
                        result += token.toInt(16)
                    }
                }
                return result
            }

            val left = groups(halves[0])
            val right = if (halves.size == 2) groups(halves[1]) else emptyList()
            val missing = 8 - left.size - right.size
            if (halves.size == 2) {
                require(missing >= 1) { "Invalid IPv6 compression: $value" }
            } else {
                require(missing == 0) { "IPv6 must contain eight groups: $value" }
            }
            val all = left +
                List(if (halves.size == 2) missing else 0) { 0 } +
                right
            require(all.size == 8) { "Invalid IPv6 group count: $value" }
            return ByteArray(16) { index ->
                val group = all[index / 2]
                if (index % 2 == 0) (group shr 8).toByte() else group.toByte()
            }
        }
    }
}
