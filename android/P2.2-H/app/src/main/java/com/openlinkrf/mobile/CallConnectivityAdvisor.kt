package com.openlinkrf.mobile

/**
 * OPENLINK communication advisor. This module does not place calls or bypass carrier billing.
 * It classifies legitimate paths based on the user's connectivity and the type of destination.
 */
object CallConnectivityAdvisor {
    enum class InternetState { VALIDATED, NOT_VALIDATED, NONE }
    enum class Destination { SAME_APP_USER, ORDINARY_PHONE_NUMBER }
    enum class Path { APP_TO_APP_VOIP, CARRIER_VOICE, INTERNET_REQUIRED, NO_PATH, OPERATOR_PROMOTION_REQUIRED }

    data class Advice(val path: Path, val headline: String, val detail: String, val costNote: String)

    fun advise(internet: InternetState, destination: Destination, carrierVoiceAvailable: Boolean = false): Advice {
        return when {
            destination == Destination.SAME_APP_USER && internet == InternetState.VALIDATED -> Advice(
                Path.APP_TO_APP_VOIP,
                "Appel Internet possible",
                "Un appel audio entre utilisateurs de la même application peut passer par Internet.",
                "L'appel applicatif peut être gratuit, mais la connexion Wi-Fi ou les données peuvent coûter."
            )
            destination == Destination.SAME_APP_USER && internet == InternetState.NOT_VALIDATED -> Advice(
                Path.INTERNET_REQUIRED,
                "Internet à vérifier",
                "Une connexion est détectée, mais Internet n'est pas confirmé. L'appel VoIP peut échouer.",
                "Aucun coût d'appel n'est annoncé; la data peut être facturée."
            )
            destination == Destination.SAME_APP_USER && internet == InternetState.NONE -> Advice(
                Path.NO_PATH,
                "Pas de connexion Internet",
                "Un appel app-à-app nécessite une connexion Internet fonctionnelle.",
                "OPENLINK ne peut pas créer Internet à partir d'ondes ambiantes."
            )
            destination == Destination.ORDINARY_PHONE_NUMBER && carrierVoiceAvailable -> Advice(
                Path.CARRIER_VOICE,
                "Appel téléphonique classique disponible",
                "Le réseau de l'opérateur peut acheminer l'appel vers un numéro classique.",
                "La gratuité dépend d'un forfait, d'un crédit, d'une offre promotionnelle ou d'une autorisation opérateur."
            )
            destination == Destination.ORDINARY_PHONE_NUMBER -> Advice(
                Path.OPERATOR_PROMOTION_REQUIRED,
                "Appel vers numéro classique : service opérateur requis",
                "OPENLINK ne peut pas générer gratuitement un appel GSM/VoLTE classique sans service d'opérateur autorisé.",
                "Rechercher une offre gratuite, minutes incluses, rappel collect-call officiel ou service VoIP avec terminaison payante/prise en charge."
            )
            else -> Advice(Path.NO_PATH, "Aucun chemin identifié", "Vérifiez les options de connectivité.", "")
        }
    }
}
