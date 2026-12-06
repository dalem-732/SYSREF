package com.sysref.commands

import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryTest {
    @Test
    fun newestFirstAndTrimmed() {
        var history = addToHistory(emptyList(), "  nmap ")
        history = addToHistory(history, "journalctl   -u")
        assertEquals(listOf("journalctl -u", "nmap"), history)
    }

    @Test
    fun repeatedQueryMovesToTopIgnoringCaseAndYo() {
        val history = listOf("ёлка", "nmap", "ssh")
        assertEquals(listOf("NMAP", "ёлка", "ssh"), addToHistory(history, "NMAP"))
        assertEquals(listOf("елка", "nmap", "ssh"), addToHistory(history, "елка"))
    }

    @Test
    fun tooShortOrBlankQueriesAreIgnored() {
        val history = listOf("ssh")
        assertEquals(history, addToHistory(history, ""))
        assertEquals(history, addToHistory(history, "   "))
        assertEquals(history, addToHistory(history, "a"))
        assertEquals(history, addToHistory(history, "x".repeat(201)))
    }

    @Test
    fun keepsAtMostTenEntries() {
        val history = (1..15).fold(emptyList<String>()) { acc, n -> addToHistory(acc, "query $n") }
        assertEquals(HISTORY_LIMIT, history.size)
        assertEquals("query 15", history.first())
        assertEquals("query 6", history.last())
    }

    @Test
    fun removeOneAndSanitize() {
        assertEquals(listOf("a1", "c3"), removeFromHistory(listOf("a1", "b2", "c3"), "b2"))
        assertEquals(listOf("ssh", "nmap"), sanitizeHistory(listOf("ssh", "", "SSH", "nmap", " ")))
        assertEquals(HISTORY_LIMIT, sanitizeHistory((1..20).map { "q$it" }).size)
        assertEquals("q1", sanitizeHistory((1..20).map { "q$it" }).first())
    }

    @Test
    fun memoryStorageRoundTrip() {
        val storage = MemoryHistoryStorage()
        storage.saveQueries(listOf("nmap"))
        storage.saveParams(mapOf("хост" to "srv01"))
        assertEquals(listOf("nmap"), storage.loadQueries())
        assertEquals(mapOf("хост" to "srv01"), storage.loadParams())
    }
}
