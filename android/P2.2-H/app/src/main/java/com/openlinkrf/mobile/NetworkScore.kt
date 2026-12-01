package com.openlinkrf.mobile

/** Transparent heuristic only; it is not a measured speed test or a guarantee. */
object NetworkScore {
    data class Result(val score: Int, val label: String, val advice: String)

    fun evaluate(validatedInternet: Boolean, unmetered: Boolean, wifi: Boolean,
                downstreamKbps: Int, upstreamKbps: Int): Result {
        var score = 0
        if (validatedInternet) score += 50
        if (unmetered) score += 20
        if (wifi) score += 15
        score += when {
            downstreamKbps >= 25_000 -> 10
            downstreamKbps >= 5_000 -> 7
            downstreamKbps >= 1_000 -> 4
            downstreamKbps > 0 -> 1
            else -> 0
        }
        score += when {
            upstreamKbps >= 5_000 -> 5
            upstreamKbps >= 1_000 -> 3
            upstreamKbps > 0 -> 1
            else -> 0
        }
        score = score.coerceIn(0, 100)
        val label = when {
            !validatedInternet -> "Internet non validé"
            score >= 80 -> "Très favorable"
            score >= 60 -> "Favorable"
            score >= 40 -> "Acceptable"
            else -> "Faible / coûteux"
        }
        val advice = when {
            !validatedInternet -> "Connexion non validée : portail captif, panne ou accès local possible."
            !unmetered -> "Réseau mesuré : limite les téléchargements et synchronisations lourdes."
            score < 60 -> "Connexion utilisable mais prudence : privilégie les tâches légères."
            else -> "Connexion favorable selon les indicateurs Android; confirme avec un test de latence/débit."
        }
        return Result(score, label, advice)
    }
}
