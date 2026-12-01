package com.openlinkrf.mobile

fun main() {
    val now = 1_800_000_000_000L
    val recent = DiagnosticHistoryRecord(now - 1000, "INTERNET_OK", 42, 0, false, "wifi")
    val cases = listOf(
        "encode/decode round-trip" to (DiagnosticHistoryRecord.decode(recent.encode()) == recent),
        "invalid record rejected" to (DiagnosticHistoryRecord.decode("bad|data") == null),
        "retention prunes older than 7 days" to (DiagnosticHistoryPolicy.prune(listOf(recent, recent.copy(timestampMs = now - DiagnosticHistoryPolicy.RETENTION_MS - 1)), now).size == 1),
        "future timestamp pruned" to (DiagnosticHistoryPolicy.prune(listOf(recent.copy(timestampMs = now + 5000)), now).isEmpty()),
        "limit 50" to (DiagnosticHistoryPolicy.prune((0..75).map { recent.copy(timestampMs = now - it) }, now).size == 50),
        "records sorted newest first" to (DiagnosticHistoryPolicy.prune(listOf(recent.copy(timestampMs = now - 20), recent.copy(timestampMs = now - 2)), now).first().timestampMs == now - 2),
        "JSON schema export" to (DiagnosticHistoryPolicy.exportJson(listOf(recent), now).contains("\"schemaVersion\":1") && DiagnosticHistoryPolicy.exportJson(listOf(recent), now).contains("\"records\"")),
        "no SSID field exported" to (!DiagnosticHistoryPolicy.exportJson(listOf(recent), now).contains("ssid")),
    )
    cases.forEach { (name, pass) -> println("${if (pass) "PASS" else "FAIL"}: $name") }
    check(cases.all { it.second })
    println("PASS: ${cases.size} DiagnosticHistory model cases")
}
