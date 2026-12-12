package com.sysref.commands

/** A worked example shown under a command: a concrete command line and what it does. */
data class CommandExample(
    val command: String,
    val description: String,
    val danger: Boolean = false,
    /** English description; empty in old databases, then the Russian one is shown. */
    val descriptionEn: String = "",
) {
    fun description(english: Boolean): String = if (english && descriptionEn.isNotEmpty()) descriptionEn else description
}

data class CommandEntry(
    val command: String,
    val description: String,
    val platform: String,
    val category: String,
    val index: Int,
    val danger: Boolean = false,
    val examples: List<CommandExample> = emptyList(),
    /** English description, shown when the UI language is English. Empty means "not translated". */
    val descriptionEn: String = "",
) {
    val id: String = "$platform/$category/$command"

    internal val commandFolded: String = foldRu(command)
    internal val commandWords: List<String> = commandFolded.split(WHITESPACE)
    internal val descriptionFolded: String = foldRu(description)
    internal val descriptionEnFolded: String = foldRu(descriptionEn)

    /** The description in the UI language: English when asked and available, otherwise Russian. */
    fun description(english: Boolean): String = if (english && descriptionEn.isNotEmpty()) descriptionEn else description
}

enum class Platform(
    val id: String,
    val title: String,
    val blurb: String,
    val aliases: List<String>,
) {
    DEBIAN(
        "debian",
        "Debian/Ubuntu",
        "apt, ufw, netplan, AppArmor",
        listOf("debian", "ubuntu", "дебиан", "убунту", "убунт"),
    ),
    RHEL(
        "rhel",
        "RHEL/Fedora",
        "dnf, firewalld, SELinux",
        listOf("rhel", "rocky", "fedora", "centos", "redhat", "федора", "рокки", "альма"),
    ),
    SUSE(
        "suse",
        "openSUSE",
        "zypper, NetworkManager, SELinux",
        listOf("suse", "opensuse", "sles", "опенсюз", "сюзе"),
    ),
    ARCH(
        "arch",
        "Arch",
        "pacman, systemd",
        listOf("arch", "archlinux", "арч"),
    ),
    LINUX(
        "linux",
        "Общие для Linux",
        "файлы, systemd, сеть, LVM, git, Kubernetes, nginx, SELinux",
        listOf("linux", "линукс", "gnu"),
    ),
    TERMUX(
        "termux",
        "Termux (Android)",
        "pkg, хранилище, Termux:API, proot-distro, sshd",
        listOf("termux", "термукс", "android", "андроид"),
    ),
    CMD(
        "cmd",
        "Windows cmd",
        "cmd, netsh, wmic, bcdedit",
        listOf("cmd", "windows", "виндовс", "винда", "командная"),
    ),
    PS(
        "ps",
        "PowerShell",
        "администрирование, AD, DNS, DHCP",
        listOf("powershell", "pwsh", "повершелл", "windows", "виндовс"),
    ),
}

enum class Category(
    val id: String,
    val title: String,
    val aliases: List<String>,
) {
    PACKAGES("packages", "Пакеты", listOf("пакеты", "пакет", "packages", "package")),
    SERVICES("services", "Службы", listOf("службы", "служба", "services", "service", "сервис")),
    FIREWALL("firewall", "Файрвол", listOf("файрвол", "firewall", "брандмауэр", "межсетевой")),
    NETWORK("network", "Сеть", listOf("сеть", "сети", "network")),
    NETTOOLS("nettools", "Диагностика сети", listOf("диагностика", "сниффер", "diagnostics", "sniffer")),
    USERS("users", "Пользователи", listOf("пользователи", "пользователь", "users", "user", "группы", "группа")),
    DISKS("disks", "Диски", listOf("диски", "диск", "disks", "disk", "разделы", "раздел", "файловая")),
    LVM("lvm", "LVM", listOf("lvm", "логические тома")),
    FILES("files", "Файлы и каталоги", listOf("файлы", "файл", "каталоги", "каталог", "files", "filesystem")),
    PERMS("perms", "Права и владельцы", listOf("права", "владелец", "доступ", "permissions", "owner")),
    ARCHIVE("archive", "Архивы", listOf("архивы", "архив", "archive", "tar", "zip")),
    TEXT("text", "Текст", listOf("текст", "text")),
    PROCESS("process", "Процессы", listOf("процессы", "процесс", "process", "память")),
    SYSTEMD("systemd", "systemd", listOf("systemd", "юнит", "юниты", "таймеры")),
    CRON("cron", "Планировщик", listOf("cron", "планировщик", "расписание", "crontab", "scheduler")),
    LOGS("logs", "Журналы и безопасность", listOf("журналы", "журнал", "логи", "лог", "безопасность", "security", "logs")),
    SHELL("shell", "Оболочка", listOf("оболочка", "shell", "bash", "терминал", "terminal")),
    REMOTE("remote", "Удалённый доступ", listOf("ssh", "удалённый", "удаленный", "scp", "remote")),
    GIT("git", "Git", listOf("git", "гит", "репозиторий")),
    DOCKER("docker", "Docker", listOf("docker", "докер", "контейнер", "контейнеры")),
    SYSTEM("system", "Система", listOf("система", "system", "сведения")),
    BOOT("boot", "Загрузка и восстановление", listOf("загрузка", "восстановление", "bcdedit", "boot", "recovery")),
    TASKS("tasks", "Задачи", listOf("задачи", "задача", "планировщик", "schtasks", "tasks")),
    REGISTRY("registry", "Реестр", listOf("реестр", "registry", "reg")),
    AD("ad", "AD, DNS и DHCP", listOf("active directory", "домен", "ад", "domain")),
    KUBERNETES(
        "kubernetes",
        "Kubernetes",
        listOf("kubernetes", "kubectl", "k8s", "helm", "кубернетес", "кубер", "кластер", "cluster", "pods", "поды"),
    ),
    NGINX(
        "nginx",
        "nginx",
        listOf("nginx", "энжинкс", "нжинкс", "веб-сервер", "web server", "reverse proxy", "прокси", "certbot"),
    ),
    SELINUX(
        "selinux",
        "SELinux",
        listOf("selinux", "селинукс", "контексты", "context", "avc", "mac", "semanage", "policy", "политика"),
    ),
}

