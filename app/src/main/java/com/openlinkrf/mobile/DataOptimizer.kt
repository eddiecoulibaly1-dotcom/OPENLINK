package com.openlinkrf.mobile

/** Conservative, user-facing data-saving recommendations. This model does not change system settings. */
object DataOptimizer {
    enum class SaverMode { ENABLED, WHITELISTED, DISABLED, UNKNOWN }
    enum class Profile { NO_INTERNET, DATA_SAVER, METERED, LOW_BANDWIDTH, UNMETERED }

    data class Input(
        val internetValidated: Boolean,
        val metered: Boolean,
        val saverMode: SaverMode,
        val downstreamKbps: Int = 0
    )

    data class Advice(val profile: Profile, val title: String, val recommendations: List<String>)

    fun advise(input: Input): Advice {
        if (!input.internetValidated) return Advice(
            Profile.NO_INTERNET,
            "Internet non confirmé",
            listOf("Évite les téléchargements volumineux jusqu'à ce qu'Internet soit confirmé.", "Vérifie le portail captif ou les paramètres réseau.")
        )
        if (input.metered && input.saverMode == SaverMode.ENABLED) return Advice(
            Profile.DATA_SAVER,
            "Économie renforcée",
            listOf("Désactive la lecture automatique des vidéos.", "Reporte les mises à jour et sauvegardes volumineuses.", "Privilégie le texte, l'audio basse qualité et le cache hors ligne.", "Garde les synchronisations en arrière-plan au minimum.")
        )
        if (input.metered) {
            val recommendations = mutableListOf(
                "Réduis la qualité vidéo et évite l'autoplay.",
                "Télécharge les fichiers lourds sur Wi-Fi non mesuré, si disponible.",
                "Utilise le cache local et déclenche les synchronisations manuellement."
            )
            if (input.downstreamKbps in 1..700) recommendations.add("Débit descendant faible selon Android : privilégie le texte et reporte les transferts lourds.")
            return Advice(Profile.METERED, "Connexion potentiellement facturée", recommendations)
        }
        if (input.downstreamKbps in 1..700) return Advice(
            Profile.LOW_BANDWIDTH,
            "Débit faible (estimation système)",
            listOf("Privilégie les pages légères et la messagerie texte.", "Évite les appels vidéo et téléchargements simultanés.", "Attends une connexion plus rapide pour les gros fichiers.")
        )
        return Advice(
            Profile.UNMETERED,
            "Réseau non mesuré selon Android",
            listOf("Tu peux planifier les téléchargements plus volumineux, selon tes préférences.", "Vérifie tout de même la politique du réseau et garde les sauvegardes sous contrôle.")
        )
    }
}
