package com.openlinkrf.mobile

fun main() {
    var passed = 0
    fun expect(condition: Boolean, message: String) {
        check(condition) { message }
        passed++
    }

    val known = mapOf(
        0 to "Aucun motif JobScheduler défini",
        1 to "annulé directement",
        2 to "plus prioritaire",
        3 to "Durée maximale",
        4 to "État de l'appareil",
        5 to "batterie",
        6 to "recharge",
        7 to "connectivité",
        8 to "inactivité",
        9 to "stockage",
        10 to "Quota",
        11 to "arrière-plan",
        12 to "veille",
        13 to "ne prouve pas un arrêt Task Manager UIDT",
        14 to "traitement système",
        15 to "lancement de l'application"
    )
    known.forEach { (code, fragment) ->
        expect(JobSchedulerStopReasonFormatter.label(35, code).contains(fragment), "wrong JobScheduler label for code $code")
    }
    expect(JobSchedulerStopReasonFormatter.label(35, 16).contains("non reconnu"), "API 35 must not mislabel JobScheduler code 16 as a WorkManager timeout")
    expect(JobSchedulerStopReasonFormatter.label(36, 16).contains("Android 16+"), "API 36 code 16 must identify timeout-abandoned")
    expect(JobSchedulerStopReasonFormatter.label(30, 13).contains("indisponible"), "stop reasons are unavailable before API 31")
    expect(JobSchedulerStopReasonFormatter.label(36, 987654) == "Motif JobScheduler non reconnu (code 987654)", "unknown codes must remain visible")
    expect(JobSchedulerStopReasonFormatter.label(36, -1).contains("code -1"), "negative sentinel must remain explicit")
    expect(JobSchedulerStopReasonFormatter.label(36, -128).contains("non reconnu"), "WorkManager-only foreground timeout sentinel must not be accepted as JobScheduler reason")

    println("JobSchedulerStopReasonFormatterTestRunner: $passed/$passed PASS")
}
