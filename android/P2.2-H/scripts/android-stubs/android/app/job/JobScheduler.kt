package android.app.job

open class JobScheduler {
    open fun getPendingJobReason(jobId: Int): Int = PENDING_JOB_REASON_UNDEFINED

    companion object {
        const val PENDING_JOB_REASON_UNDEFINED = 0
        const val PENDING_JOB_REASON_EXECUTING = -1
        const val PENDING_JOB_REASON_INVALID_JOB_ID = -2
    }
}
