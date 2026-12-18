package com.sysref.commands

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SmartDiagnosticSearchTest {

    // -------- Layer 2: Normalization, Stemming, Synonyms, Typo Tolerance --------

    @Test
    fun normalizesYoPunctuationAndWifi() {
        assertEquals("учетная запись", normalizeQueryText("  Учётная, запись! "))
        assertEquals("wifi не работает", normalizeQueryText("Wi-Fi не работает???"))
        assertEquals("вайфай пропал", normalizeQueryText("Вай-фай пропал..."))
    }

    @Test
    fun stemsRuAndEnWhilePreservingShortTokens() {
        assertEquals("dns", stemToken("DNS"))
        assertEquals("adb", stemToken("ADB"))
        assertEquals("ip", stemToken("ip"))
        assertEquals(stemToken("интернета"), stemToken("интернет"))
        assertEquals(stemToken("службы"), stemToken("служба"))
        assertEquals(stemToken("blocking"), stemToken("blocked"))
        assertEquals(stemToken("resolving"), stemToken("resolve"))
    }

    @Test
    fun expandsBilingualColloquialSynonyms() {
        assertTrue("internet" in expandSynonymConcepts("инет"))
        assertTrue("internet" in expandSynonymConcepts("сеть"))
        assertTrue("wifi" in expandSynonymConcepts("вайфай"))
        assertTrue("firewall" in expandSynonymConcepts("брандмауэр"))
        assertTrue("firewall" in expandSynonymConcepts("фаервол"))
        assertTrue("adb" in expandSynonymConcepts("адб"))
        assertTrue("termux" in expandSynonymConcepts("термукс"))
        assertTrue("slow" in expandSynonymConcepts("тормозит"))
        assertTrue("disk" in expandSynonymConcepts("переполнен"))
    }

    @Test
    fun typoToleranceRespectsLengthBudgets() {
        assertEquals(0, maxTypoDistance(3))
        assertEquals(1, maxTypoDistance(5))
        assertEquals(2, maxTypoDistance(8))

        // Short tokens must not fuzzy-match unrelated short words
        assertFalse(isTypoMatch("ssh", "ss"))
        assertFalse(isTypoMatch("dns", "dnf"))

        // 1 edit for length 4..6 (transposition / missing char)
        assertTrue(isTypoMatch("фаервл", "фаервол"))
        assertTrue(isTypoMatch("netwrk", "network"))

        // Up to 2 edits for length >= 7
        assertTrue(isTypoMatch("интренет", "интернет"))
        assertTrue(isTypoMatch("интрент", "интернет"))
        assertFalse(isTypoMatch("интренет", "брандмауэр"))
    }

    // -------- Layer 3: BM25 Command Ranking & Exact Command Preservation --------

    private val sampleCommands = listOf(
        CommandEntry("ip", "Управление сетевыми интерфейсами.", "linux", "network", 0, descriptionEn = "Manage network interfaces."),
        CommandEntry("ip route", "Показать таблицу маршрутизации.", "linux", "network", 1, descriptionEn = "Show routing table."),
        CommandEntry("ping -c 4 <хост>", "Проверить доступность узла по ICMP.", "linux", "nettools", 2, descriptionEn = "Check host reachability via ICMP."),
        CommandEntry("chmod +x <файл>", "Сделать файл исполняемым.", "linux", "perms", 3, descriptionEn = "Make a file executable."),
        CommandEntry("chmod", "Изменить права доступа к файлам.", "linux", "perms", 4, descriptionEn = "Change file access permissions."),
        CommandEntry("netstat -ano", "Показать открытые порты и PID.", "cmd", "nettools", 5, descriptionEn = "Show listening ports and PIDs."),
        CommandEntry("df -h", "Показать свободное место на дисках.", "linux", "disks", 6, descriptionEn = "Show free disk space."),
        CommandEntry("ufw status", "Состояние файрвола UFW.", "debian", "firewall", 7, descriptionEn = "UFW firewall status."),
        CommandEntry("termux-setup-storage", "Выдать Termux доступ к памяти Android.", "termux", "files", 8, descriptionEn = "Grant Termux access to Android storage."),
    )

    @Test
    fun exactCommandsAlwaysRankFirstWithoutRegression() {
        val index = CommandSearchIndex(sampleCommands)
        assertEquals("ip", index.search("ip", SearchFilter.ALL).first().command)
        assertEquals("chmod", index.search("chmod", SearchFilter.ALL).first().command)
        assertEquals("netstat -ano", index.search("netstat", SearchFilter.ALL).first().command)
    }

    @Test
    fun symptomAndTypoQueriesFindRelevantCommandsViaBm25() {
        val index = CommandSearchIndex(sampleCommands)

        val netHits = index.search("пропал инет", SearchFilter.ALL).map { it.command }
        assertTrue(netHits.any { "ping" in it || it.startsWith("ip") }, "Expected network commands, got $netHits")

        val diskHits = index.search("диск переполнен", SearchFilter.ALL).map { it.command }
        assertTrue("df -h" in diskHits, "Expected df -h, got $diskHits")

        val typoFw = index.search("фаервл блокирует", SearchFilter.ALL).map { it.command }
        assertTrue("ufw status" in typoFw, "Expected ufw status on typo, got $typoFw")

        val termuxHits = index.search("термукс нет доступа", SearchFilter.TERMUX).map { it.command }
        assertTrue("termux-setup-storage" in termuxHits, "Expected termux-setup-storage, got $termuxHits")
    }

    // -------- Layer 4: Decision Tree Navigation --------

    private val sampleScenario = DiagnosticScenario(
        id = "test-net",
        os = listOf("linux"),
        title = LocalizedText("Нет интернета", "No internet"),
        summary = LocalizedText("Диагностика сети", "Network check"),
        tags = listOf("internet", "network", "ping", "dns"),
        triggers = listOf("пропал интернет", "нет сети", "no internet"),
        startStepId = "s1",
        steps = listOf(
            DiagnosticStep(
                id = "s1",
                title = LocalizedText("Пинг по IP", "Ping IP"),
                instruction = LocalizedText("Проверьте пинг", "Run ping"),
                command = "sudo ping -c 4 8.8.8.8",
                question = LocalizedText("Пинг прошёл?", "Did ping succeed?"),
                options = listOf(
                    StepOption(LocalizedText("Да", "Yes"), "s_dns"),
                    StepOption(LocalizedText("Нет", "No"), "s_iface"),
                ),
            ),
            DiagnosticStep(
                id = "s_dns",
                title = LocalizedText("Проверка DNS", "Check DNS"),
                instruction = LocalizedText("Проверьте resolvectl", "Check resolvectl"),
                command = "resolvectl status",
            ),
            DiagnosticStep(
                id = "s_iface",
                title = LocalizedText("Проверка интерфейса", "Check interface"),
                instruction = LocalizedText("Проверьте ip addr", "Check ip addr"),
                command = "ip -br addr",
            ),
        ),
    )

    @Test
    fun decisionTreeBranchesBackResetAndFlatToggle() {
        var state = DecisionTreeState(sampleScenario.startStepId)
        assertEquals("s1", state.currentStepId)
        assertEquals(1, state.stepNumber)
        assertFalse(state.canGoBack)

        state = state.choose("s_dns", sampleScenario)
        assertEquals("s_dns", state.currentStepId)
        assertEquals(2, state.stepNumber)
        assertTrue(state.canGoBack)

        // Unknown step id is ignored safely
        val unchanged = state.choose("missing_id", sampleScenario)
        assertEquals(state, unchanged)

        // Back returns to start
        state = state.back()
        assertEquals("s1", state.currentStepId)
        assertFalse(state.canGoBack)

        // Branch to other path then reset
        state = state.choose("s_iface", sampleScenario)
        assertEquals("s_iface", state.currentStepId)
        state = state.reset()
        assertEquals("s1", state.currentStepId)
        assertEquals(1, state.stepNumber)

        // Flat mode toggle
        assertFalse(state.flatMode)
        state = state.toggleFlatMode()
        assertTrue(state.flatMode)
    }

    @Test
    fun stepResolvedSearchQueryStripsSudoAndPipes() {
        assertEquals("ping", sampleScenario.startStep().resolvedSearchQuery())
        val piped = DiagnosticStep(
            id = "p",
            title = LocalizedText("a", "a"),
            instruction = LocalizedText("b", "b"),
            command = "sudo ss -tulpn | grep :8080",
        )
        assertEquals("ss", piped.resolvedSearchQuery())
    }

    @Test
    fun scenarioValidationDetectsBrokenNextStepId() {
        val broken = sampleScenario.copy(
            steps = sampleScenario.steps + DiagnosticStep(
                id = "bad",
                title = LocalizedText("t", "t"),
                instruction = LocalizedText("i", "i"),
                question = LocalizedText("q?", "q?"),
                options = listOf(StepOption(LocalizedText("x", "x"), "does_not_exist")),
            ),
        )
        val errors = broken.validate()
        assertTrue(errors.any { "does_not_exist" in it }, "Expected broken ref error, got $errors")
        assertTrue(sampleScenario.validate().isEmpty())
    }
}
