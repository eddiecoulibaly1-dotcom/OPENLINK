package com.openlinkrf.mobile

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Reads only the calling application's bounded process-exit history.
 * It deliberately does not open ANR/tombstone traces or export the records.
 */
internal object ApplicationExitInfoReader {
    fun read(context: Context): List<ProcessExitRecord> {
        val apiLevel = Build.VERSION.SDK_INT
        if (apiLevel < ProcessExitDiagnostics.MIN_SUPPORTED_API) return emptyList()

        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return emptyList()

        val records = runCatching {
            activityManager.getHistoricalProcessExitReasons(
                context.packageName,
                0,
                ProcessExitDiagnostics.MAX_HISTORY_RECORDS
            ).map { info ->
                ProcessExitRecord(
                    timestampMillis = info.timestamp,
                    reasonCode = info.reason,
                    status = info.status,
                    description = info.description
                )
            }
        }.getOrElse { emptyList() }

        return ProcessExitDiagnostics.normalize(apiLevel, records)
    }
}
