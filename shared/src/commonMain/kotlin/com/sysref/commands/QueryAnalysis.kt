package com.sysref.commands

import kotlin.math.abs
import kotlin.math.min

private val NON_WORD = Regex("[^a-zа-я0-9]+")

/** Russian and English stopwords that carry little diagnostic signal on their own. */
internal val STOPWORDS: Set<String> = setOf(
    "и", "в", "во", "на", "по", "с", "со", "к", "ко", "о", "об", "от", "до", "из", "за", "у", "для",
    "как", "что", "это", "или", "но", "а", "же", "ли", "бы", "при", "под", "над", "через", "после",
    "меня", "мне", "мой", "моя", "мои", "все", "всё", "тут", "там", "где", "когда", "почему", "если",
    "the", "a", "an", "in", "on", "at", "to", "for", "of", "with", "by", "from", "is", "are", "was",
    "be", "been", "being", "it", "this", "that", "my", "how", "why", "what", "when", "where", "and", "or",
)

/**
 * Normalizes a query or document string:
 * lowercase, ё -> е, collapses common hyphenated tech terms (wi-fi -> wifi), strips punctuation.
 */
fun normalizeQueryText(input: String): String {
    val folded = foldRu(input)
        .replace("wi-fi", "wifi")
        .replace("вай-фай", "вайфай")
        .replace("e-mail", "email")
    return NON_WORD.replace(folded, " ").trim()
}

/** Splits normalized text into non-empty alphanumeric tokens. */
fun tokenizeNormalized(input: String): List<String> {
    val norm = normalizeQueryText(input)
    if (norm.isEmpty()) return emptyList()
    return norm.split(' ').filter { it.isNotEmpty() }
}

private val RU_SUFFIXES = listOf(
    "иями", "ями", "ами", "ому", "ему", "ого", "его", "ими", "ыми",
    "ется", "ится", "атся", "ятся", "утся", "ются",
    "ение", "ание", "ость",
    "ать", "ять", "ить", "еть", "уть", "оть",
    "ией", "иям", "иях", "ами",
    "ов", "ев", "ей", "ой", "ий", "ый", "ая", "яя", "ое", "ее", "ые", "ие",
    "ам", "ям", "ах", "ях", "ом", "ем", "ую", "юю", "ся", "сь",
    "а", "я", "у", "ю", "ы", "и", "е", "о", "ь",
)

private val EN_SUFFIXES = listOf(
    "ingly", "edly", "ation", "ition", "ment", "ness", "able", "ible", "ings",
    "ing", "ied", "ies", "ers", "est", "ion",
    "ed", "es", "ly", "er", "e", "s",
)

private fun isCyrillicWord(token: String): Boolean = token.any { it in 'а'..'я' }
private fun isLatinWord(token: String): Boolean = token.any { it in 'a'..'z' }

/**
 * Lightweight RU/EN stemmer preserving short technical tokens (len <= 3) untouched.
 */
fun stemToken(raw: String): String {
    val token = foldRu(raw)
    if (token.length <= 3) return token
    if (token.all { it.isDigit() }) return token
    val suffixes = when {
        isCyrillicWord(token) -> RU_SUFFIXES
        isLatinWord(token) -> EN_SUFFIXES
        else -> return token
    }
    for (suffix in suffixes) {
        if (token.length - suffix.length >= 3 && token.endsWith(suffix)) {
            return token.dropLast(suffix.length)
        }
    }
    return token
}

/**
 * Bilingual colloquial and sysadmin synonym groups (Layer 2).
 * Each group shares a canonical concept key (first element) and equivalent RU/EN terms.
 */
