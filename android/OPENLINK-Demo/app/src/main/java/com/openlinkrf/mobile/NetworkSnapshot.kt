package com.openlinkrf.mobile

enum class NetworkTransport {
    NONE, WIFI, CELLULAR, ETHERNET, OTHER
}

enum class RoamingState {
    NOT_APPLICABLE, NOT_ROAMING, ROAMING_OR_UNKNOWN
}

data class NetworkSnapshot(
    val transport: NetworkTransport,
    val hasInternetCapability: Boolean,
    val validated: Boolean,
    val meteredOrUnknown: Boolean,
    val roaming: RoamingState,
    val vpnActive: Boolean,
    val estimatedDownstreamKbps: Int?,
    val estimatedUpstreamKbps: Int?
) {
    companion object {
        fun from(
            hasNetwork: Boolean,
            wifi: Boolean = false,
            cellular: Boolean = false,
            ethernet: Boolean = false,
            hasInternetCapability: Boolean = false,
            validated: Boolean = false,
            notMetered: Boolean = false,
            notRoaming: Boolean = false,
            vpn: Boolean = false,
            estimatedDownstreamKbps: Int = 0,
            estimatedUpstreamKbps: Int = 0
        ): NetworkSnapshot {
            if (!hasNetwork) {
                return NetworkSnapshot(
                    transport = NetworkTransport.NONE,
                    hasInternetCapability = false,
                    validated = false,
                    meteredOrUnknown = true,
                    roaming = RoamingState.NOT_APPLICABLE,
                    vpnActive = false,
                    estimatedDownstreamKbps = null,
                    estimatedUpstreamKbps = null
                )
            }

            val transport = when {
                wifi -> NetworkTransport.WIFI
                cellular -> NetworkTransport.CELLULAR
                ethernet -> NetworkTransport.ETHERNET
                else -> NetworkTransport.OTHER
            }

            val roaming = when {
                !cellular -> RoamingState.NOT_APPLICABLE
                notRoaming -> RoamingState.NOT_ROAMING
                else -> RoamingState.ROAMING_OR_UNKNOWN
            }

            return NetworkSnapshot(
                transport = transport,
                hasInternetCapability = hasInternetCapability,
                validated = validated,
                meteredOrUnknown = !notMetered,
                roaming = roaming,
                vpnActive = vpn,
                estimatedDownstreamKbps = estimatedDownstreamKbps.takeIf { it > 0 },
                estimatedUpstreamKbps = estimatedUpstreamKbps.takeIf { it > 0 }
            )
        }
    }
}
