package com.openlinkrf.mobile

fun main() {
    var passed = 0
    fun expect(condition: Boolean, message: String) {
        check(condition) { message }
        passed++
    }

    val input = listOf(
        ProcessExitRecord(100L, 4, 0, "old crash"),
        ProcessExitRecord(500L, 3, 0, "low memory"),
        ProcessExitRecord(300L, 10, 0, "user requested"),
        ProcessExitRecord(0L, 6, 0, "invalid timestamp"),
        ProcessExitRecord(200L, 6, 0, "ANR"),
        ProcessExitRecord(400L, 2, 9, "signal"),
        ProcessExitRecord(600L, 7, 0, "init")
    )
    val normalized = ProcessExitDiagnostics.normalize(35, input)
    expect(normalized.size == 5, "history must be capped at five valid records")
    expect(normalized.first().timestampMillis == 600L, "history must be newest first")
    expect(normalized.none { it.timestampMillis == 0L }, "invalid timestamps must be dropped")
    expect(ProcessExitDiagnostics.normalize(29, input).isEmpty(), "API < 30 must return no history")
    expect(ProcessExitDiagnostics.normalize(30, input).size == 5, "API 30 must be supported")

    expect(ProcessExitDiagnostics.label(35, 3, 0).contains("mémoire"), "low-memory reason label")
    expect(ProcessExitDiagnostics.label(35, 4, 0).contains("Crash"), "Java crash reason label")
    expect(ProcessExitDiagnostics.label(35, 5, 0).contains("natif"), "native crash reason label")
    expect(ProcessExitDiagnostics.label(35, 6, 0).contains("ANR"), "ANR reason label")
    val userRequested = ProcessExitDiagnostics.label(35, 10, 0)
    expect(userRequested.contains("ne prouve pas"), "user request must not be equated with Task Manager UIDT stop")
    expect(ProcessExitDiagnostics.label(32, 14, 0).contains("non reconnu"), "freezer reason must be API-gated")
    expect(ProcessExitDiagnostics.label(33, 14, 0).contains("Freezer"), "freezer reason available from API 33")
    expect(ProcessExitDiagnostics.label(33, 15, 0).contains("non reconnu"), "package state reason must be API-gated")
    expect(ProcessExitDiagnostics.label(34, 15, 0).contains("État du paquet"), "package state reason available from API 34")
    expect(ProcessExitDiagnostics.label(34, 16, 0).contains("mise à jour"), "package update reason available from API 34")
    expect(ProcessExitDiagnostics.label(35, 987654, 0) == "Motif Android non reconnu (code 987654)", "unknown codes must remain visible")

    val description = ProcessExitDiagnostics.sanitizeDescription("  détail\u0000 système\n\t confirmé  ")
    expect(description == "détail système confirmé", "description must be sanitized")
    expect(ProcessExitDiagnostics.sanitizeDescription(" \u0000 ") == null, "empty sanitized description must be omitted")
    expect(ProcessExitDiagnostics.sanitizeDescription("x".repeat(240))?.length == 180, "description must be bounded")

    println("ProcessExitDiagnosticsTestRunner: $passed/$passed PASS")
}
