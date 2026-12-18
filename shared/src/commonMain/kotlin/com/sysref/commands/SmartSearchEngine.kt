package com.sysref.commands

import kotlin.math.ln

private const val BM25_K1 = 1.2
private const val BM25_B = 0.75

/**
 * Computes canonical symptom tags for a [CommandEntry] based on its category, platform,
 * and command keywords (Layer 3).
 */
fun symptomTagsFor(entry: CommandEntry): Set<String> {
    val tags = HashSet<String>()
    when (entry.category) {
        "network" -> tags.addAll(listOf("internet", "network", "wifi", "dns", "vpn", "ping"))
        "nettools" -> tags.addAll(listOf("internet", "network", "ping", "dns", "port", "diagnostics"))
        "firewall" -> tags.addAll(listOf("firewall", "port", "network", "blocked"))
        "disks" -> tags.addAll(listOf("disk", "storage", "space", "inode"))
        "lvm" -> tags.addAll(listOf("disk", "storage"))
        "process" -> tags.addAll(listOf("slow", "cpu", "ram", "memory", "load", "process"))
        "systemd", "services" -> tags.addAll(listOf("service", "daemon", "systemd", "crash"))
        "perms" -> tags.addAll(listOf("permission", "denied", "access"))
        "selinux" -> tags.addAll(listOf("permission", "denied", "selinux", "blocked"))
        "remote" -> tags.addAll(listOf("ssh", "remote", "connection"))
        "packages" -> tags.addAll(listOf("package", "install", "update", "broken"))
        "docker" -> tags.addAll(listOf("docker", "container", "crash"))
        "nginx" -> tags.addAll(listOf("nginx", "502", "504", "web", "proxy"))
        "logs" -> tags.addAll(listOf("logs", "crash", "error", "event"))
        "boot" -> tags.addAll(listOf("bsod", "boot", "repair", "corrupt"))
        "ad" -> tags.addAll(listOf("dns", "domain", "network", "smb"))
        "files" -> tags.addAll(listOf("storage", "disk", "permission"))
        "system" -> tags.addAll(listOf("slow", "logs", "system"))
    }
    when (entry.platform) {
        "termux" -> tags.addAll(listOf("android", "termux"))
        "cmd", "ps" -> tags.add("windows")
        "linux", "debian", "rhel", "suse", "arch" -> tags.add("linux")
    }
    val cmd = entry.commandFolded
    if ("ping" in cmd || "traceroute" in cmd || "tracert" in cmd || "mtr" in cmd) {
        tags.addAll(listOf("ping", "internet", "timeout"))
    }
    if ("dig" in cmd || "nslookup" in cmd || "resolv" in cmd || "dns" in cmd || "host " in cmd) {
        tags.addAll(listOf("dns", "domain", "site"))
    }
    if (cmd.startsWith("ss ") || cmd == "ss" || "netstat" in cmd || "lsof" in cmd || "nettcpconnection" in cmd) {
        tags.addAll(listOf("port", "occupied", "socket", "listen"))
    }
    if (cmd.startsWith("df") || cmd.startsWith("du") || "psdrive" in cmd) {
        tags.addAll(listOf("disk", "space", "full", "storage"))
    }
    if (cmd.startsWith("free") || cmd.startsWith("top") || cmd.startsWith("htop") || "vmstat" in cmd || "get-process" in cmd) {
        tags.addAll(listOf("slow", "cpu", "ram", "memory", "load"))
    }
    if ("sfc" in cmd || "dism" in cmd || "chkdsk" in cmd) {
        tags.addAll(listOf("bsod", "corrupt", "repair", "windows"))
    }
    if ("ipconfig" in cmd || "netsh" in cmd) {
        tags.addAll(listOf("internet", "wifi", "dns", "vpn", "windows"))
    }
    if ("nmcli" in cmd || "rfkill" in cmd || "iw" in cmd) {
        tags.addAll(listOf("wifi", "internet", "linux"))
    }
    if ("termux-setup-storage" in cmd) {
        tags.addAll(listOf("storage", "sdcard", "permission", "termux", "android"))
    }
    if ("termux-change-repo" in cmd || cmd.startsWith("pkg ")) {
        tags.addAll(listOf("package", "mirror", "repo", "termux", "android"))
    }
    if ("termux-wake-lock" in cmd) {
        tags.addAll(listOf("background", "battery", "termux", "android"))
    }
    if ("sshd" in cmd || cmd.startsWith("ssh")) {
        tags.addAll(listOf("ssh", "remote", "port"))
    }
    return tags
}

