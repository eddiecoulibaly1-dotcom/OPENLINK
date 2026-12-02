package com.openlinkrf.mobile

fun main() {
    var passed = 0
    fun expect(condition: Boolean, message: String) {
        check(condition) { message }
        passed++
    }

    val url = "https://downloads.example.test/file.bin"
    val valid = StoredResumeState(url, "https://cdn.example.test/file.bin", "\"strong-v1\"", 100L, 40L)
    fun input(
        resume: StoredResumeState? = valid,
        requestedUrl: String = url,
        maximumBytes: Long = 100L,
        known: Boolean = true,
        active: Boolean = false,
        network: Boolean = true,
        budget: Boolean = true,
        destination: Boolean = true,
        cancelled: Boolean = false,
        exit: ProcessExitRecord? = null
    ) = DownloadRecoveryInput(resume, requestedUrl, maximumBytes, known, active, network, budget, destination, cancelled, exit, 35)

    expect(DownloadRecoveryAdvisor.decide(input()).action == DownloadRecoveryAction.OFFER_MANUAL_RESUME,
        "valid partial must offer manual resume")
    val offer = DownloadRecoveryAdvisor.decide(input())
    expect(offer.manualResumeRequiresConfirmation, "manual resume must always require confirmation")
    expect(DownloadRecoveryAdvisor.decide(input(known = false)).action == DownloadRecoveryAction.TRANSFER_STATE_UNKNOWN,
        "unknown scheduler state must fail closed")
    expect(DownloadRecoveryAdvisor.decide(input(active = true)).action == DownloadRecoveryAction.TRANSFER_ALREADY_ACTIVE,
        "active transfer must not be duplicated")
    expect(DownloadRecoveryAdvisor.decide(input(resume = null)).action == DownloadRecoveryAction.NO_SAFE_PARTIAL,
        "missing partial must not be resumed")
    expect(DownloadRecoveryAdvisor.decide(input(requestedUrl = "https://other.example.test/file.bin")).action == DownloadRecoveryAction.NO_SAFE_PARTIAL,
        "source URL mismatch must not be resumed")
    expect(!DownloadRecoveryAdvisor.hasValidResume(valid.copy(strongEtag = "W/\"weak\""), url, 100L),
        "weak ETag must be refused")
    expect(!DownloadRecoveryAdvisor.hasValidResume(valid.copy(effectiveUrl = "http://cdn.example.test/file.bin"), url, 100L),
        "HTTP downgrade in effective URL must be refused")
    expect(!DownloadRecoveryAdvisor.hasValidResume(valid.copy(totalBytes = 101L), url, 100L),
        "total larger than user cap must be refused")
    expect(!DownloadRecoveryAdvisor.hasValidResume(valid.copy(partialBytes = 0L), url, 100L),
        "empty partial must be refused")
    expect(DownloadRecoveryAdvisor.decide(input(network = false)).action == DownloadRecoveryAction.WAIT_FOR_VALIDATED_NETWORK,
        "unvalidated network must defer recovery")
    expect(DownloadRecoveryAdvisor.decide(input(budget = false)).action == DownloadRecoveryAction.WAIT_FOR_DAILY_BUDGET,
        "insufficient budget must defer recovery")
    expect(DownloadRecoveryAdvisor.decide(input(destination = false)).action == DownloadRecoveryAction.DESTINATION_BUSY,
        "busy destination must defer recovery")
    val cancelled = DownloadRecoveryAdvisor.decide(input(cancelled = true))
    expect(cancelled.action == DownloadRecoveryAction.OFFER_MANUAL_RESUME && cancelled.previousUserCancellation,
        "explicit cancellation may only be resumed after a manual offer")
    expect(cancelled.manualResumeRequiresConfirmation && cancelled.message.contains("aucune reprise automatique"),
        "previous cancellation must never cause automatic resume")
    val ambiguousExit = ProcessExitRecord(1L, 10, 0, "user requested")
    val exitDecision = DownloadRecoveryAdvisor.decide(input(exit = ambiguousExit))
    expect(exitDecision.action == DownloadRecoveryAction.OFFER_MANUAL_RESUME && !exitDecision.previousUserCancellation,
        "ApplicationExitInfo user-requested is not transfer cancellation proof")
    expect(exitDecision.diagnosticContext?.contains("sans lien causal") == true,
        "process exit must be presented as non-causal context")
    expect(DownloadRecoveryAdvisor.decide(input(maximumBytes = DailyDownloadBudgetModel.MAX_RESERVATION_BYTES + 1)).action == DownloadRecoveryAction.NO_SAFE_PARTIAL,
        "cap above policy maximum must be refused")

    println("DownloadRecoveryAdvisorTestRunner: " + passed + "/" + passed + " PASS")
}
