package com.openlinkrf.mobile

/** Pure classification model for the opt-in HTTPS connectivity probe. */
object NetworkDiagnostic {
    enum class Status { INTERNET_OK, CAPTIVE_PORTAL_SUSPECTED, PARTIAL_OR_UNEXPECTED, NO_INTERNET, NETWORK_UNAVAILABLE }

    data class Result(
        val status: Status,
        val attempts: Int,
        val successful204: Int,
        val failures: Int,
        val medianLatencyMs: Long?,
        val httpCodes: List<Int>,
        val androidCaptivePortalFlag: Boolean,
        val summary: String
    ) {
        val probeFailurePercent: Int
            get() = if (attempts <= 0) 0 else ((failures * 100.0) / attempts).toInt()
    }

    /**
     * `successful204` means only that this HTTPS connectivity-check endpoint returned its expected
     * 204 response. Failed probes are application-level failures, not ICMP packet-loss measures.
     */
    fun classify(
        attempts: Int,
        successful204: Int,
        failures: Int,
        latenciesMs: List<Long>,
        httpCodes: List<Int>,
        androidCaptivePortalFlag: Boolean,
        networkAvailable: Boolean = true
    ): Result {
        val median = latenciesMs.filter { it >= 0 }.sorted().let { values ->
            when {
                values.isEmpty() -> null
                values.size % 2 == 1 -> values[values.size / 2]
                else -> (values[values.size / 2 - 1] + values[values.size / 2]) / 2
            }
        }
        val status = when {
            !networkAvailable -> Status.NETWORK_UNAVAILABLE
            androidCaptivePortalFlag -> Status.CAPTIVE_PORTAL_SUSPECTED
            successful204 == attempts && attempts > 0 -> Status.INTERNET_OK
            httpCodes.any { it in 200..399 && it != 204 } -> Status.CAPTIVE_PORTAL_SUSPECTED
            successful204 > 0 -> Status.PARTIAL_OR_UNEXPECTED
            else -> Status.NO_INTERNET
        }
        val summary = when (status) {
            Status.INTERNET_OK -> "Internet HTTPS confirmé par les réponses 204 du test."
            Status.CAPTIVE_PORTAL_SUSPECTED -> "Portail captif ou interception HTTP suspecté; vérifier la connexion via Android."
            Status.PARTIAL_OR_UNEXPECTED -> "Connectivité partielle ou réponse inattendue; résultat à confirmer."
            Status.NO_INTERNET -> "Le test HTTPS n'a pas confirmé l'accès Internet."
            Status.NETWORK_UNAVAILABLE -> "Aucun réseau actif à tester."
        }
        return Result(status, attempts.coerceAtLeast(0), successful204.coerceAtLeast(0), failures.coerceAtLeast(0), median, httpCodes, androidCaptivePortalFlag, summary)
    }
}
