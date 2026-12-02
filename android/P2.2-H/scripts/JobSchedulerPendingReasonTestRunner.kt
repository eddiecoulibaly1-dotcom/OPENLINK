package com.openlinkrf.mobile

import android.app.job.JobScheduler
import android.content.Context

private class FakePendingJobScheduler(var reason: Int) : JobScheduler() {
    var calls = 0
    var failure: RuntimeException? = null

    override fun getPendingJobReason(jobId: Int): Int {
        calls++
        failure?.let { throw it }
        return reason
    }
}

private class FakePendingJobContext(private val service: Any?) : Context() {
    override fun getSystemService(name: String): Any? =
        if (name == Context.JOB_SCHEDULER_SERVICE) service else null
}

fun main() {
    var passed = 0
    fun expect(condition: Boolean, message: String) {
        check(condition) { message }
        passed++
    }

    val known = mapOf(
        0 to "Aucune raison précise",
        1 to "État de l'application",
        2 to "veille",
        3 to "arrière-plan",
        4 to "batterie",
        5 to "recharge",
        6 to "connectivité",
        7 to "contenu",
        8 to "inactivité",
        9 to "Délai minimal",
        10 to "Prélecture",
        11 to "stockage",
        12 to "État de l'appareil",
        13 to "fenêtre jugée plus optimale",
        14 to "Quota",
        15 to "ne prouve pas un arrêt Task Manager UIDT"
    )
    known.forEach { (code, fragment) ->
        expect(JobSchedulerPendingReasonFormatter.label(35, code).contains(fragment), "wrong pending label for code $code")
    }
    expect(JobSchedulerPendingReasonFormatter.label(35, 16).contains("non reconnu"), "API 35 must not interpret API-36 deadline code")
    expect(JobSchedulerPendingReasonFormatter.label(36, 16).lowercase().contains("échéance"), "API 36 code 16 must be deadline")
    expect(JobSchedulerPendingReasonFormatter.label(33, 6).contains("indisponible"), "API <34 must not claim pending-reason support")
    expect(JobSchedulerPendingReasonFormatter.label(36, -1).contains("en cours"), "executing sentinel must be explicit")
    expect(JobSchedulerPendingReasonFormatter.label(36, -2).contains("introuvable"), "invalid-job sentinel must be explicit")
    expect(JobSchedulerPendingReasonFormatter.label(36, -128).contains("non reconnu"), "WorkManager sentinel must remain unknown")
    expect(JobSchedulerPendingReasonFormatter.label(36, 987654).contains("987654"), "unknown values must remain visible")

    val executing = FakePendingJobScheduler(JobScheduler.PENDING_JOB_REASON_EXECUTING)
    val executingResult = JobSchedulerPendingReasonReader.read(FakePendingJobContext(executing), 123456, 34)
    expect(executingResult.state == PendingJobReadState.EXECUTING, "executing job must not be displayed as pending")
    expect(executing.calls == 1, "executing state should be queried once")

    val pending = FakePendingJobScheduler(6)
    val pendingResult = JobSchedulerPendingReasonReader.read(FakePendingJobContext(pending), 123456, 34)
    expect(pendingResult.state == PendingJobReadState.PENDING && pendingResult.reason == 6, "connectivity reason should be preserved")

    val undefined = FakePendingJobScheduler(JobScheduler.PENDING_JOB_REASON_UNDEFINED)
    val undefinedResult = JobSchedulerPendingReasonReader.read(FakePendingJobContext(undefined), 123456, 36)
    expect(undefinedResult.state == PendingJobReadState.PENDING && undefinedResult.reason == 0, "undefined reason remains pending but unexplained")

    val invalid = FakePendingJobScheduler(JobScheduler.PENDING_JOB_REASON_INVALID_JOB_ID)
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(invalid), 123456, 34).state == PendingJobReadState.MISSING, "invalid job ID must be missing")

    val oldApi = FakePendingJobScheduler(6)
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(oldApi), 123456, 33).state == PendingJobReadState.UNSUPPORTED, "API 33 must be unsupported")
    expect(oldApi.calls == 0, "unsupported API must not call the new method")

    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(pending), 0, 34).state == PendingJobReadState.MISSING, "non-positive job ID must be rejected")
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(null), 123456, 34).state == PendingJobReadState.UNAVAILABLE, "missing service must be unavailable")

    val denied = FakePendingJobScheduler(6).apply { failure = SecurityException("denied") }
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(denied), 123456, 34).state == PendingJobReadState.UNAVAILABLE, "security failure must fail closed")

    val invalidArgument = FakePendingJobScheduler(6).apply { failure = IllegalArgumentException("invalid") }
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(invalidArgument), 123456, 34).state == PendingJobReadState.MISSING, "invalid job exception must be missing")

    val unexpected = FakePendingJobScheduler(6).apply { failure = IllegalStateException("system unavailable") }
    expect(JobSchedulerPendingReasonReader.read(FakePendingJobContext(unexpected), 123456, 34).state == PendingJobReadState.UNAVAILABLE, "unexpected failure must fail closed")

    println("JobSchedulerPendingReasonTestRunner: $passed/$passed PASS")
}
