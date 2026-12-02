package okhttp3

import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import javax.net.SocketFactory
import java.net.URI
import java.util.concurrent.TimeUnit

interface Dns { fun lookup(hostname: String): List<InetAddress> }
enum class Protocol { HTTP_1_1 }
class CookieJar { companion object { val NO_COOKIES = CookieJar() } }
class ConnectionPool(val maxIdleConnections: Int, val keepAliveDuration: Long, val timeUnit: TimeUnit)

class Request(val url: String, val headers: Map<String, String>) {
    class Builder {
        private var url = ""
        private val headers = linkedMapOf<String, String>()
        fun url(value: String) = apply { url = value }
        fun get() = this
        fun header(name: String, value: String) = apply { headers[name] = value }
        fun build() = Request(url, headers.toMap())
    }
}

class Response(
    val code: Int,
    private val headers: Map<String, String>,
    val body: ResponseBody?
) : AutoCloseable {
    var closeCount = 0
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, true) }?.value
    override fun close() { closeCount++ }
}
class ResponseBody(private val bytes: ByteArray) {
    fun byteStream(): InputStream = ByteArrayInputStream(bytes)
}
object TestOkHttp {
    var responseFactory: (Request) -> Response =
        { Response(200, emptyMap(), ResponseBody(byteArrayOf())) }
    var lastRequest: Request? = null
    var lastDns: List<InetAddress>? = null
    var lastProxy: List<Proxy>? = null
}
class OkHttpClient(val dns: Dns?, val proxySelector: ProxySelector?) {
    fun newBuilder() = Builder(dns, proxySelector)
    fun newCall(request: Request) = Call(this, request)
    class Builder(private var dns: Dns? = null, private var selector: ProxySelector? = null) {
        fun dns(value: Dns) = apply { dns = value }
        fun socketFactory(factory: SocketFactory) = this
        fun followRedirects(value: Boolean) = this
        fun proxy(proxy: Proxy) = this
        fun proxySelector(value: ProxySelector) = apply { selector = value }
        fun followSslRedirects(value: Boolean) = this
        fun cookieJar(cookieJar: CookieJar) = this
        fun protocols(protocols: List<Protocol>) = this
        fun retryOnConnectionFailure(value: Boolean) = this
        fun connectionPool(pool: ConnectionPool) = this
        fun connectTimeout(value: Long, unit: TimeUnit) = this
        fun readTimeout(value: Long, unit: TimeUnit) = this
        fun callTimeout(value: Long, unit: TimeUnit) = this
        fun build() = OkHttpClient(dns, selector)
    }
}
class Call(private val client: OkHttpClient, private val request: Request) {
    fun execute(): Response {
        TestOkHttp.lastRequest = request
        TestOkHttp.lastProxy = client.proxySelector?.select(URI(request.url))
        TestOkHttp.lastDns = client.dns?.lookup(URI(request.url).host)
        return TestOkHttp.responseFactory(request)
    }
}