private val platformsById = Platform.entries.associateBy { it.id }
private val categoriesById = Category.entries.associateBy { it.id }

fun platformOrNull(id: String?): Platform? = id?.let { platformsById[it] }

fun categoryOrNull(id: String?): Category? = id?.let { categoriesById[it] }

fun platformById(id: String): Platform =
    platformOrNull(id) ?: error("unknown platform: $id")

fun categoryById(id: String): Category =
    categoryOrNull(id) ?: error("unknown category: $id")

val browsePlatforms: List<Platform> = Platform.entries

private val WHITESPACE = Regex("\\s+")

private val distroIds = setOf(Platform.DEBIAN.id, Platform.RHEL.id, Platform.SUSE.id, Platform.ARCH.id)
private val linuxFamily = distroIds + Platform.LINUX.id

enum class SearchFilter(val id: String, val label: String) {
    ALL("all", "все"),
    LINUX_ALL("linall", "linux"),
    DEBIAN("debian", "deb"),
    RHEL("rhel", "rhel"),
    SUSE("suse", "suse"),
    ARCH("arch", "arch"),
    TERMUX("termux", "termux"),
    CMD("cmd", "cmd"),
    PS("ps", "ps"),
    ;

    companion object {
        fun fromId(id: String?): SearchFilter = entries.firstOrNull { it.id == id } ?: ALL
    }
}

fun inBrowse(entry: CommandEntry, platformId: String): Boolean = when (platformId) {
    in distroIds -> entry.platform == platformId || entry.platform == Platform.LINUX.id
    else -> entry.platform == platformId
}

fun inFilter(entry: CommandEntry, filter: SearchFilter): Boolean = when (filter) {
    SearchFilter.ALL -> true
    SearchFilter.LINUX_ALL -> entry.platform in linuxFamily
    else -> inBrowse(entry, filter.id)
}

fun foldRu(value: String): String = buildString(value.length) {
    for (ch in value) {
        append(
            when (ch) {
                'Ё', 'ё' -> 'е'
                else -> ch.lowercaseChar()
            },
        )
    }
}

private val categoryHay: Map<String, String> = Category.entries.associate { category ->
    category.id to foldRu((listOf(category.title, category.id) + category.aliases).joinToString(" "))
}

private val platformHay: Map<String, String> = Platform.entries.associate { platform ->
    platform.id to foldRu((listOf(platform.title, platform.id) + platform.aliases).joinToString(" "))
}

fun rankOf(entry: CommandEntry, queryFolded: String): Int {
    val command = entry.commandFolded
    if (command == queryFolded) return 0
    if (command.startsWith(queryFolded)) return 1
    if (entry.commandWords.any { it.startsWith(queryFolded) }) return 2
    if (command.contains(queryFolded)) return 3
    // Both languages are searched, whatever the UI language: "firewall" and "файрвол" both work.
    if (entry.descriptionFolded.contains(queryFolded) || entry.descriptionEnFolded.contains(queryFolded)) return 4
    if (queryFolded.length >= 2) {
        if (categoryHay[entry.category].orEmpty().contains(queryFolded)) return 5
        if (platformHay[entry.platform].orEmpty().contains(queryFolded)) return 6
    }
    return Int.MAX_VALUE
}

fun searchCommands(
    commands: List<CommandEntry>,
    query: String,
    filter: SearchFilter,
): List<CommandEntry> {
    val folded = foldRu(query.trim())
    if (folded.isEmpty()) return emptyList()
    return commands
        .asSequence()
        .filter { inFilter(it, filter) }
        .map { it to rankOf(it, folded) }
        .filter { it.second != Int.MAX_VALUE }
        .sortedWith(
            compareBy<Pair<CommandEntry, Int>> { it.second }
                .thenBy { if (it.second <= 3) it.first.command.length else 0 }
                .thenBy { it.first.commandFolded }
                .thenBy { it.first.index },
        )
        .map { it.first }
        .toList()
}
