package com.openlinkrf.mobile

/** Local catalog of leads only; none of these records asserts a live connection or permission. */
data class HotspotLead(
    val id: String,
    val name: String,
    val area: String,
    val accessType: String,
    val costNote: String,
    val evidence: EvidenceLevel,
    val evidenceNote: String,
    val sourceUrl: String,
    val validationNeeded: String
)

enum class EvidenceLevel {
    OFFICIAL_OFFER, REPORTED_NETWORK, HISTORICAL_LEAD, FEDERATION_CANDIDATE, COMMUNITY_LISTING, LOCAL_VENUE_LEAD
}


data class HotspotUserCheck(
    val leadId: String,
    val outcome: CheckOutcome,
    val checkedAtEpochMs: Long,
    val userNote: String = ""
)

enum class CheckOutcome {
    NOT_CHECKED, ACCESS_AUTHORIZED_CONFIRMED, INTERNET_CONFIRMED, COST_CONFIRMED, NOT_WORKING
}

object HotspotCatalog {
    val leads: List<HotspotLead> = listOf(
        HotspotLead(
            id = "konnect-ci",
            name = "Konnect Wi-Fi communautaire",
            area = "Côte d'Ivoire — emplacement à confirmer",
            accessType = "Hotspot partenaire; coupon selon site",
            costNote = "Tarifs de coupons affichés par la page CI : à revérifier au point de vente avant achat.",
            evidence = EvidenceLevel.OFFICIAL_OFFER,
            evidenceNote = "Page officielle et offres consultables; carte renvoyée sans distributeur disponible pour l'emplacement fourni.",
            sourceUrl = "https://africa.konnect.com/fr-CI/hotspot-wifi",
            validationNeeded = "Confirmer la présence du hotspot, la permission d'accès, le prix et un test HTTPS."
        ),
        HotspotLead(
            id = "akwaba-ciphermatch",
            name = "AKWABA / CipherMatch Wi-Fi Social",
            area = "Côte d'Ivoire — sites annoncés, localisation non confirmée",
            accessType = "Wi-Fi social; conditions à vérifier sur place",
            costNote = "Gratuité, éventuelle publicité et conditions d'accès non confirmées pour un site précis.",
            evidence = EvidenceLevel.REPORTED_NETWORK,
            evidenceNote = "Annonce de déploiement rapportée antérieurement; liste de lieux et service actif non vérifiés indépendamment ce cycle.",
            sourceUrl = "https://ciphermatch.app/places",
            validationNeeded = "Obtenir une liste actuelle de lieux, vérifier l'autorisation et confirmer l'accès Internet."
        ),
        HotspotLead(
            id = "nexoo-abidjan",
            name = "Nexoo Wi-Fi (Abidjan)",
            area = "Abidjan — couverture actuelle inconnue",
            accessType = "Hotspots publicitaires annoncés historiquement",
            costNote = "Gratuité annoncée dans une source d'entreprise ancienne; conditions actuelles inconnues.",
            evidence = EvidenceLevel.HISTORICAL_LEAD,
            evidenceNote = "La source consultée décrit plus de 200 sites; elle ne confirme pas l'activité ni les emplacements actuels.",
            sourceUrl = "https://www.emploi.ci/recruteur/181632",
            validationNeeded = "Vérifier auprès de Nexoo ou du commerce que le réseau est encore actif et accessible au public."
        ),
        HotspotLead(
            id = "openroaming",
            name = "OpenRoaming / Passpoint",
            area = "Fédération internationale — couverture CI non confirmée",
            accessType = "Roaming Wi-Fi via profil d'identité valide",
            costNote = "Peut être gratuit, inclus ou payant selon fournisseur et réseau partenaire.",
            evidence = EvidenceLevel.FEDERATION_CANDIDATE,
            evidenceNote = "Technologie de roaming documentée; aucun partenaire local utilisable n'a été confirmé.",
            sourceUrl = "https://openroamingconnect.org/",
            validationNeeded = "Vérifier le fournisseur d'identité, le profil, les conditions et la couverture locale."
        ),
        HotspotLead(
            id = "maison-mak-bassam",
            name = "Maison MAK — coworking",
            area = "Mockeyville, Grand-Bassam",
            accessType = "Espace coworking; Wi-Fi haut débit annoncé; accès selon réservation/conditions",
            costNote = "Accès coworking payant selon durée et espace; aucune gratuité Wi-Fi autonome confirmée.",
            evidence = EvidenceLevel.OFFICIAL_OFFER,
            evidenceNote = "Site officiel décrit le Wi-Fi haut débit dans les espaces; les tarifs des espaces sont publiés.",
            sourceUrl = "https://coworking.lamaisonmak.net/accueil",
            validationNeeded = "Demander si un accès Wi-Fi ponctuel est proposé, le tarif, les horaires et la permission d'accès."
        ),
        HotspotLead(
            id = "smart-hub-bassam",
            name = "Smart HUB — coworking récent",
            area = "Immeuble Bon Berger, Grand-Bassam (au-dessus de la pharmacie de la Cathédrale, selon annonce)",
            accessType = "Espace coworking et location de bureaux; Wi-Fi non explicitement confirmé dans l'annonce",
            costNote = "Tarifs et Wi-Fi à demander; pas d'accès public/gratuit présumé.",
            evidence = EvidenceLevel.LOCAL_VENUE_LEAD,
            evidenceNote = "Annonce locale du 16 novembre 2026 pour l'ouverture d'un espace coworking; connectivité non détaillée.",
            sourceUrl = "https://grandbassam.net/article/du-nouveau-a-grand-bassam-un-espace-de-coworking-et-de-location-de-bureaux",
            validationNeeded = "Confirmer l'ouverture, la connexion, le tarif d'accès et l'autorisation d'utiliser le Wi-Fi."
        ),
        HotspotLead(
            id = "assoyam-beach-bassam",
            name = "Assoyam Beach — Wi-Fi établissement",
            area = "Grand-Bassam, Quartier France / plage",
            accessType = "Wi-Fi mentionné parmi les équipements; accès probablement lié aux clients",
            costNote = "Aucune gratuité pour non-clients confirmée; demander au restaurant/hôtel.",
            evidence = EvidenceLevel.LOCAL_VENUE_LEAD,
            evidenceNote = "Site officiel mentionne le Wi-Fi et l'hôtel-restaurant; ne garantit pas l'accès gratuit au public.",
            sourceUrl = "https://assoyam.com/hotel",
            validationNeeded = "Demander aux responsables si les clients du restaurant peuvent utiliser le Wi-Fi et quelles conditions s'appliquent."
        ),
        HotspotLead(
            id = "jokkolabs-abidjan",
            name = "Jokkolabs Abidjan — Wi-Fi listé",
            area = "Cocody Angré, Abidjan (loin de Grand-Bassam)",
            accessType = "Réseau listé comme accessible au public avec page de connexion",
            costNote = "Gratuité rapportée dans une liste communautaire; vérifier sur place, ne pas présumer.",
            evidence = EvidenceLevel.COMMUNITY_LISTING,
            evidenceNote = "Liste communautaire consultée et indiquée comme vérifiée le 7 novembre 2026; pas de test OPENLINK.",
            sourceUrl = "https://wanoshi.com/wifi/ci/abidjan",
            validationNeeded = "Vérifier les horaires, conditions d'accès, coût réel et test HTTPS autorisé."
        ),
        HotspotLead(
            id = "akwahub-abidjan",
            name = "AkwaHub — coworking Wi-Fi",
            area = "M'Pouto, Cocody, Abidjan",
            accessType = "Coworking; avis récents rapportent Wi-Fi rapide; accès visiteur à confirmer",
            costNote = "Accès espace probablement payant; aucun Wi-Fi gratuit autonome confirmé.",
            evidence = EvidenceLevel.LOCAL_VENUE_LEAD,
            evidenceNote = "Site officiel présente le coworking; avis cités mentionnent une connexion rapide, sans preuve d'accès gratuit.",
            sourceUrl = "https://akwahub.ci/",
            validationNeeded = "Demander tarif de coworking/visiteur, Wi-Fi et conditions d'accès."
        )
    )

