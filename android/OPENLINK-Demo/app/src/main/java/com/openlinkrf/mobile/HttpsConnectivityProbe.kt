package com.openlinkrf.mobile

import java.io.IOException
import java.net.URL
import java.net.SocketTimeoutException
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLException

enum class HttpsProbeStatus {
    REACHABLE, REDIRECT_OR_CAPTIVE_PORTAL, UNEXPECTED_HTTP, TIMEOUT, TLS_FAILURE, NETWORK_FAILURE
}

data class HttpsProbeResult(
    val status: HttpsProbeStatus,
    val httpCode: Int?,
    val message: String
)

object HttpsConnectivityProbe {
    const val ENDPOINT = "https://connectivitycheck.gstatic.com/generate_204"
    private const val TIMEOUT_MS = 8_000

    fun classify(httpCode: Int): HttpsProbeResult = when {
        httpCode == 204 -> HttpsProbeResult(
            HttpsProbeStatus.REACHABLE,
            httpCode,
            "Réponse HTTPS 204 reçue : ce point de test est joignable."
        )
        httpCode in 300..399 -> HttpsProbeResult(
            HttpsProbeStatus.REDIRECT_OR_CAPTIVE_PORTAL,
            httpCode,
            "Redirection détectée : un portail captif ou un filtre réseau peut être présent."
        )
        else -> HttpsProbeResult(
            HttpsProbeStatus.UNEXPECTED_HTTP,
            httpCode,
            "Réponse HTTP inattendue ($httpCode) depuis le point de test."
        )
    }

    fun runProbe(): HttpsProbeResult {
        var connection: HttpsURLConnection? = null
        return try {
            connection = (URL(ENDPOINT).openConnection() as HttpsURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "OPENLINK-RF-Mobile/0.3")
            }
            classify(connection.responseCode)
        } catch (_: SocketTimeoutException) {
            HttpsProbeResult(
                HttpsProbeStatus.TIMEOUT,
                null,
                "Le test HTTPS a expiré après 8 secondes."
            )
        } catch (_: SSLException) {
            HttpsProbeResult(
                HttpsProbeStatus.TLS_FAILURE,
                null,
                "La négociation TLS a échoué. OPENLINK ne désactive ni ne contourne la validation des certificats."
            )
        } catch (_: IOException) {
            HttpsProbeResult(
                HttpsProbeStatus.NETWORK_FAILURE,
                null,
                "Le point de test HTTPS n'est pas joignable depuis le réseau actif."
            )
        } finally {
            connection?.disconnect()
        }
    }
}
