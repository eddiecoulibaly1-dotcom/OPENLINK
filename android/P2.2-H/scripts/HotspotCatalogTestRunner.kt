package com.openlinkrf.mobile

fun main() {
    val catalog = HotspotCatalog.leads
    check(catalog.size == 9) { "Expected 9 leads after P1.8 additions" }
    check(catalog.map { it.id }.toSet().size == catalog.size) { "IDs must be unique" }
    check(catalog.all { it.sourceUrl.startsWith("https://") }) { "Source URLs must use HTTPS" }
    check(catalog.all { it.validationNeeded.isNotBlank() }) { "Each lead needs a validation checklist" }
    check(!HotspotCatalog.hasLiveConfirmedAccess()) { "Catalog must not falsely claim live confirmed access" }
    check(HotspotCatalog.byId("konnect-ci")?.costNote?.contains("revérifier") == true)
    check(HotspotCatalog.evidenceLabel(EvidenceLevel.HISTORICAL_LEAD).contains("historique"))
    check(HotspotCatalog.byId("konnect-ci")?.area?.contains("confirmer") == true)
    check(HotspotCatalog.byId("unknown") == null)
    check(HotspotCatalog.byId("maison-mak-bassam")?.accessType?.contains("Wi-Fi haut débit") == true)
    check(HotspotCatalog.byId("smart-hub-bassam")?.evidence == EvidenceLevel.LOCAL_VENUE_LEAD)
    check(HotspotCatalog.byId("assoyam-beach-bassam")?.costNote?.contains("gratuité") == true)
    check(HotspotCatalog.evidenceLabel(EvidenceLevel.COMMUNITY_LISTING).contains("communautaire"))
    check(HotspotCatalog.byId("jokkolabs-abidjan")?.area?.contains("Abidjan") == true)
    check(HotspotCatalog.byId("akwahub-abidjan")?.sourceUrl == "https://akwahub.ci/")

    val now = 1_800_000_000_000L
    val valid = HotspotUserCheck("konnect-ci", CheckOutcome.INTERNET_CONFIRMED, now - 1_000, "HTTPS test ok")
    check(HotspotValidationRules.isValid(valid, catalog.map { it.id }.toSet(), now))
    check(HotspotValidationRules.countsAsInternetObserved(valid))
    check(!HotspotValidationRules.countsAsInternetObserved(valid.copy(outcome = CheckOutcome.ACCESS_AUTHORIZED_CONFIRMED)))
    check(!HotspotValidationRules.isValid(valid.copy(leadId = "unknown"), catalog.map { it.id }.toSet(), now))
    check(!HotspotValidationRules.isValid(valid.copy(checkedAtEpochMs = now + 1), catalog.map { it.id }.toSet(), now))
    check(!HotspotValidationRules.isValid(valid.copy(userNote = "x".repeat(501)), catalog.map { it.id }.toSet(), now))

    println("PASS: 19 hotspot catalog checks")
}
