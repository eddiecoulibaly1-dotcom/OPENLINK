package androidx.work

/** Minimal compile-time constants matching the public WorkInfo stop-reason API. */
class WorkInfo {
    companion object {
        const val STOP_REASON_FOREGROUND_SERVICE_TIMEOUT = -128
        const val STOP_REASON_NOT_STOPPED = -256
        const val STOP_REASON_UNKNOWN = -512
        const val STOP_REASON_CANCELLED_BY_APP = 1
        const val STOP_REASON_PREEMPT = 2
        const val STOP_REASON_TIMEOUT = 3
        const val STOP_REASON_DEVICE_STATE = 4
        const val STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW = 5
        const val STOP_REASON_CONSTRAINT_CHARGING = 6
        const val STOP_REASON_CONSTRAINT_CONNECTIVITY = 7
        const val STOP_REASON_CONSTRAINT_DEVICE_IDLE = 8
        const val STOP_REASON_CONSTRAINT_STORAGE_NOT_LOW = 9
        const val STOP_REASON_QUOTA = 10
        const val STOP_REASON_BACKGROUND_RESTRICTION = 11
        const val STOP_REASON_APP_STANDBY = 12
        const val STOP_REASON_USER = 13
        const val STOP_REASON_SYSTEM_PROCESSING = 14
        const val STOP_REASON_ESTIMATED_APP_LAUNCH_TIME_CHANGED = 15
    }
}
