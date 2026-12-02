package android.net

import java.net.InetAddress
import javax.net.SocketFactory

class Network {
    fun getAllByName(host: String): Array<InetAddress> = emptyArray()
    val socketFactory: SocketFactory get() = SocketFactory.getDefault()
}
class NetworkCapabilities {
    fun hasCapability(capability: Int): Boolean = false
    fun hasTransport(transport: Int): Boolean = false
    companion object {
        const val NET_CAPABILITY_VALIDATED = 16
        const val NET_CAPABILITY_NOT_METERED = 11
        const val NET_CAPABILITY_NOT_ROAMING = 18
        const val TRANSPORT_CELLULAR = 0
    }
}
class LinkProperties { val httpProxy: Any? = null }

class ConnectivityManager {
    val activeNetwork: Network? = null
    val restrictBackgroundStatus: Int = RESTRICT_BACKGROUND_STATUS_DISABLED
    fun getNetworkCapabilities(network: Network): NetworkCapabilities? = null
    fun getLinkProperties(network: Network): LinkProperties? = null
    companion object {
        const val RESTRICT_BACKGROUND_STATUS_DISABLED = 1
        const val RESTRICT_BACKGROUND_STATUS_ENABLED = 3
    }
}
