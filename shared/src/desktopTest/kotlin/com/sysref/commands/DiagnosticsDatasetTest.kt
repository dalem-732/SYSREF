package com.sysref.commands

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiagnosticsDatasetTest {

    private fun readResource(path: String): String {
        val file = File("src/commonMain/composeResources/$path")
        assertTrue(file.exists(), "Missing resource: ${file.absolutePath}")
        return file.readText()
    }

    private val scenarios: List<DiagnosticScenario> by lazy {
        parseDiagnosticScenarios(readResource("files/diagnostics.json"))
    }

    private val commands: List<CommandEntry> by lazy {
        parseCommands(readResource("files/commands.json"))
    }

    @Test
    fun diagnosticsJsonIsValidCompleteAndCoversAllThreeOs() {
        assertTrue(scenarios.size >= 30, "Expected at least 30 scenarios, got ${scenarios.size}")

        val ids = scenarios.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Duplicate scenario ids found")

        val allErrors = scenarios.flatMap { it.validate() }
        assertTrue(allErrors.isEmpty(), "Validation errors:\n${allErrors.joinToString("\n")}")

        val linuxCount = scenarios.count { "linux" in it.os }
        val windowsCount = scenarios.count { "windows" in it.os }
        val androidCount = scenarios.count { "android" in it.os }
        assertTrue(linuxCount >= 10, "Linux count too low: $linuxCount")
        assertTrue(windowsCount >= 8, "Windows count too low: $windowsCount")
        assertTrue(androidCount >= 8, "Android count too low: $androidCount")
    }

    @Test
    fun matchesRussianAndEnglishQueriesAcrossAllOs() {
        val index = ScenarioSearchIndex(scenarios)

        // Russian general / Linux
        assertTrue(index.search("пропал интернет").any { it.scenario.id == "linux-no-internet" || it.scenario.id == "win-no-internet" })
        assertTrue(index.search("нет сети").any { "internet" in it.scenario.tags || "network" in it.scenario.tags })
        assertTrue(index.search("не пингуется адрес").any { "ping" in it.scenario.tags })
        assertEquals("linux-port-in-use", index.search("порт занят linux").first().scenario.id)
        assertEquals("linux-disk-full", index.search("закончилось место на диске linux").first().scenario.id)

        // Typo tolerance in Russian
        assertTrue(index.search("интренет пропал").any { "internet" in it.scenario.tags })

        // Windows RU + EN
        assertEquals("win-no-internet", index.search("нет интернета windows").first().scenario.id)
        assertEquals("win-event-viewer-bsod", index.search("синий экран windows").first().scenario.id)
        assertEquals("win-system-files-corrupt", index.search("sfc scannow").first().scenario.id)
        assertEquals("win-slow-high-load", index.search("windows slow high cpu").first().scenario.id)

        // Android & Termux RU + EN
        assertEquals("android-adb-not-detected", index.search("adb unauthorized").first().scenario.id)
        assertEquals("android-adb-not-detected", index.search("адб не видит телефон").first().scenario.id)
        assertEquals("termux-no-storage-access", index.search("termux нет доступа к файлам").first().scenario.id)
        assertEquals("termux-pkg-mirror-broken", index.search("termux mirror error").first().scenario.id)
        assertEquals("termux-background-killed", index.search("android убивает termux").first().scenario.id)
        assertEquals("android-no-internet-wifi", index.search("android no internet").first().scenario.id)

        // OS filter strictly narrows results
        val onlyAndroid = index.search("нет интернета", osFilter = DiagnosticOsFilter.ANDROID)
        assertTrue(onlyAndroid.isNotEmpty())
        assertTrue(onlyAndroid.all { "android" in it.scenario.os })

        val onlyWindows = index.search("порт занят", osFilter = DiagnosticOsFilter.WINDOWS)
        assertTrue(onlyWindows.isNotEmpty())
        assertTrue(onlyWindows.all { "windows" in it.scenario.os })
    }

    @Test
    fun exactCommandsInFullDatabaseStayAtTop() {
        val cmdIndex = CommandSearchIndex(commands)
        assertTrue(cmdIndex.search("ip", SearchFilter.ALL).first().command.startsWith("ip"))
        assertTrue(cmdIndex.search("chmod", SearchFilter.ALL).first().command.startsWith("chmod"))
        assertTrue(cmdIndex.search("netstat", SearchFilter.ALL).first().command.startsWith("netstat"))
        assertTrue(cmdIndex.search("ping", SearchFilter.ALL).first().command.startsWith("ping"))

        // Short exact command should not spam unrelated diagnostic scenarios
        val scIndex = ScenarioSearchIndex(scenarios)
        assertTrue(scIndex.search("ip").isEmpty())
    }
}
