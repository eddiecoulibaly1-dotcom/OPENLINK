package com.openlinkrf.mobile

import android.app.job.JobScheduler
import android.content.Context
import android.os.Build

internal enum class PendingJobReadState {
    UNSUPPORTED,
    PENDING,
    EXECUTING,
    MISSING,
    UNAVAILABLE
}

internal data class PendingJobReasonSnapshot(
    val state: PendingJobReadState,
    val reason: Int? = null
)

/** Reads one public pending reason without changing, rescheduling, or cancelling the job. */
internal object JobSchedulerPendingReasonReader {
    const val MIN_SUPPORTED_API = 34

    fun read(
        context: Context,
        jobId: Int,
        apiLevel: Int = Build.VERSION.SDK_INT
    ): PendingJobReasonSnapshot {
        if (apiLevel < MIN_SUPPORTED_API) {
            return PendingJobReasonSnapshot(PendingJobReadState.UNSUPPORTED)
        }
        if (jobId <= 0) {
            return PendingJobReasonSnapshot(PendingJobReadState.MISSING)
        }

        return try {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return PendingJobReasonSnapshot(PendingJobReadState.UNAVAILABLE)
            val reason = scheduler.getPendingJobReason(jobId)
            when (reason) {
                JobScheduler.PENDING_JOB_REASON_EXECUTING ->
                    PendingJobReasonSnapshot(PendingJobReadState.EXECUTING, reason)
                JobScheduler.PENDING_JOB_REASON_INVALID_JOB_ID ->
                    PendingJobReasonSnapshot(PendingJobReadState.MISSING, reason)
                else -> PendingJobReasonSnapshot(PendingJobReadState.PENDING, reason)
            }
        } catch (_: SecurityException) {
            PendingJobReasonSnapshot(PendingJobReadState.UNAVAILABLE)
        } catch (_: IllegalArgumentException) {
            PendingJobReasonSnapshot(PendingJobReadState.MISSING)
        } catch (_: Exception) {
            PendingJobReasonSnapshot(PendingJobReadState.UNAVAILABLE)
        }
    }
}
