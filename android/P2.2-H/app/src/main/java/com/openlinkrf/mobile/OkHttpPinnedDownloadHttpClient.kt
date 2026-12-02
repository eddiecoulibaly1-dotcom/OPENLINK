package com.openlinkrf.mobile

import okhttp3.ConnectionPool
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import android.net.Network
import java.net.InetAddress
import javax.net.SocketFactory
import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Production transport for arbitrary user-entered download URLs.
 * DNS results are validated by StrictPublicHostResolver and the validated list is handed
 * directly to OkHttp for this connection. URL hostname remains unchanged for SNI/TLS checks.
 * Redirects, cookies, HTTP/2 coalescing and retries are disabled; redirect handling lives
 * in DownloadEngine, where every new host is checked before the next request.
 */
class OkHttpPinnedDownloadHttpClient(
    private val boundNetwork: Network? = null,
    strictResolver: StrictPublicHostResolver? = null
) : DownloadHttpClient {
    private val effectiveResolver = strictResolver ?: StrictPublicHostResolver(
        RawHostResolver { host ->
            boundNetwork?.getAllByName(host)?.toList() ?: InetAddress.getAllByName(host).toList()
        }
    )
    private val pinnedDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> = effectiveResolver.resolve(hostname)
    }

    private val platformProxySelector = ProxySelector.getDefault()
    private val guardedProxySelector = object : ProxySelector() {
        override fun select(uri: URI): List<Proxy> {
            val decision = SystemProxyPolicy.evaluate(uri, platformProxySelector)
            if (!decision.allowDirectTransport) throw IOException(decision.reason)
            return listOf(Proxy.NO_PROXY)
        }

        override fun connectFailed(uri: URI, sa: SocketAddress, ioe: IOException) {
            platformProxySelector?.connectFailed(uri, sa, ioe)
        }
    }

    private val sharedClient = OkHttpClient.Builder()
        .dns(pinnedDns)
        .socketFactory(boundNetwork?.socketFactory ?: SocketFactory.getDefault())
        .followRedirects(false)
        .proxySelector(guardedProxySelector)
        .followSslRedirects(false)
        .cookieJar(CookieJar.NO_COOKIES)
        .protocols(listOf(Protocol.HTTP_1_1))
        .retryOnConnectionFailure(false)
        .connectionPool(ConnectionPool(0, 1, TimeUnit.MILLISECONDS))
        .build()

    override fun open(
        url: String,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): DownloadHttpResponse {
        val client = sharedClient.newBuilder()
            .connectTimeout(connectTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()
        val requestBuilder = Request.Builder()
            .url(url)
            .get()
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "OPENLINK-RF-Mobile/0.2.5-p2.2-g")
        headers.forEach { (name, value) ->
            if (name.equals("If-None-Match", true) || name.equals("If-Modified-Since", true) ||
                name.equals("Range", true) || name.equals("If-Range", true)) {
                requestBuilder.header(name, value)
            }
        }
        val response = client.newCall(requestBuilder.build()).execute()
        return object : DownloadHttpResponse {
            override val status: Int = response.code
            override val contentLength: Long? =
                response.header("Content-Length")?.toLongOrNull()?.takeIf { it >= 0 }
            override val contentRange: String? = response.header("Content-Range")
            override val etag: String? = response.header("ETag")
            override val lastModified: String? = response.header("Last-Modified")
            override val location: String? = response.header("Location")
            // OkHttp's Response.body is nullable; a missing body is handled by DownloadEngine.
            override val body = if (status == 200 || status == 206) {
                response.body?.byteStream()
            } else {
                null
            }
            override fun close() = response.close()
        }
    }
}
