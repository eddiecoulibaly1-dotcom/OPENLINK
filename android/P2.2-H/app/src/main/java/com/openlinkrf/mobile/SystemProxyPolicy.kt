package com.openlinkrf.mobile

import java.net.Proxy
import java.net.ProxySelector
import java.net.URI

/**
 * Prevents OPENLINK's DNS-pinned downloader from silently bypassing a proxy selected by Android.
 * Direct transport is permitted only when the platform selector explicitly returns DIRECT.
 * A missing selector means the platform exposes no proxy selector; an empty/error result fails closed.
 */
data class SystemProxyDecision(
    val allowDirectTransport: Boolean,
    val reason: String
)

object SystemProxyPolicy {
    fun evaluate(uri: URI, selector: ProxySelector?): SystemProxyDecision {
        if (selector == null) {
            return SystemProxyDecision(false, "Aucun sélecteur proxy système disponible; OPENLINK refuse le transport direct faute de pouvoir vérifier la route.")
        }
        val selected = try {
            selector.select(uri)
        } catch (_: Exception) {
            return SystemProxyDecision(false, "Impossible de vérifier le proxy système; téléchargement refusé par prudence.")
        }
        if (selected.isNullOrEmpty()) {
            return SystemProxyDecision(false, "Le sélecteur proxy système n'a fourni aucune route vérifiable.")
        }
        if (selected.any { it != Proxy.NO_PROXY }) {
            return SystemProxyDecision(false, "Un proxy système est configuré. OPENLINK refuse le téléchargement direct plutôt que de contourner ce proxy ou de relâcher la validation DNS.")
        }
        return SystemProxyDecision(true, "Le sélecteur système indique explicitement une connexion directe.")
    }
}