private data class WeightedField(
    val tokens: List<String>,
    val stems: List<String>,
    val weight: Double,
)

private class IndexedScenario(
    val scenario: DiagnosticScenario,
    val fields: List<WeightedField>,
    val triggerPhrases: List<String>,
    val titlePhrases: List<String>,
    val weightedTf: Map<String, Double>,
    val conceptSet: Set<String>,
    val vocab: Set<String>,
    val docLength: Double,
)

/**
 * Pure-Kotlin BM25F search index over [DiagnosticScenario]s combining
 * Layer 2 (normalization, RU/EN stemming, synonyms, Damerau-Levenshtein typo tolerance)
 * and Layer 3 (weighted fields, symptom tags, OS hint boosting).
 */
class ScenarioSearchIndex(val scenarios: List<DiagnosticScenario>) {
    private val docs: List<IndexedScenario>
    private val df: Map<String, Int>
    private val avgDocLen: Double

    init {
        val docFreq = HashMap<String, Int>()
        val indexed = scenarios.map { sc ->
            val triggersText = sc.triggers.joinToString(" ")
            val titleText = sc.title.ru + " " + sc.title.en
            val tagsText = sc.tags.joinToString(" ")
            val summaryText = sc.summary.ru + " " + sc.summary.en
            val stepsText = sc.steps.joinToString(" ") { it.title.ru + " " + it.title.en + " " + it.command }

            val fields = listOf(
                makeField(triggersText, 3.5),
                makeField(titleText, 2.8),
                makeField(tagsText, 2.2),
                makeField(summaryText, 1.4),
                makeField(stepsText, 0.9),
            )

            val tf = HashMap<String, Double>()
            val vocab = HashSet<String>()
            val concepts = HashSet<String>()
            var dl = 0.0

            for (field in fields) {
                dl += field.tokens.size * field.weight
                for (i in field.tokens.indices) {
                    val tok = field.tokens[i]
                    val stem = field.stems[i]
                    if (tok in STOPWORDS && tok != "нет" && tok != "no") continue
                    vocab.add(tok)
                    vocab.add(stem)
                    tf[tok] = (tf[tok] ?: 0.0) + field.weight
                    if (stem != tok) {
                        tf[stem] = (tf[stem] ?: 0.0) + field.weight * 0.9
                    }
                    concepts.addAll(expandSynonymConcepts(tok))
                }
            }
            for (tag in sc.tags) {
                val nt = normalizeQueryText(tag)
                if (nt.isNotEmpty()) {
                    concepts.add(nt)
                    concepts.addAll(expandSynonymConcepts(nt))
                }
            }

            for (term in tf.keys) {
                docFreq[term] = (docFreq[term] ?: 0) + 1
            }

            IndexedScenario(
                scenario = sc,
                fields = fields,
                triggerPhrases = sc.triggers.map { normalizeQueryText(it) }.filter { it.length >= 4 },
                titlePhrases = listOf(normalizeQueryText(sc.title.ru), normalizeQueryText(sc.title.en)).filter { it.length >= 4 },
                weightedTf = tf,
                conceptSet = concepts,
                vocab = vocab,
                docLength = dl.coerceAtLeast(1.0),
            )
        }
        docs = indexed
        df = docFreq
        avgDocLen = if (indexed.isEmpty()) 1.0 else indexed.sumOf { it.docLength } / indexed.size
    }

    private fun makeField(text: String, weight: Double): WeightedField {
        val tokens = tokenizeNormalized(text)
        val stems = tokens.map { stemToken(it) }
        return WeightedField(tokens, stems, weight)
    }

    private fun idf(term: String): Double {
        val n = docs.size.toDouble()
        val freq = (df[term] ?: 0).toDouble()
        return ln((n - freq + 0.5) / (freq + 0.5) + 1.0)
    }