internal val SYNONYM_GROUPS: List<List<String>> = listOf(
    listOf("internet", "интернет", "инет", "сеть", "сети", "нетворк", "network", "net", "связь", "соединение", "подключение", "connection", "connectivity", "онлайн", "online", "трафик", "traffic"),
    listOf("wifi", "вайфай", "wlan", "беспроводная", "wireless", "роутер", "router"),
    listOf("no", "нет", "пропал", "пропала", "пропало", "исчез", "отвалился", "отвалилась", "сломался", "сломалась", "упал", "упала", "лежит", "недоступен", "недоступна", "down", "broken", "missing", "lost", "offline", "офлайн", "оффлайн", "failed", "fail", "ошибка", "ошибки", "error"),
    listOf("ping", "пинг", "пингуется", "пингует", "icmp", "reachable", "доступность", "timeout", "таймаут", "задержка", "latency", "адрес", "address", "хост", "host"),
    listOf("dns", "днс", "домен", "домены", "domain", "резолв", "резолвится", "resolve", "nslookup", "dig", "сайт", "сайты", "site", "sites", "hosts", "resolv"),
    listOf("vpn", "впн", "туннель", "tunnel", "wireguard", "openvpn", "прокси", "proxy"),
    listOf("port", "порт", "порты", "ports", "занят", "occupied", "busy", "listen", "слушает", "сокет", "socket", "bind", "netstat", "ss"),
    listOf("firewall", "фаервол", "файрвол", "файервол", "брандмауэр", "межсетевой", "ufw", "iptables", "nftables", "firewalld", "блокирует", "блокировка", "blocked", "block"),
    listOf("disk", "диск", "место", "хранилище", "storage", "space", "переполнен", "переполнено", "закончилось", "закончилась", "мало", "full", "inode", "иноды", "раздел", "partition", "sdcard", "флешка", "накопитель"),
    listOf("slow", "тормозит", "лагает", "медленно", "зависает", "завис", "висит", "нагрузка", "процессор", "цпу", "цп", "cpu", "ram", "озу", "оперативка", "память", "memory", "load", "oom", "swap", "своп", "lag", "freeze", "hang", "high"),
    listOf("service", "служба", "службы", "сервис", "сервисы", "демон", "юнит", "daemon", "systemd", "unit", "systemctl", "запускается", "стартует", "start", "crash", "падает", "вылетает", "вылет", "crashes"),
    listOf("permission", "права", "доступ", "владелец", "permissions", "denied", "отказано", "запрещено", "chmod", "chown", "selinux", "root", "sudo", "access", "forbidden"),
    listOf("ssh", "ссш", "sshd", "удаленный", "remote", "refused", "отклонено", "ключ", "key"),
    listOf("adb", "адб", "android", "андроид", "телефон", "смартфон", "устройство", "device", "usb", "unauthorized", "неавторизован", "отладка", "debugging", "logcat", "apk"),
    listOf("termux", "термукс", "pkg", "репозиторий", "зеркало", "mirror", "repo", "фон", "фоне", "background", "phantom", "батарея", "battery", "убивает", "killed"),
    listOf("package", "пакет", "пакеты", "packages", "apt", "dpkg", "dnf", "pacman", "установка", "обновление", "update", "upgrade", "install", "lock", "замок", "зависимости", "dependencies"),
    listOf("docker", "докер", "контейнер", "контейнеры", "container", "containers", "образ", "image", "compose"),
    listOf("nginx", "нжинкс", "энжинкс", "502", "504", "gateway", "upstream", "веб", "web", "http", "https"),
    listOf("windows", "виндовс", "винда", "win", "cmd", "powershell", "pwsh"),
    listOf("linux", "линукс", "ubuntu", "убунту", "debian", "дебиан", "fedora", "федора", "rhel", "arch", "арч", "suse"),
    listOf("bsod", "синий", "экран", "смерти", "перезагрузка", "перезагружается", "reboot", "crashdump", "sfc", "dism", "повреждены", "corrupt", "repair", "восстановление", "chkdsk"),
    listOf("logs", "лог", "логи", "журнал", "события", "event", "events", "viewer", "journalctl", "dmesg", "logcat"),
    listOf("smb", "шара", "шары", "папка", "папки", "share", "shared", "cifs", "сетевая", "445"),
)

private val termToGroups: Map<String, Set<Int>> by lazy {
    val map = HashMap<String, MutableSet<Int>>()
    SYNONYM_GROUPS.forEachIndexed { groupIdx, words ->
        for (w in words) {
            val norm = normalizeQueryText(w)
            if (norm.isNotEmpty()) {
                map.getOrPut(norm) { HashSet() }.add(groupIdx)
                val stem = stemToken(norm)
                map.getOrPut(stem) { HashSet() }.add(groupIdx)
            }
        }
    }
    map
}

private val allSynonymKeys: List<String> by lazy { termToGroups.keys.toList() }

/**
 * Optimal String Alignment (Damerau-Levenshtein) distance between two strings.
 * Handles insertions, deletions, substitutions, and adjacent transpositions.
 */
