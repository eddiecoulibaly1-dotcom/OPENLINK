package com.openlinkrf.mobile

import java.io.File

private var passed = 0
private fun test(name: String, block: () -> Unit) {
    try { block(); passed++; println("PASS: $name") }
    catch (e: Throwable) { System.err.println("FAIL: $name — ${e.message}"); throw e }
}
private fun tempDir(name: String) = File(System.getProperty("java.io.tmpdir"), "openlink-cache-$name-${System.nanoTime()}").apply { mkdirs() }

fun main() {
    test("save/read") {
        val dir = tempDir("save")
        val c = LocalContentCache(dir, clock = { 1000L })
        val r = c.save("Article", "offline body", 1000)
        check(r.status == CacheSaveStatus.SAVED && r.id != null)
        val savedId = r.id
        check(c.read(savedId, 1100) == "offline body")
        check(c.stats().bytesUsed == "offline body".toByteArray().size.toLong())
    }
    test("persistence after reopen") {
        val dir = tempDir("persist")
        val first = LocalContentCache(dir, clock = { 1000L })
        val id = first.save("Titre", "texte", 1000).id!!
        check(LocalContentCache(dir, clock = { 1000L }).read(id, 2000) == "texte")
    }
    test("stable duplicate updates expiry") {
        val dir = tempDir("update")
        val c = LocalContentCache(dir, clock = { 1000L })
        val a = c.save("Same", "body", 1000)
        val b = c.save("Same", "body", 2000)
        check(a.id == b.id && b.status == CacheSaveStatus.UPDATED && c.stats().entries == 1)
    }
    test("least-recently-used eviction") {
        val dir = tempDir("lru")
        val c = LocalContentCache(dir, maxBytes = 6, maxEntries = 3, maxEntryBytes = 6, clock = { 1000L })
        val a = c.save("A", "aaa", 1000).id!!
        val b = c.save("B", "bbb", 2000).id!!
        c.read(a, 3000) // A is now newer
        val d = c.save("D", "ddd", 4000)
        check(d.status == CacheSaveStatus.SAVED)
        check(c.read(a, 5000) == "aaa" && c.read(b, 5000) == null)
    }
    test("pinned item is protected from eviction") {
        val dir = tempDir("pin")
        val c = LocalContentCache(dir, maxBytes = 6, maxEntries = 2, maxEntryBytes = 6, clock = { 1000L })
        val a = c.save("A", "aaa", 1000).id!!
        c.pin(a, true)
        c.save("B", "bbb", 2000)
        val result = c.save("C", "ccc", 3000)
        check(result.status == CacheSaveStatus.SAVED && c.read(a, 4000) == "aaa")
    }
    test("storage full when all candidates pinned") {
        val dir = tempDir("full")
        val c = LocalContentCache(dir, maxBytes = 6, maxEntries = 2, maxEntryBytes = 6, clock = { 1000L })
        val a = c.save("A", "aaa", 1000).id!!
        val b = c.save("B", "bbb", 2000).id!!
        c.pin(a, true); c.pin(b, true)
        check(c.save("C", "ccc", 3000).status == CacheSaveStatus.STORAGE_FULL)
    }
    test("TTL expiry removes old unpinned item") {
        val dir = tempDir("ttl")
        val c = LocalContentCache(dir, ttlMs = 100, clock = { 1000L })
        val id = c.save("A", "text", 1000).id!!
        check(c.pruneExpired(1101) == 1 && c.read(id, 1101) == null)
    }
    test("pinned entry survives TTL") {
        val dir = tempDir("pinnedttl")
        val c = LocalContentCache(dir, ttlMs = 100, clock = { 1000L })
        val id = c.save("A", "text", 1000).id!!
        c.pin(id, true)
        check(c.pruneExpired(1101) == 0 && c.read(id, 1101) == "text")
    }
    test("expired unpinned item cannot be rescued by pinning") {
        val dir = tempDir("pin-expired")
        val c = LocalContentCache(dir, ttlMs = 100, clock = { 1101L })
        val id = c.save("A", "text", 1000).id!!
        check(!c.pin(id, true))
        check(c.read(id, 1101) == null && c.stats().entries == 0)
        check(!File(dir, "$id.txt").exists())
    }
    test("expired content stays hidden when index pruning fails") {
        val dir = tempDir("prune-io-failure")
        val c = LocalContentCache(dir, ttlMs = 100, clock = { 1101L })
        val id = c.save("A", "text", 1000).id!!
        val index = File(dir, "index.tsv")
        check(index.delete())
        check(index.mkdirs()) // make index replacement fail, while the in-memory record remains
        check(!c.pin(id, true))
        check(c.read(id, 1101) == null)
        check(c.list(1101).none { it.id == id })
        c.clear()
    }
    test("oversized entry rejected") {
        val c = LocalContentCache(tempDir("large"), maxBytes = 5, maxEntryBytes = 5, clock = { 1000L })
        check(c.save("A", "123456", 1000).status == CacheSaveStatus.TOO_LARGE)
    }
    test("empty content rejected") {
        check(LocalContentCache(tempDir("empty"), clock = { 1000L }).save("A", "  ", 1000).status == CacheSaveStatus.EMPTY_CONTENT)
    }
    test("blank and too long titles rejected") {
        val c = LocalContentCache(tempDir("title"), clock = { 1000L })
        check(c.save(" ", "x", 1000).status == CacheSaveStatus.INVALID_TITLE)
        check(c.save("x".repeat(201), "x", 1000).status == CacheSaveStatus.INVALID_TITLE)
    }
    test("unsafe identifier rejected") {
        val c = LocalContentCache(tempDir("safe"), clock = { 1000L })
        check(c.read("../index", 1000) == null && !c.remove("../index"))
    }
    test("clear removes entries and files") {
        val dir = tempDir("clear")
        val c = LocalContentCache(dir, clock = { 1000L })
        c.save("A", "body", 1000)
        c.clear()
        check(c.stats().entries == 0 && c.stats().bytesUsed == 0L && !File(dir, "index.tsv").exists())
    }
    test("entry-count cap evicts oldest unpinned") {
        val c = LocalContentCache(tempDir("count"), maxBytes = 100, maxEntries = 2, maxEntryBytes = 100)
        val a = c.save("A", "1", 1000).id!!
        c.save("B", "2", 2000)
        c.save("C", "3", 3000)
        check(c.read(a, 4000) == null && c.stats().entries == 2)
    }
    test("failed capacity plan does not evict earlier cache items") {
        val c = LocalContentCache(tempDir("transactional"), maxBytes = 6, maxEntries = 3, maxEntryBytes = 6, clock = { 1000L })
        val a = c.save("A", "aaa", 1000).id!!
        val b = c.save("B", "bbb", 2000).id!!
        c.pin(b, true)
        check(c.save("C", "cccc", 3000).status == CacheSaveStatus.STORAGE_FULL)
        check(c.read(a, 4000) == "aaa" && c.read(b, 4000) == "bbb" && c.stats().entries == 2)
    }
    test("unpinned item expires after pin is removed") {
        val c = LocalContentCache(tempDir("unpin-expire"), ttlMs = 100, clock = { 1000L })
        val id = c.save("A", "text", 1000).id!!
        c.pin(id, true); c.pin(id, false)
        check(c.pruneExpired(1101) == 1 && c.read(id, 1101) == null)
    }
    test("corrupt payload rejected and removed") {
        val dir = tempDir("corrupt")
        val c = LocalContentCache(dir, clock = { 1000L })
        val id = c.save("A", "body", 1000).id!!
        File(dir, "$id.txt").writeText("tampered")
        check(c.read(id, 1100) == null && c.stats().entries == 0)
    }
    test("duplicate save repairs corrupted payload") {
        val dir = tempDir("repair")
        val c = LocalContentCache(dir, clock = { 1000L })
        val id = c.save("A", "body", 1000).id!!
        File(dir, "$id.txt").writeText("tampered")
        check(c.save("A", "body", 2000).status == CacheSaveStatus.UPDATED && c.read(id, 3000) == "body")
    }
    println("${passed} local cache tests passed")
}
