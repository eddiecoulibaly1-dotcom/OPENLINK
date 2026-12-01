package com.openlinkrf.mobile

/** Advisory-only policy. It never requests, switches, joins, or bypasses networks. */
enum class NetworkTransport { WIFI, MOBILE, OTHER }

enum class NetworkAccessAction {
    OPEN_NETWORK_SETTINGS,
    SIGN_IN_TO_CAPTIVE_PORTAL,
    WAIT_OR_RETRY,
    RUN_SMALL_DIAGNOSTIC_WITH_CONSENT,
    FIND_AUTHORIZED_UNMETERED_WIFI,
    REVIEW_DATA_SAVER_SETTINGS,
    DOWNLOAD_ALLOWED,
    DOWNLOAD_DEFERRED
}

data class NetworkAccessInput(
    val networkAvailable: Boolean,
    val hasInternetCapability: Boolean,
    val internetValidated: Boolean,
    val captivePortal: Boolean,
    val restricted: Boolean,
    val transport: NetworkTransport,
    val metered: Boolean,
    val roaming: Boolean,
    val dataSaverEnabled: Boolean,
    val wifiOnlyMode: Boolean,
    val allowMeteredDownloads: Boolean
)

data class NetworkAccessAdvice(
    val action: NetworkAccessAction,
    val downloadAllowed: Boolean,
    val reason: String
)

object NetworkAccessAdvisor {
    fun advise(input: NetworkAccessInput): NetworkAccessAdvice {
        fun defer(action: NetworkAccessAction, reason: String) =
            NetworkAccessAdvice(action, downloadAllowed = false, reason = reason)

        if (!input.networkAvailable) {
            return defer(NetworkAccessAction.OPEN_NETWORK_SETTINGS, "Aucun réseau actif détecté. Ouvrir les paramètres réseau et choisir un accès autorisé.")
        }
        if (input.restricted) {
            return defer(NetworkAccessAction.DOWNLOAD_DEFERRED, "Le réseau est restreint par Android ou sa configuration.")
        }
        if (input.captivePortal) {
            return defer(NetworkAccessAction.SIGN_IN_TO_CAPTIVE_PORTAL, "Portail captif détecté. L'utilisateur doit s'authentifier ou accepter les conditions; aucune action automatique.")
        }
        if (!input.hasInternetCapability) {
            return defer(NetworkAccessAction.DOWNLOAD_DEFERRED, "Réseau local disponible, mais la capacité Internet n'est pas annoncée.")
        }
        if (!input.internetValidated) {
            return defer(NetworkAccessAction.RUN_SMALL_DIAGNOSTIC_WITH_CONSENT, "Internet n'est pas validé par Android. Autoriser uniquement un diagnostic léger, pas de téléchargement.")
        }
        if (input.wifiOnlyMode && input.transport != NetworkTransport.WIFI) {
            return defer(NetworkAccessAction.FIND_AUTHORIZED_UNMETERED_WIFI, "Mode Wi-Fi uniquement : ce réseau n'est pas Wi-Fi. OPENLINK ne bascule pas automatiquement.")
        }
        if (input.roaming) {
            return defer(NetworkAccessAction.DOWNLOAD_DEFERRED, "Itinérance : téléchargements bloqués par défaut pour éviter des frais inattendus.")
        }
        if (input.metered && !input.allowMeteredDownloads) {
            return defer(NetworkAccessAction.FIND_AUTHORIZED_UNMETERED_WIFI, "Téléchargements sur réseau mesuré non autorisés par l'utilisateur.")
        }
        if (input.metered && input.dataSaverEnabled) {
            return defer(NetworkAccessAction.REVIEW_DATA_SAVER_SETTINGS, "Économiseur de données actif sur réseau mesuré; téléchargement reporté.")
        }
        return NetworkAccessAdvice(
            NetworkAccessAction.DOWNLOAD_ALLOWED,
            downloadAllowed = true,
            reason = "Internet validé et règles de consommation satisfaites. L'accès reste soumis aux droits et conditions du réseau."
        )
    }
}
