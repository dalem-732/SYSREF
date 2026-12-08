package com.sysref.desktop

import com.sysref.commands.defaultConfigDir
import com.sysref.commands.update.AppUpdater
import com.sysref.commands.update.InstallResult
import com.sysref.commands.update.ReleaseAsset
import com.sysref.commands.update.UpdateLogic
import com.sysref.commands.update.UpdateTarget
import com.sysref.commands.update.detectTarget
import com.sysref.commands.update.linuxInstallCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Properties
import kotlin.coroutines.coroutineContext

/** Updates for the packaged desktop app (jpackage sets jpackage.app-version; dev runs skip the check). */
class DesktopUpdater(
    override val currentVersion: String? = System.getProperty("jpackage.app-version")?.takeIf { it.isNotBlank() },
    override val target: UpdateTarget = detectTarget(),
    private val dir: File = File(defaultConfigDir(), "updates"),
) : AppUpdater {
    private val stateFile = File(dir.parentFile, "update-check.properties")

    private fun state(): Properties = Properties().apply {
        runCatching { stateFile.inputStream().use { load(it) } }
    }

    override fun now() = System.currentTimeMillis()
    override fun lastCheck(): Long = state().getProperty("checked_at")?.toLongOrNull() ?: 0
    override fun cachedRelease(): String? = runCatching { File(dir.parentFile, "update-release.json").readText() }.getOrNull()
    override fun cachedForVersion(): String? = state().getProperty("checked_for_version")
    override fun saveCheck(time: Long, json: String) {
        runCatching {
            stateFile.parentFile.mkdirs()
            File(dir.parentFile, "update-release.json").writeText(json)
            Properties().apply {
                setProperty("checked_at", time.toString())
                currentVersion?.let { setProperty("checked_for_version", it) }
            }.let { p -> stateFile.outputStream().use { p.store(it, null) } }
        }
    }

    override suspend fun fetch(url: String): String = withContext(Dispatchers.IO) {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "SYSREF-updater")
            if (c.responseCode != 200) throw IOException("GitHub HTTP ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    override suspend fun download(asset: ReleaseAsset, onProgress: (Long, Long) -> Unit): String = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val file = File(dir, UpdateLogic.safeFileName(asset.name))
        if (file.exists() && asset.size > 0 && file.length() == asset.size) return@withContext file.absolutePath
        dir.listFiles()?.forEach { it.delete() }
        val part = File(dir, file.name + ".part")
        try {
            val c = URL(asset.url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "SYSREF-updater")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            val total = if (asset.size > 0) asset.size else c.contentLengthLong
            var done = 0L
            var last = -1L
            c.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        val step = if (total > 0) done * 100 / total else done / (256 * 1024)
                        if (step != last) {
                            last = step
                            val d = done
                            withContext(Dispatchers.Main) { onProgress(d, total) }
                        }
                    }
                }
            }
            c.disconnect()
            if (asset.size > 0 && part.length() != asset.size) throw IOException("incomplete download")
            if (!part.renameTo(file)) throw IOException("cannot save ${file.name}")
            file.absolutePath
        } catch (e: Throwable) {
            part.delete()
            throw e
        }
    }

    override fun install(path: String): InstallResult = try {
        val cmd = when (target) {
            UpdateTarget.WINDOWS ->
                if (path.endsWith(".msi", ignoreCase = true)) listOf("msiexec", "/i", path) else listOf(path)
            UpdateTarget.LINUX_DEB, UpdateTarget.LINUX_RPM -> linuxInstallCommand(path, target)
            else -> null
        }
        if (cmd == null) {
            Desktop.getDesktop().open(File(path))
        } else {
            ProcessBuilder(cmd).inheritIO().start()
        }
        InstallResult.Started
    } catch (e: Exception) {
        InstallResult.Failed(e.message ?: e::class.java.simpleName)
    }

    override fun openUrl(url: String) {
        runCatching { Desktop.getDesktop().browse(URI(url)) }
            .onFailure { runCatching { ProcessBuilder("xdg-open", url).start() } }
    }
}
