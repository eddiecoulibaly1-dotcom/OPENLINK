package okhttp3

import java.io.InputStream
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import javax.net.SocketFactory
import java.util.concurrent.TimeUnit

interface Dns { fun lookup(hostname: String): List<InetAddress> }

enum class Protocol { HTTP_1_1 }

class CookieJar { companion object { val NO_COOKIES = CookieJar() } }
class ConnectionPool(val maxIdleConnections: Int, val keepAliveDuration: Long, val timeUnit: TimeUnit)

class OkHttpClient {
    fun newBuilder() = Builder()
    fun newCall(request: Request) = Call()
    class Builder {
        fun dns(dns: Dns) = this
        fun socketFactory(factory: SocketFactory) = this
        fun followRedirects(value: Boolean) = this
        fun proxy(proxy: Proxy) = this
        fun proxySelector(selector: ProxySelector) = this
        fun followSslRedirects(value: Boolean) = this
        fun cookieJar(cookieJar: CookieJar) = this
        fun protocols(protocols: List<Protocol>) = this
        fun retryOnConnectionFailure(value: Boolean) = this
        fun connectionPool(pool: ConnectionPool) = this
        fun connectTimeout(value: Long, unit: TimeUnit) = this
        fun readTimeout(value: Long, unit: TimeUnit) = this
        fun callTimeout(value: Long, unit: TimeUnit) = this
        fun build() = OkHttpClient()
    }
}
class Request {
    class Builder {
        fun url(url: String) = this
        fun get() = this
        fun header(name: String, value: String) = this
        fun build() = Request()
    }
}
class Call { fun execute() = Response() }
class Response : AutoCloseable {
    val code: Int = 200
    val body: ResponseBody? = ResponseBody()
    fun header(name: String): String? = null
    override fun close() {}
}
class ResponseBody { fun byteStream(): InputStream = InputStream.nullInputStream() }
