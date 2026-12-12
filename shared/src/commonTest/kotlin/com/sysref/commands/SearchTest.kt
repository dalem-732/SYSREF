package com.sysref.commands

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class SearchTest {
    private val commands = listOf(
        entry(0, "apt", "Установить пакет.", "debian", "packages"),
        entry(1, "apt update", "Обновить списки пакетов.", "debian", "packages"),
        entry(2, "apt upgrade", "Установить доступные обновления пакетов.", "debian", "packages"),
        entry(3, "dnf upgrade", "Обновить установленные пакеты.", "rhel", "packages"),
        entry(4, "nmap -sV", "Определить версии сервисов на открытых портах.", "linux", "nettools"),
        entry(5, "Get-NetFirewallRule", "Список правил брандмауэра Windows.", "ps", "firewall"),
    )

    @Test
    fun exactCommandBeatsPrefix() {
        val found = searchCommands(commands, "apt", SearchFilter.ALL).map { it.command }
        assertEquals("apt", found.first())
        assertTrue(found.indexOf("apt update") < found.indexOf("apt upgrade"))
    }

    @Test
    fun prefixBeatsDescription() {
        val found = searchCommands(commands, "upgrade", SearchFilter.ALL).map { it.command }
        assertEquals(listOf("apt upgrade", "dnf upgrade"), found.take(2))
    }

    @Test
    fun matchesInsideWordAndCase() {
        val found = searchCommands(commands, "GRADE", SearchFilter.ALL).map { it.command }
        assertTrue(found.contains("apt upgrade"))
    }

    @Test
    fun russianDescriptionMatch() {
        val found = searchCommands(commands, "обнов", SearchFilter.ALL).map { it.command }
        assertTrue(found.contains("apt update"))
        assertTrue(found.contains("dnf upgrade"))
    }

    @Test
    fun yoFoldsToE() {
        val withYo = listOf(entry(0, "echo", "Учётная запись.", "linux", "users"))
        assertEquals(1, searchCommands(withYo, "учет", SearchFilter.ALL).size)
    }

    @Test
    fun debianFilterIncludesCommonLinux() {
        val found = searchCommands(commands, "nmap", SearchFilter.DEBIAN).map { it.command }
        assertEquals(listOf("nmap -sV"), found)
    }

    @Test
    fun cmdFilterHidesPowerShell() {
        val found = searchCommands(commands, "firewall", SearchFilter.CMD)
        assertTrue(found.isEmpty())
    }

    @Test
    fun toolNameDoesNotPullWholeCategory() {
        val more = commands + entry(6, "tcpdump -i eth0", "Печатать пакеты.", "linux", "nettools")
        val found = searchCommands(more, "nmap", SearchFilter.ALL).map { it.command }
        assertEquals(listOf("nmap -sV"), found)
    }

    @Test
    fun platformAliasMatches() {
        val found = searchCommands(commands, "убунту", SearchFilter.ALL)
        assertTrue(found.any { it.platform == "debian" })
        assertTrue(found.none { it.platform == "rhel" })
    }

    @Test
    fun englishDescriptionMatches() {
        val withEn = listOf(
            CommandEntry("ufw status", "Состояние файрвола.", "debian", "firewall", 0, descriptionEn = "Firewall status."),
            CommandEntry("ls", "Список файлов.", "linux", "files", 1, descriptionEn = "List files."),
        )
        assertEquals(listOf("ufw status"), searchCommands(withEn, "firewall stat", SearchFilter.ALL).map { it.command })
        // The Russian text is still searched when the English one exists.
        assertEquals(listOf("ufw status"), searchCommands(withEn, "файрвол", SearchFilter.ALL).map { it.command })
    }

    @Test
    fun commandMatchStillBeatsEnglishDescription() {
        val withEn = listOf(
            CommandEntry("netstat -s", "Статистика.", "linux", "nettools", 0, descriptionEn = "Protocol statistics, like ss -s."),
            CommandEntry("ss -s", "Сводка по сокетам.", "linux", "network", 1, descriptionEn = "Socket summary."),
        )
        assertEquals("ss -s", searchCommands(withEn, "ss -s", SearchFilter.ALL).first().command)
    }

    @Test
    fun descriptionFallsBackToRussianWithoutTranslation() {
        val plain = entry(0, "ls", "Список файлов.", "linux", "files")
        assertEquals("Список файлов.", plain.description(english = true))
        val translated = plain.copy(descriptionEn = "List files.")
        assertEquals("List files.", translated.description(english = true))
        assertEquals("Список файлов.", translated.description(english = false))
        val example = CommandExample("ls -la", "Подробно.", descriptionEn = "Long listing.")
        assertEquals("Long listing.", example.description(english = true))
        assertEquals("Подробно.", CommandExample("ls -la", "Подробно.").description(english = true))
    }

    @Test
    fun linuxFilterCoversDistrosAndCommonButNotWindowsOrTermux() {
        val mixed = listOf(
            entry(0, "grep x", "Искать.", "linux", "text"),
            entry(1, "apt update", "Обновить.", "debian", "packages"),
            entry(2, "zypper ref", "Обновить.", "suse", "packages"),
            entry(3, "pkg update", "Обновить.", "termux", "packages"),
            entry(4, "Update-Help", "Обновить.", "ps", "shell"),
        )
        val found = searchCommands(mixed, "update", SearchFilter.LINUX_ALL).map { it.platform }.toSet()
        assertEquals(setOf("debian"), found)
        val all = mixed.filter { inFilter(it, SearchFilter.LINUX_ALL) }.map { it.platform }.toSet()
        assertEquals(setOf("linux", "debian", "suse"), all)
    }

    @Test
    fun distroFilterExcludesOtherDistros() {
        assertTrue(inFilter(entry(0, "apt", "", "debian", "packages"), SearchFilter.DEBIAN))
        assertTrue(inFilter(entry(0, "ls", "", "linux", "files"), SearchFilter.DEBIAN))
        assertFalse(inFilter(entry(0, "dnf", "", "rhel", "packages"), SearchFilter.DEBIAN))
        assertFalse(inFilter(entry(0, "pkg", "", "termux", "packages"), SearchFilter.DEBIAN))
    }

    @Test
    fun termuxAndPowerShellFiltersAreExact() {
        assertTrue(inFilter(entry(0, "pkg", "", "termux", "packages"), SearchFilter.TERMUX))
        assertFalse(inFilter(entry(0, "ls", "", "linux", "files"), SearchFilter.TERMUX))
        assertTrue(inFilter(entry(0, "Get-Service", "", "ps", "services"), SearchFilter.PS))
        assertFalse(inFilter(entry(0, "sc query", "", "cmd", "services"), SearchFilter.PS))
    }

    @Test
    fun browseOfDistroShowsCommonLinuxButNotTheOtherWay() {
        assertTrue(inBrowse(entry(0, "ls", "", "linux", "files"), "arch"))
        assertFalse(inBrowse(entry(0, "pacman -Syu", "", "arch", "packages"), "linux"))
        assertFalse(inBrowse(entry(0, "ls", "", "linux", "files"), "cmd"))
    }

    @Test
    fun unknownFilterIdMeansAll() {
        assertEquals(SearchFilter.ALL, SearchFilter.fromId("nope"))
        assertEquals(SearchFilter.ALL, SearchFilter.fromId(null))
        SearchFilter.entries.forEach { assertEquals(it, SearchFilter.fromId(it.id)) }
    }

    @Test
    fun blankQueryFindsNothing() {
        assertTrue(searchCommands(commands, "   ", SearchFilter.ALL).isEmpty())
    }

    private fun entry(
        index: Int,
        command: String,
        description: String,
        platform: String,
        category: String,
    ) = CommandEntry(command, description, platform, category, index)
}