    fun search(
        query: String,
        osFilter: DiagnosticOsFilter = DiagnosticOsFilter.ALL,
        limit: Int = 5,
    ): List<ScenarioMatch> {
        val normQuery = normalizeQueryText(query)
        if (normQuery.length < 2 || docs.isEmpty()) return emptyList()

        val rawTokens = tokenizeNormalized(normQuery)
        if (rawTokens.isEmpty()) return emptyList()

        val meaningful = rawTokens.filter { it !in STOPWORDS || it == "нет" || it == "no" }
        val queryTokens = if (meaningful.isNotEmpty()) meaningful else rawTokens
        val osHints = detectOsHints(queryTokens)

        // Single very short token (<= 2 chars like "ip", "ls", "df") should not trigger diagnostic scenarios
        if (queryTokens.size == 1 && queryTokens.first().length <= 2) return emptyList()

        val scored = ArrayList<ScenarioMatch>()

        for (doc in docs) {
            if (!doc.scenario.matchesOs(osFilter)) continue

            var score = 0.0
            var matchedQueryTokens = 0
            var strongDirectHits = 0
            val lenNorm = 1.0 - BM25_B + BM25_B * (doc.docLength / avgDocLen)

            for (qt in queryTokens) {
                val qStem = stemToken(qt)
                var bestTermScore = 0.0

                // 1. Direct exact or stem match
                val directTf = maxOf(doc.weightedTf[qt] ?: 0.0, doc.weightedTf[qStem] ?: 0.0)
                if (directTf > 0.0) {
                    val termIdf = maxOf(idf(qt), idf(qStem))
                    bestTermScore = termIdf * (directTf * (BM25_K1 + 1.0)) / (directTf + BM25_K1 * lenNorm)
                    strongDirectHits++
                }

                // 2. Synonym expansion match
                if (bestTermScore == 0.0) {
                    val synTerms = expandSynonymTerms(qt)
                    var bestSyn = 0.0
                    for (syn in synTerms) {
                        val stf = doc.weightedTf[syn] ?: continue
                        val s = idf(syn) * (stf * (BM25_K1 + 1.0)) / (stf + BM25_K1 * lenNorm) * 0.72
                        if (s > bestSyn) bestSyn = s
                    }
                    if (bestSyn > 0.0) {
                        bestTermScore = bestSyn
                    }
                }

                // 3. Typo-tolerant (Damerau-Levenshtein) match
                if (bestTermScore == 0.0 && qt.length >= 4) {
                    var bestFuzzy = 0.0
                    for (cand in doc.vocab) {
                        if (isTypoMatch(qt, cand)) {
                            val ctf = doc.weightedTf[cand] ?: continue
                            val s = idf(cand) * (ctf * (BM25_K1 + 1.0)) / (ctf + BM25_K1 * lenNorm) * 0.65
                            if (s > bestFuzzy) bestFuzzy = s
                        }
                    }
                    if (bestFuzzy > 0.0) {
                        bestTermScore = bestFuzzy
                    }
                }

                // 4. Concept tag alignment bonus
                if (bestTermScore == 0.0) {
                    val qConcepts = expandSynonymConcepts(qt)
                    if (qConcepts.any { it in doc.conceptSet }) {
                        bestTermScore = 0.85
                    }
                }

                if (bestTermScore > 0.0) {
                    matchedQueryTokens++
                    score += bestTermScore
                }
            }

            if (matchedQueryTokens == 0) continue

            // Coverage bonus when most/all query tokens match
            val coverage = matchedQueryTokens.toDouble() / queryTokens.size.toDouble()
            score *= (0.65 + 0.55 * coverage)

            // Trigger / title phrase bonus
            if (doc.triggerPhrases.any { it == normQuery }) {
                score += 6.0
            } else if (doc.triggerPhrases.any { normQuery.contains(it) || (normQuery.length >= 5 && it.contains(normQuery)) }) {
                score += 3.5
            } else if (doc.titlePhrases.any { normQuery.length >= 5 && it.contains(normQuery) }) {
                score += 2.2
            }

            // OS hint boost / mild demotion
            if (osHints.isNotEmpty()) {
                if (osHints.any { it in doc.scenario.os }) {
                    score *= 1.35
                } else {
                    score *= 0.52
                }
            }

            val minThreshold = if (queryTokens.size == 1) 3.4 else 2.2
            if (score >= minThreshold && (queryTokens.size > 1 || strongDirectHits > 0 || score >= 4.0)) {
                scored.add(ScenarioMatch(doc.scenario, score))
            }
        }

        return scored
            .sortedWith(compareByDescending<ScenarioMatch> { it.score }.thenBy { it.scenario.id })
            .take(limit)
    }
}

