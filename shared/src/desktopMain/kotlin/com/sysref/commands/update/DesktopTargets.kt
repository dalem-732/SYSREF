package com.sysref.commands.update

import java.io.File

/** Picks the installer format for this OS (msi on Windows, deb or rpm on Linux). */
fun detectTarget(
    osName: String = System.getProperty("os.name").orEmpty(),
    osRelease: String = runCatching { File("/etc/os-release").readText() }.getOrDefault(""),
    hasCommand: (String) -> Boolean = ::commandExists,
): UpdateTarget {
    val os = osName.lowercase()
    if (os.contains("win")) return UpdateTarget.WINDOWS
    if (!os.contains("linux")) return UpdateTarget.OTHER
    val ids = osRelease.lines()
        .filter { it.startsWith("ID=") || it.startsWith("ID_LIKE=") }
        .joinToString(" ") { it.substringAfter('=').trim('"', '\'').lowercase() }
    return when {
        Regex("suse|fedora|rhel|centos|rocky|alma|mageia|openmandriva").containsMatchIn(ids) -> UpdateTarget.LINUX_RPM
        Regex("debian|ubuntu|mint|pop|elementary|astra").containsMatchIn(ids) -> UpdateTarget.LINUX_DEB
        hasCommand("dpkg") -> UpdateTarget.LINUX_DEB
        hasCommand("rpm") -> UpdateTarget.LINUX_RPM
        else -> UpdateTarget.OTHER
    }
}

fun commandExists(name: String): Boolean =
    System.getenv("PATH").orEmpty().split(File.pathSeparator).any { File(it, name).canExecute() }

/**
 * Linux install command: a graphical root prompt (pkexec) running the distro package manager,
 * or the default handler for the package file (software centre) as a fallback.
 */
fun linuxInstallCommand(path: String, target: UpdateTarget, hasCommand: (String) -> Boolean = ::commandExists): List<String> {
    if (hasCommand("pkexec")) {
        when {
            target == UpdateTarget.LINUX_RPM && hasCommand("zypper") ->
                return listOf("pkexec", "zypper", "--non-interactive", "install", "--allow-unsigned-rpm", path)
            target == UpdateTarget.LINUX_RPM && hasCommand("dnf") -> return listOf("pkexec", "dnf", "install", "-y", path)
            target == UpdateTarget.LINUX_DEB && hasCommand("apt-get") -> return listOf("pkexec", "apt-get", "install", "-y", path)
        }
    }
    return listOf("xdg-open", path)
}

