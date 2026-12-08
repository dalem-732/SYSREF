package com.sysref.commands.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** GitHub endpoint with the newest published (non-draft, non-prerelease) release. */
const val RELEASES_API = "https://api.github.com/repos/dalem-732/SYSREF/releases/latest"
const val RELEASES_PAGE = "https://github.com/dalem-732/SYSREF/releases/latest"

/** Which installer this build can use. */
enum class UpdateTarget { ANDROID, WINDOWS, LINUX_DEB, LINUX_RPM, OTHER }

data class ReleaseAsset(val name: String, val url: String, val size: Long)

data class ReleaseInfo(
    val tag: String,
    val name: String,
    val notes: String,
    val pageUrl: String,
    val assets: List<ReleaseAsset>,
) {
    val version: String get() = UpdateLogic.cleanVersion(tag)
}

sealed interface InstallResult {
    /** The system installer is open (or the package manager is running). */
    data object Started : InstallResult

    /** Android: the user must allow installs from this app first; install resumes on return. */
    data object NeedsPermission : InstallResult

    data class Failed(val message: String) : InstallResult
}

/** Platform side: network, files, preferences and the system installer. */
interface AppUpdater {
    /** Installed version, or null when unknown (a dev run): then updates are not checked. */
    val currentVersion: String?
    val target: UpdateTarget
    fun now(): Long
    fun lastCheck(): Long
    fun cachedRelease(): String?
    fun saveCheck(time: Long, json: String)

    /** Installed version at the time of the last successful check; null for caches written before 1.8.1. */
    fun cachedForVersion(): String? = null

    /** GET [url] and return the body; throws on non-200. Must not block the main thread. */
    suspend fun fetch(url: String): String

    /** Download into app-private storage; returns the local path. Reports (bytes done, total or -1). */
    suspend fun download(asset: ReleaseAsset, onProgress: (Long, Long) -> Unit): String

    fun install(path: String): InstallResult
    fun openUrl(url: String)
}

object UpdateLogic {
    const val CHECK_INTERVAL_MS: Long = 6L * 3600 * 1000

    fun cleanVersion(tag: String): String = tag.trim().removePrefix("v").removePrefix("V").trim()

    private fun parts(v: String): List<Int> =
        cleanVersion(v).substringBefore('-').substringBefore('+').split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    private fun isPre(v: String) = '-' in cleanVersion(v).substringBefore('+')

    /** Compares 1.7.0, v1.10, 1.7.0-beta (a pre-release sorts before its release). */
    fun compare(a: String, b: String): Int {
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return when {
            isPre(a) == isPre(b) -> 0
            isPre(a) -> -1
            else -> 1
        }
    }

    fun isNewer(remote: String, current: String): Boolean = compare(remote, current) > 0

    /** Picks the installer for [target]; null means "open the release page instead". */
    fun pickAsset(assets: List<ReleaseAsset>, target: UpdateTarget): ReleaseAsset? {
        val usable = assets.filter { it.url.startsWith("https://") }
        fun ext(vararg e: String) = usable.filter { a -> e.any { a.name.endsWith(it, ignoreCase = true) } }
        val candidates = when (target) {
            UpdateTarget.ANDROID -> ext(".apk").sortedBy { it.name.contains("debug", ignoreCase = true) }
            UpdateTarget.WINDOWS -> ext(".msi") + ext(".exe")
            UpdateTarget.LINUX_DEB -> ext(".deb")
            UpdateTarget.LINUX_RPM -> ext(".rpm")
            UpdateTarget.OTHER -> emptyList()
        }
        return candidates.firstOrNull { it.name.contains("x86_64") || it.name.contains("amd64") || it.name.contains("x64") }
            ?.takeIf { target == UpdateTarget.LINUX_DEB || target == UpdateTarget.LINUX_RPM }
            ?: candidates.firstOrNull()
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): ReleaseInfo {
        val o = json.parseToJsonElement(text).jsonObject
        fun JsonObject.str(k: String) = this[k]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }.orEmpty()
        val tag = o.str("tag_name").ifBlank { throw IllegalArgumentException("no tag_name in the release") }
        val assets = runCatching { o["assets"]?.jsonArray }.getOrNull().orEmpty().mapNotNull { el ->
            val a = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            ReleaseAsset(a.str("name"), a.str("browser_download_url"), a["size"]?.jsonPrimitive?.longOrNull ?: -1)
        }
        return ReleaseInfo(tag, o.str("name").ifBlank { tag }, o.str("body"), o.str("html_url"), assets)
    }

    fun shouldCheck(now: Long, lastCheck: Long): Boolean =
        lastCheck <= 0 || now < lastCheck || now - lastCheck >= CHECK_INTERVAL_MS

    /** Release markdown as plain text for the dialog. */
    fun notesText(md: String, max: Int = 3000): String {
        val text = md.replace("\r", "").lines().joinToString("\n") { line ->
            line.replace(Regex("^#{1,6}\\s*"), "")
                .replace(Regex("^\\s*[-*]\\s+"), "• ")
                .replace("**", "")
                .replace("`", "")
        }.replace(Regex("\n{3,}"), "\n\n").trim()
        return if (text.length > max) text.take(max).trimEnd() + "…" else text
    }

    fun safeFileName(name: String): String = name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "update.bin" }

    /** A cached "nothing newer" answer is reused for at most 1 h; a known newer release for 6 h. */
    const val STALE_RECHECK_MS: Long = 1L * 3600 * 1000

    /**
     * Startup check. The network is used at most every 6 h, and when [force] (manual check).
     * The cached answer is ignored when it was stored by another installed version (after an upgrade),
     * and a cached "no newer version" answer is refreshed after 1 h instead of 6 h.
     * Returns the release only when it is newer than the installed version; throws on a forced network error.
     */
    suspend fun check(updater: AppUpdater, force: Boolean = false): ReleaseInfo? {
        val current = updater.currentVersion ?: return null
        val now = updater.now()
        var text = updater.cachedRelease()
        val sameVersion = updater.cachedForVersion() == current
        val cached = text?.let { runCatching { parse(it) }.getOrNull() }
        val cachedNewer = cached != null && isNewer(cached.tag, current)
        val interval = if (cachedNewer) CHECK_INTERVAL_MS else STALE_RECHECK_MS
        val expired = updater.lastCheck() <= 0 || now < updater.lastCheck() || now - updater.lastCheck() >= interval
        if (force || text == null || !sameVersion || expired) {
            text = try {
                updater.fetch(RELEASES_API).also { updater.saveCheck(now, it) }
            } catch (e: Exception) {
                if (force) throw e
                text
            }
        }
        val release = text?.let { runCatching { parse(it) }.getOrNull() } ?: return null
        return release.takeIf { isNewer(it.tag, current) }
    }
}
