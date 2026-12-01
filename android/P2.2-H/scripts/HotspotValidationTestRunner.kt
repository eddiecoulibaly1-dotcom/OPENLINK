package com.openlinkrf.mobile

import java.io.File

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun tempFile(name: String) = File(System.getProperty("java.io.tmpdir"), "openlink-hotspot-$name-${System.nanoTime()}.tsv")

fun main() {
    val known = setOf("site-a", "site-b")
    test("authorized-only record valid") {
        check(HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), known, 1000))
    }
    test("unknown hotspot rejected") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("unknown", true, false, false, false, "", 1000, "wifi"), known, 1000))
    }
    test("future timestamp rejected") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, false, "", 2000, "wifi"), known, 1000))
    }
    test("test cannot be recorded without access authorization") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", false, true, true, false, "", 1000, "wifi"), known, 1000))
    }
    test("confirmed internet requires successful test") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, true, false, "", 1000, "wifi"), known, 1000))
    }
    test("cost verification requires note") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, true, "", 1000, "wifi"), known, 1000))
    }
    test("unsupported transport rejected") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "radio"), known, 1000))
    }
    test("too-old observation rejected") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, false, "", 1, "wifi"), known, HotspotValidationRecordRules.RETENTION_MS + 2))
    }
    test("notes length bounded") {
        check(!HotspotValidationRecordRules.isValid(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi", "n".repeat(501)), known, 1000))
    }
    test("save and reopen persisted validation") {
        val file = tempFile("persist")
        val record = HotspotValidationRecord("site-a", true, true, true, true, "0 FCFA, login required", 1000, "wifi", "Test manually on site")
        check(HotspotValidationStore(file, known, clock = { 1000L }).save(record, 1000))
        val reopened = HotspotValidationStore(file, known, clock = { 1000L }).get("site-a", 1000)
        check(reopened == record)
    }
    test("replace latest record per lead") {
        val file = tempFile("replace")
        val store = HotspotValidationStore(file, known, clock = { 1000L })
        store.save(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), 1000)
        store.save(HotspotValidationRecord("site-a", true, true, true, false, "", 2000, "wifi"), 2000)
        check(store.list(2000).size == 1 && store.get("site-a", 2000)?.internetConfirmed == true)
    }
    test("remove record") {
        val store = HotspotValidationStore(tempFile("remove"), known, clock = { 1000L })
        store.save(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), 1000)
        check(store.remove("site-a") && store.get("site-a", 1000) == null)
    }
    test("clear all local validations") {
        val file = tempFile("clear")
        val store = HotspotValidationStore(file, known, clock = { 1000L })
        store.save(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), 1000)
        store.clear()
        check(store.list(1000).isEmpty() && !file.exists())
    }
    test("store prunes expired records") {
        val file = tempFile("prune")
        val store = HotspotValidationStore(file, known, clock = { 1000L })
        store.save(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), 1000)
        check(store.prune(1000 + HotspotValidationRecordRules.RETENTION_MS + 1) == 1)
        check(store.list(1000 + HotspotValidationRecordRules.RETENTION_MS + 1).isEmpty())
    }
    test("store limit retains most recent record") {
        val file = tempFile("limit")
        val store = HotspotValidationStore(file, known, maxRecords = 1, clock = { 1000L })
        store.save(HotspotValidationRecord("site-a", true, false, false, false, "", 1000, "wifi"), 1000)
        store.save(HotspotValidationRecord("site-b", true, false, false, false, "", 2000, "wifi"), 2000)
        check(store.list(2000).size == 1 && store.get("site-b", 2000) != null)
    }
    println("${passed} hotspot validation tests passed")
}