fun damerauLevenshtein(a: String, b: String): Int {
    if (a == b) return 0
    val n = a.length
    val m = b.length
    if (n == 0) return m
    if (m == 0) return n

    val d = Array(n + 1) { IntArray(m + 1) }
    for (i in 0..n) d[i][0] = i
    for (j in 0..m) d[0][j] = j

    for (i in 1..n) {
        val ca = a[i - 1]
        for (j in 1..m) {
            val cb = b[j - 1]
            val cost = if (ca == cb) 0 else 1
            var v = min(
                min(d[i - 1][j] + 1, d[i][j - 1] + 1),
                d[i - 1][j - 1] + cost,
            )
            if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                v = min(v, d[i - 2][j - 2] + 1)
            }
            d[i][j] = v
        }
    }
    return d[n][m]
}

/** Allowed edit distance for typo tolerance: 0 for <=3, 1 for 4..6, 2 for >=7. */
fun maxTypoDistance(length: Int): Int = when {
    length <= 3 -> 0
    length <= 6 -> 1
    else -> 2
}

/** True if queryToken fuzzy-matches candidateToken within Damerau-Levenshtein budget. */
fun isTypoMatch(queryToken: String, candidateToken: String): Boolean {
    if (queryToken == candidateToken) return true
    val maxDist = maxTypoDistance(queryToken.length)
    if (maxDist == 0 || candidateToken.length < 4) return false
    if (abs(queryToken.length - candidateToken.length) > maxDist) return false
    // First-character guard for 4-char tokens to avoid noisy 1-edit false positives
    if (queryToken.length == 4 && candidateToken.length == 4 &&
        queryToken[0] != candidateToken[0] && queryToken[0] != candidateToken[1]
    ) {
        return false
    }
    return damerauLevenshtein(queryToken, candidateToken) <= maxDist
}

/**
 * Expands a normalized token into canonical synonym concept keys (using exact, stem, and typo lookup).
 */
fun expandSynonymConcepts(token: String): Set<String> {
    val norm = normalizeQueryText(token)
    if (norm.isEmpty()) return emptySet()
    val stem = stemToken(norm)
    val groups = HashSet<Int>()
    termToGroups[norm]?.let { groups.addAll(it) }
    termToGroups[stem]?.let { groups.addAll(it) }
    if (groups.isEmpty() && norm.length >= 4) {
        for (key in allSynonymKeys) {
            if (isTypoMatch(norm, key)) {
                termToGroups[key]?.let { groups.addAll(it) }
            }
        }
    }
    return groups.mapTo(HashSet()) { SYNONYM_GROUPS[it].first() }
}

/** Returns all normalized/stemmed synonym tokens belonging to the same concept groups as [token]. */
fun expandSynonymTerms(token: String): Set<String> {
    val norm = normalizeQueryText(token)
    if (norm.isEmpty()) return emptySet()
    val stem = stemToken(norm)
    val groups = HashSet<Int>()
    termToGroups[norm]?.let { groups.addAll(it) }
    termToGroups[stem]?.let { groups.addAll(it) }
    if (groups.isEmpty() && norm.length >= 4) {
        for (key in allSynonymKeys) {
            if (isTypoMatch(norm, key)) {
                termToGroups[key]?.let { groups.addAll(it) }
            }
        }
    }
    val out = HashSet<String>()
    for (g in groups) {
        for (w in SYNONYM_GROUPS[g]) {
            val wn = normalizeQueryText(w)
            if (wn.isNotEmpty()) {
                out.add(wn)
                out.add(stemToken(wn))
            }
        }
    }
    return out
}

private val ANDROID_HINTS = setOf("android", "андроид", "termux", "термукс", "adb", "адб", "logcat", "телефон", "смартфон", "apk", "sdcard")
private val WINDOWS_HINTS = setOf("windows", "виндовс", "винда", "win", "cmd", "powershell", "pwsh", "bsod", "sfc", "dism", "netsh", "ipconfig", "брандмауэр", "реестр")
private val LINUX_HINTS = setOf("linux", "линукс", "ubuntu", "убунту", "debian", "дебиан", "fedora", "федора", "rhel", "arch", "арч", "suse", "systemd", "systemctl", "journalctl", "apt", "dpkg", "ufw", "iptables", "selinux", "nmcli", "nginx", "docker")

/** Detects explicit OS hints in a query to boost matching scenarios. */
fun detectOsHints(tokens: List<String>): Set<String> {
    val hints = HashSet<String>()
    for (t in tokens) {
        val stem = stemToken(t)
        if (t in ANDROID_HINTS || stem in ANDROID_HINTS) hints.add("android")
        if (t in WINDOWS_HINTS || stem in WINDOWS_HINTS) hints.add("windows")
        if (t in LINUX_HINTS || stem in LINUX_HINTS) hints.add("linux")
    }
    return hints
}
