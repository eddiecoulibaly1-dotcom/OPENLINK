package com.openlinkrf.mobile

import java.net.IDN
import java.net.InetAddress
import java.net.UnknownHostException

/** Resolver seam for deterministic tests; production delegates to the platform resolver. */
fun interface RawHostResolver {
    fun resolve(host: String): List<InetAddress>
}

/** Strict normalization for user-supplied HTTPS hosts. Trailing-dot names are rejected, not normalized. */
object HostNamePolicy {
    fun canonicalize(host: String): String? {
        if (host.isBlank() || host != host.trim() || host.endsWith('.') || host.contains('%')) return null
        val lower = host.lowercase()
        if (lower == "localhost" || lower.endsWith(".localhost") || lower.endsWith(".local") ||
            lower.endsWith(".internal") || lower.endsWith(".lan") || lower.endsWith(".home") ||
            lower.endsWith(".home.arpa") || lower.endsWith(".intranet") || lower.endsWith(".onion")
        ) return null

        // IP literals are accepted only in canonical IPv4 dotted-quad or IPv6 form.
        if (lower.contains(':')) {
            val parsed = try { InetAddress.getByName(lower) } catch (_: Exception) { return null }
            if (parsed !is java.net.Inet6Address || !PublicAddressPolicy.isGloballyRoutable(parsed)) return null
            return parsed.hostAddress?.lowercase()?.substringBefore('%')
        }
        if (lower.all { it.isDigit() || it == '.' }) {
            val octets = lower.split('.')
            if (octets.size != 4 || octets.any { it.isEmpty() || it.length > 3 || (it.length > 1 && it.startsWith("0")) || it.toIntOrNull() !in 0..255 }) return null
            val address = try { InetAddress.getByName(octets.joinToString(".")) } catch (_: Exception) { return null }
            if (!PublicAddressPolicy.isGloballyRoutable(address)) return null
            return octets.joinToString(".") { it.toInt().toString() }
        }
        val ascii = try { IDN.toASCII(lower, IDN.USE_STD3_ASCII_RULES).lowercase() } catch (_: Exception) { return null }
        if (ascii.length !in 1..253 || ascii.startsWith('.') || ascii.endsWith('.') || ascii.contains("..")) return null
        if (ascii.split('.').any { it.length !in 1..63 || it.startsWith('-') || it.endsWith('-') }) return null
        if (!ascii.all { it.isLetterOrDigit() || it == '-' || it == '.' }) return null
        return ascii
    }

    fun isIpLiteral(host: String): Boolean = host.contains(':') || host.all { it.isDigit() || it == '.' }
}

/** Conservative public-address policy: reject platform special addresses and the IANA special-purpose snapshot. */
object PublicAddressPolicy {
    fun isGloballyRoutable(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
            address.isSiteLocalAddress || address.isMulticastAddress
        ) return false
        val bytes = address.address.map { it.toInt() and 0xff }
        if (bytes.size == 4) {
            val first = bytes[0]
            // Only IPv4 unicast space outside special/reserved IANA prefixes is accepted.
            if (first == 0 || first >= 224) return false
            if (IanaSpecialRanges.isSpecial(address)) return false
            return true
        }
        if (bytes.size == 16) {
            // Only global-unicast 2000::/3, with all special-purpose prefixes excluded.
            if (bytes[0] !in 0x20..0x3f) return false
            if (IanaSpecialRanges.isSpecial(address)) return false
            return true
        }
        return false
    }
}

/** Resolves once per connection and returns only validated addresses; any mixed/private answer fails closed. */
class StrictPublicHostResolver(
    private val rawResolver: RawHostResolver = RawHostResolver { InetAddress.getAllByName(it).toList() }
) : PublicHostResolver {
    override fun resolve(host: String): List<InetAddress> {
        val canonical = HostNamePolicy.canonicalize(host) ?: throw UnknownHostException("Host refusé par la politique OPENLINK.")
        val addresses = if (HostNamePolicy.isIpLiteral(canonical)) {
            listOf(InetAddress.getByName(canonical))
        } else {
            rawResolver.resolve(canonical)
        }
        if (addresses.isEmpty() || addresses.any { !PublicAddressPolicy.isGloballyRoutable(it) }) {
            throw UnknownHostException("DNS public non sûr : résultat vide, privé ou spécial.")
        }
        return addresses.toList()
    }
}
