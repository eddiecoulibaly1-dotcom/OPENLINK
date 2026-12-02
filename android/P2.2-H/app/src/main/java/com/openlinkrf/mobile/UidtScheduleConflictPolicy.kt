package com.openlinkrf.mobile

import java.security.MessageDigest

data class UidtScheduleRequest(
    val url: String,
    val maximumBytes: Long,
    val allowMetered: Boolean
)

data class UidtScheduledJobDescriptor(
    val jobId: Int,
    val serviceClassName: String?,
    val url: String?,
    val maximumBytes: Long?,
    val allowMetered: Boolean?
)

enum class UidtScheduleConflictKind {
    SCHEDULE_NEW,
    ALREADY_ACTIVE,
    ACTIVE_SETTINGS_DIFFER,
    JOB_ID_COLLISION
}

data class UidtScheduleConflictDecision(
    val kind: UidtScheduleConflictKind,
    val jobId: Int? = null
)

/**
 * Prevents JobScheduler.schedule() from replacing an already pending or running
 * OPENLINK UIDT job for the same URL. JobScheduler job IDs are app-wide within
 * a namespace, so unrelated IDs are treated as collisions rather than replaced.
 */
object UidtScheduleConflictPolicy {
    const val MIN_JOB_ID = 100_000
    const val JOB_ID_RANGE = 800_000

    /** Stable per URL, not per size/consent, so changed settings cannot replace a live transfer. */
    fun stableJobId(url: String): Int {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        val raw = ((digest[0].toInt() and 0xff) shl 24) or
            ((digest[1].toInt() and 0xff) shl 16) or
            ((digest[2].toInt() and 0xff) shl 8) or
            (digest[3].toInt() and 0xff)
        return MIN_JOB_ID + ((raw and Int.MAX_VALUE) % JOB_ID_RANGE)
    }

    fun decide(
        request: UidtScheduleRequest,
        proposedJobId: Int,
        existingJobs: List<UidtScheduledJobDescriptor>,
        serviceClassName: String
    ): UidtScheduleConflictDecision {
        val activeForUrl = existingJobs.firstOrNull {
            it.serviceClassName == serviceClassName && it.url == request.url
        }
        if (activeForUrl != null) {
            val sameSettings = activeForUrl.maximumBytes == request.maximumBytes &&
                activeForUrl.allowMetered == request.allowMetered
            return UidtScheduleConflictDecision(
                if (sameSettings) UidtScheduleConflictKind.ALREADY_ACTIVE
                else UidtScheduleConflictKind.ACTIVE_SETTINGS_DIFFER,
                activeForUrl.jobId
            )
        }

        if (existingJobs.any { it.jobId == proposedJobId }) {
            return UidtScheduleConflictDecision(UidtScheduleConflictKind.JOB_ID_COLLISION, proposedJobId)
        }

        return UidtScheduleConflictDecision(UidtScheduleConflictKind.SCHEDULE_NEW, proposedJobId)
    }
}