private class IndexedCommand(
    val entry: CommandEntry,
    val weightedTf: Map<String, Double>,
    val vocab: Set<String>,
    val symptomTags: Set<String>,
    val docLength: Double,
)

/**
 * Pure-Kotlin BM25 command search index (Layer 2 + Layer 3).
 *
 * Keeps SYSREF's exact/prefix/word/substring command ranking at the top without regression,
 * while enriching symptom, synonym, and typo queries with BM25-ranked results.
 */
class CommandSearchIndex(val commands: List<CommandEntry>) {
    private val docs: List<IndexedCommand>
    private val df: Map<String, Int>
    private val avgDocLen: Double

    init {
        val docFreq = HashMap<String, Int>()
        val indexed = commands.map { entry ->
            val tf = HashMap<String, Double>()
            val vocab = HashSet<String>()
            var dl = 0.0

            fun addText(text: String, weight: Double) {
                val tokens = tokenizeNormalized(text)
                dl += tokens.size * weight
                for (tok in tokens) {
                    if (tok in STOPWORDS && tok != "нет" && tok != "no") continue
                    val stem = stemToken(tok)
                    vocab.add(tok)
                    vocab.add(stem)
                    tf[tok] = (tf[tok] ?: 0.0) + weight
                    if (stem != tok) tf[stem] = (tf[stem] ?: 0.0) + weight * 0.9
                }
            }

            addText(entry.command, 4.0)
            addText(entry.description, 2.0)
            if (entry.descriptionEn.isNotEmpty()) addText(entry.descriptionEn, 2.0)
            val tags = symptomTagsFor(entry)
            for (tag in tags) {
                vocab.add(tag)
                tf[tag] = (tf[tag] ?: 0.0) + 2.4
                dl += 2.4
            }

            for (term in tf.keys) {
                docFreq[term] = (docFreq[term] ?: 0) + 1
            }

            IndexedCommand(
                entry = entry,
                weightedTf = tf,
                vocab = vocab,
                symptomTags = tags,
                docLength = dl.coerceAtLeast(1.0),
            )
        }
        docs = indexed
        df = docFreq
        avgDocLen = if (indexed.isEmpty()) 1.0 else indexed.sumOf { it.docLength } / indexed.size
    }

    private fun idf(term: String): Double {
        val n = docs.size.toDouble()
        val freq = (df[term] ?: 0).toDouble()
        return ln((n - freq + 0.5) / (freq + 0.5) + 1.0)
    }