    fun byId(id: String): HotspotLead? = leads.firstOrNull { it.id == id }

    fun hasLiveConfirmedAccess(): Boolean = false // no field result is available from this catalog

    fun evidenceLabel(level: EvidenceLevel): String = when (level) {
        EvidenceLevel.OFFICIAL_OFFER -> "Offre officielle — couverture locale non confirmée"
        EvidenceLevel.REPORTED_NETWORK -> "Déploiement rapporté — non vérifié"
        EvidenceLevel.HISTORICAL_LEAD -> "Piste historique — état actuel inconnu"
        EvidenceLevel.FEDERATION_CANDIDATE -> "Technologie candidate — partenaire local inconnu"
        EvidenceLevel.COMMUNITY_LISTING -> "Liste communautaire — accès non vérifié par OPENLINK"
        EvidenceLevel.LOCAL_VENUE_LEAD -> "Lieu candidat — Wi-Fi/conditions à confirmer"
    }
}

object HotspotValidationRules {
    fun isValid(check: HotspotUserCheck, knownLeadIds: Set<String>, nowEpochMs: Long): Boolean {
        if (check.leadId !in knownLeadIds) return false
        if (check.checkedAtEpochMs <= 0 || check.checkedAtEpochMs > nowEpochMs) return false
        if (check.userNote.length > 500) return false
        return true
    }

    /** Only an explicit, user-recorded Internet test can count as a verified access observation. */
    fun countsAsInternetObserved(check: HotspotUserCheck): Boolean =
        check.outcome == CheckOutcome.INTERNET_CONFIRMED
}
