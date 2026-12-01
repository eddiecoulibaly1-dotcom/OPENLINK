package com.openlinkrf.mobile

data class NetworkAdvice(
    val title: String,
    val explanation: String
)

object NetworkAdvisor {
    fun evaluate(snapshot: NetworkSnapshot): NetworkAdvice {
        val base = when {
            snapshot.transport == NetworkTransport.NONE ->
                NetworkAdvice(
                    title = "Aucune connexion active",
                    explanation = "Active un réseau auquel tu es autorisé à accéder dans Android, puis actualise."
                )
            !snapshot.hasInternetCapability ->
                NetworkAdvice(
                    title = "Ce réseau n'annonce pas Internet",
                    explanation = "Vérifie le portail captif ou les paramètres du réseau dans Android. Connecte-toi uniquement si tu y es autorisé."
                )
            !snapshot.validated ->
                NetworkAdvice(
                    title = "Internet n'est pas encore validé",
                    explanation = "Android n'a pas confirmé l'accès Internet. Vérifie le portail captif, la qualité de connexion ou les paramètres du réseau."
                )
            snapshot.transport == NetworkTransport.CELLULAR &&
                snapshot.roaming == RoamingState.ROAMING_OR_UNKNOWN ->
                NetworkAdvice(
                    title = "Itinérance mobile à confirmer",
                    explanation = "Avant les transferts volumineux, vérifie les conditions et les frais d'itinérance auprès de ton opérateur."
                )
            snapshot.meteredOrUnknown ->
                NetworkAdvice(
                    title = "Connexion mesurée ou statut inconnu",
                    explanation = "Pour économiser tes données, privilégie les petits transferts et reporte les téléchargements volumineux vers un réseau confirmé non mesuré."
                )
            else ->
                NetworkAdvice(
                    title = "Connexion favorable aux usages économes",
                    explanation = "Android valide Internet et indique un réseau non mesuré. OPENLINK ne change pas automatiquement de réseau."
                )
        }
        return if (snapshot.vpnActive) {
            base.copy(
                explanation = base.explanation +
                    " Un VPN est détecté; il peut influencer la route ou les performances. Ne le désactive que si tu le souhaites et comprends les conséquences."
            )
        } else base
    }
}
