package com.openlinkrf.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Explicit notification action that cancels only the matching OPENLINK UIDT job. */
class OpenLinkUidtStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val jobId = intent.getIntExtra(UidtDownloadScheduler.EXTRA_JOB_ID, -1)
        if (jobId !in 100_000..899_999) return
        UidtDownloadScheduler.cancel(context.applicationContext, jobId)
    }
}
