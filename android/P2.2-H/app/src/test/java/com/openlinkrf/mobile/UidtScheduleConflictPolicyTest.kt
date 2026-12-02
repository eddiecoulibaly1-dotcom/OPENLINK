package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UidtScheduleConflictPolicyTest {
    private val service = "com.openlinkrf.mobile.OpenLinkUidtDownloadJobService"
    private val url = "https://downloads.example.org/package.bin"
    private val request = UidtScheduleRequest(url, 8L * 1024 * 1024, false)
    private val proposedId = UidtScheduleConflictPolicy.stableJobId(url)

    @Test fun newUrlCanBeScheduled() {
        val decision = UidtScheduleConflictPolicy.decide(request, proposedId, emptyList(), service)
        assertEquals(UidtScheduleConflictKind.SCHEDULE_NEW, decision.kind)
        assertEquals(proposedId, decision.jobId)
    }

    @Test fun identicalActiveRequestIsReusedWithoutReplacement() {
        val existing = UidtScheduledJobDescriptor(345_678, service, url, request.maximumBytes, request.allowMetered)
        val decision = UidtScheduleConflictPolicy.decide(request, proposedId, listOf(existing), service)
        assertEquals(UidtScheduleConflictKind.ALREADY_ACTIVE, decision.kind)
        assertEquals(existing.jobId, decision.jobId)
    }

    @Test fun changedCapOrMeteredConsentDoesNotReplaceActiveJob() {
        val existing = UidtScheduledJobDescriptor(345_678, service, url, request.maximumBytes, request.allowMetered)
        val changed = request.copy(maximumBytes = 10L * 1024 * 1024, allowMetered = true)
        val decision = UidtScheduleConflictPolicy.decide(changed, proposedId, listOf(existing), service)
        assertEquals(UidtScheduleConflictKind.ACTIVE_SETTINGS_DIFFER, decision.kind)
        assertEquals(existing.jobId, decision.jobId)
    }

    @Test fun unrelatedJobIdCollisionFailsClosed() {
        val existing = UidtScheduledJobDescriptor(
            proposedId, "com.example.OtherJobService", "https://other.example.org/file", 1024L, false
        )
        val decision = UidtScheduleConflictPolicy.decide(request, proposedId, listOf(existing), service)
        assertEquals(UidtScheduleConflictKind.JOB_ID_COLLISION, decision.kind)
    }

    @Test fun unrelatedJobDoesNotBlockFreeId() {
        val existing = UidtScheduledJobDescriptor(
            222_222, "com.example.OtherJobService", "https://other.example.org/file", 1024L, false
        )
        val decision = UidtScheduleConflictPolicy.decide(request, proposedId, listOf(existing), service)
        assertEquals(UidtScheduleConflictKind.SCHEDULE_NEW, decision.kind)
    }

    @Test fun legacyJobIdForSameUrlIsReused() {
        val existing = UidtScheduledJobDescriptor(456_789, service, url, request.maximumBytes, request.allowMetered)
        val decision = UidtScheduleConflictPolicy.decide(request, proposedId, listOf(existing), service)
        assertEquals(UidtScheduleConflictKind.ALREADY_ACTIVE, decision.kind)
        assertEquals(existing.jobId, decision.jobId)
    }

    @Test fun stableIdIsDeterministicAndInsideReservedRange() {
        assertEquals(proposedId, UidtScheduleConflictPolicy.stableJobId(url))
        assertTrue(proposedId in UidtScheduleConflictPolicy.MIN_JOB_ID until
            (UidtScheduleConflictPolicy.MIN_JOB_ID + UidtScheduleConflictPolicy.JOB_ID_RANGE))
    }
}
