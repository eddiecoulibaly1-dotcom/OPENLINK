package com.openlinkrf.mobile

import java.util.Locale

object BandwidthEstimateFormatter {
    fun formatKbps(value: Int?): String? {
        if (value == null || value <= 0) return null
        return if (value >= 1_000) {
            String.format(Locale.ROOT, "%.1f Mbit/s", value / 1_000.0)
        } else {
            "${value} kbit/s"
        }
    }

    fun summary(snapshot: NetworkSnapshot): String {
        val downstream = formatKbps(snapshot.estimatedDownstreamKbps)
        val upstream = formatKbps(snapshot.estimatedUpstreamKbps)
        if (downstream == null && upstream == null) {
            return "Estimations de bande passante Android : indisponibles."
        }
        return buildString {
            append("Estimations Android du premier saut : ")
            append("réception ${downstream ?: "indisponible"} ; ")
            append("envoi ${upstream ?: "indisponible"}. ")
            append("Ce ne sont pas des mesures de débit Internet.")
        }
    }
}
