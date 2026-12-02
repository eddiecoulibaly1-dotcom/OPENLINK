package com.openlinkrf.mobile

/**
 * Small immutable state reducer for Android's default-network callback lifecycle.
 *
 * onAvailable() intentionally does not trigger a synchronous
 * ConnectivityManager.getNetworkCapabilities() lookup. The authoritative snapshot
 * is accepted only from onCapabilitiesChanged(), as recommended by Android.
 */
data class DefaultNetworkCallbackState(
    val hasDefaultNetwork: Boolean,
    val awaitingCapabilities: Boolean
) {
    fun onAvailable(): DefaultNetworkCallbackState =
        copy(hasDefaultNetwork = true, awaitingCapabilities = true)

    fun onCapabilitiesChanged(): DefaultNetworkCallbackState =
        copy(hasDefaultNetwork = true, awaitingCapabilities = false)

    fun onLost(): DefaultNetworkCallbackState =
        copy(hasDefaultNetwork = false, awaitingCapabilities = false)

    companion object {
        val INITIAL = DefaultNetworkCallbackState(
            hasDefaultNetwork = false,
            awaitingCapabilities = false
        )
    }
}