    fun search(
        query: String,
        filter: SearchFilter,
        favorites: Set<String> = emptySet(),
        favoritesOnly: Boolean = false,
    ): List<CommandEntry> {
        val trimmed = query.trim()
        if (favoritesOnly && trimmed.isEmpty()) {
            return commands
                .filter { it.id in favorites && inFilter(it, filter) }
                .sortedBy { it.index }
        }
        val folded = foldRu(trimmed)
        if (folded.isEmpty()) return emptyList()

        // Step 1: Exact / prefix / word / substring / category / platform ranking (preserves baseline behavior).
        val exactRanked = commands
            .asSequence()
            .filter { (!favoritesOnly || it.id in favorites) && inFilter(it, filter) }
            .map { it to rankOf(it, folded) }
            .filter { it.second != Int.MAX_VALUE }
            .sortedWith(
                compareBy<Pair<CommandEntry, Int>> { it.second }
                    .thenBy { if (it.second <= 3) it.first.command.length else 0 }
                    .thenBy { it.first.commandFolded }
                    .thenBy { it.first.index },
            )
            .toList()

        val rawTokens = tokenizeNormalized(trimmed)
        val queryTokens = rawTokens.filter { it !in STOPWORDS || it == "нет" || it == "no" }.ifEmpty { rawTokens }

        // If a single-token query already matched commands directly (e.g. "apt", "nmap", "ip", "chmod", "убунту"),
        // preserve exact precision and do NOT dilute with unrelated symptom-tagged commands.
        if (queryTokens.size == 1 && exactRanked.isNotEmpty()) {
            return exactRanked.map { it.first }
        }

        // Step 2: BM25 symptom + synonym + stemming + typo-tolerant scoring.
        val exactIds = exactRanked.mapTo(HashSet()) { it.first.id }
        val bm25Candidates = ArrayList<Pair<CommandEntry, Double>>()
        val osHints = detectOsHints(queryTokens)

        for (doc in docs) {
            val entry = doc.entry
            if (favoritesOnly && entry.id !in favorites) continue
            if (!inFilter(entry, filter)) continue
            if (entry.id in exactIds) continue

            var score = 0.0
            var matched = 0
            var hasNonStopMatch = false
            val lenNorm = 1.0 - BM25_B + BM25_B * (doc.docLength / avgDocLen)

            for (qt in queryTokens) {
                if (qt == "нет" || qt == "no") continue
                val qStem = stemToken(qt)
                var best = 0.0

                val dtf = maxOf(doc.weightedTf[qt] ?: 0.0, doc.weightedTf[qStem] ?: 0.0)
                if (dtf > 0.0) {
                    best = maxOf(idf(qt), idf(qStem)) * (dtf * (BM25_K1 + 1.0)) / (dtf + BM25_K1 * lenNorm)
                }

                if (best == 0.0) {
                    val concepts = expandSynonymConcepts(qt)
                    for (c in concepts) {
                        if (c in doc.symptomTags) {
                            val stf = doc.weightedTf[c] ?: 2.4
                            val s = idf(c) * (stf * (BM25_K1 + 1.0)) / (stf + BM25_K1 * lenNorm) * 0.78
                            if (s > best) best = s
                        }
                    }
                    if (best == 0.0) {
                        for (syn in expandSynonymTerms(qt)) {
                            val stf = doc.weightedTf[syn] ?: continue
                            val s = idf(syn) * (stf * (BM25_K1 + 1.0)) / (stf + BM25_K1 * lenNorm) * 0.70
                            if (s > best) best = s
                        }
                    }
                }

                if (best == 0.0 && qt.length >= 4) {
                    for (cand in doc.vocab) {
                        if (isTypoMatch(qt, cand)) {
                            val ctf = doc.weightedTf[cand] ?: continue
                            val s = idf(cand) * (ctf * (BM25_K1 + 1.0)) / (ctf + BM25_K1 * lenNorm) * 0.65
                            if (s > best) best = s
                        }
                    }
                }

                if (best > 0.0) {
                    matched++
                    hasNonStopMatch = true
                    score += best
                }
            }

            if (!hasNonStopMatch) continue
            val denom = queryTokens.count { it != "нет" && it != "no" }.coerceAtLeast(1)
            val coverage = matched.toDouble() / denom.toDouble()
            score *= (0.6 + 0.6 * coverage)

            if (osHints.isNotEmpty()) {
                val entryOs = when (entry.platform) {
                    "termux" -> "android"
                    "cmd", "ps" -> "windows"
                    else -> "linux"
                }
                if (entryOs in osHints) score *= 1.35 else score *= 0.65
            }

            val threshold = if (docs.size < 50) 0.55 else if (denom == 1) 1.3 else 1.5
            if (score >= threshold) {
                bm25Candidates.add(entry to score)
            }
        }

        val bm25Sorted = bm25Candidates
            .sortedWith(compareByDescending<Pair<CommandEntry, Double>> { it.second }.thenBy { it.first.index })
            .take(40)
            .map { it.first }

        return exactRanked.map { it.first } + bm25Sorted
    }
}
