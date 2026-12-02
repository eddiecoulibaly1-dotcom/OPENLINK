package com.openlinkrf.mobile

import java.net.Proxy
import java.net.ProxySelector
import java.net.URI

/**
 * Prevents a DNS-pinned downloader from silently bypassing a proxy selected by the platform.
 * Direct transport is permitted only when the platform selector explicitly returns DIRECT.
 * Missing selectors, empty routes, proxy routes and selector errors fail closed.
 *
 * This policy intentionally does not implement proxy transport. A configured proxy may be
 * legitimate and required; in that case the caller must defer the download rather than bypass it.
 */
data class SystemProxyDecision(
    val allowDirectTransport: Boolean,
    val reason: String
)

object SystemProxyPolicy {
    fun evaluate(uri: URI, selector: ProxySelector?): SystemProxyDecision {
        if (selector == null) {
            return SystemProxyDecision(
                false,
                "No system proxy selector is available; direct transport is refused because the route cannot be verified."
            )
        }

        val selected = try {
            selector.select(uri)
        } catch (_: Exception) {
            return SystemProxyDecision(
                false,
                "The system proxy route could not be checked; download refused."
            )
        }

        if (selected.isNullOrEmpty()) {
            return SystemProxyDecision(
                false,
                "The system proxy selector returned no verifiable route."
            )
        }

        if (selected.any { it != Proxy.NO_PROXY }) {
            return SystemProxyDecision(
                false,
                "A system proxy route is configured. Direct transport is refused rather than bypassing that proxy."
            )
        }

        return SystemProxyDecision(
            true,
            "The system proxy selector explicitly selected a direct connection."
        )
    }
}
