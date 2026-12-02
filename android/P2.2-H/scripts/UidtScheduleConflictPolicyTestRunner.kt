package com.openlinkrf.mobile

private const val SERVICE = "com.openlinkrf.mobile.OpenLinkUidtDownloadJobService"
private const val URL = "https://downloads.example.org/package.bin"

private fun assertDecision(expected: UidtScheduleConflictKind, actual: UidtScheduleConflictDecision, label: String) {
    check(actual.kind == expected) { "$label: expected $expected, got ${actual.kind}" }
}

fun main() {
    val request = UidtScheduleRequest(URL, 8L * 1024 * 1024, false)
    val proposed = UidtScheduleConflictPolicy.stableJobId(URL)

    assertDecision(UidtScheduleConflictKind.SCHEDULE_NEW,
        UidtScheduleConflictPolicy.decide(request, proposed, emptyList(), SERVICE), "new URL")

    val same = UidtScheduledJobDescriptor(345_678, SERVICE, URL, request.maximumBytes, request.allowMetered)
    val sameDecision = UidtScheduleConflictPolicy.decide(request, proposed, listOf(same), SERVICE)
    assertDecision(UidtScheduleConflictKind.ALREADY_ACTIVE, sameDecision, "same request")
    check(sameDecision.jobId == same.jobId)

    val changed = request.copy(maximumBytes = 10L * 1024 * 1024, allowMetered = true)
    val changedDecision = UidtScheduleConflictPolicy.decide(changed, proposed, listOf(same), SERVICE)
    assertDecision(UidtScheduleConflictKind.ACTIVE_SETTINGS_DIFFER, changedDecision, "changed settings")
    check(changedDecision.jobId == same.jobId)

    val collision = UidtScheduledJobDescriptor(proposed, "com.example.OtherJobService",
        "https://other.example.org/file", 1024L, false)
    assertDecision(UidtScheduleConflictKind.JOB_ID_COLLISION,
        UidtScheduleConflictPolicy.decide(request, proposed, listOf(collision), SERVICE), "job id collision")

    val unrelated = UidtScheduledJobDescriptor(222_222, "com.example.OtherJobService",
        "https://other.example.org/file", 1024L, false)
    assertDecision(UidtScheduleConflictKind.SCHEDULE_NEW,
        UidtScheduleConflictPolicy.decide(request, proposed, listOf(unrelated), SERVICE), "unrelated job")

    val legacy = UidtScheduledJobDescriptor(456_789, SERVICE, URL, request.maximumBytes, request.allowMetered)
    val legacyDecision = UidtScheduleConflictPolicy.decide(request, proposed, listOf(legacy), SERVICE)
    assertDecision(UidtScheduleConflictKind.ALREADY_ACTIVE, legacyDecision, "legacy job id")
    check(legacyDecision.jobId == legacy.jobId)

    check(UidtScheduleConflictPolicy.stableJobId(URL) == proposed)
    check(proposed in UidtScheduleConflictPolicy.MIN_JOB_ID until
        (UidtScheduleConflictPolicy.MIN_JOB_ID + UidtScheduleConflictPolicy.JOB_ID_RANGE))
    println("UIDT duplicate-scheduling policy: 7/7 PASS")
}
