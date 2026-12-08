package com.sysref.commands

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sysref.commands.update.AppUpdater
import com.sysref.commands.update.InstallResult
import com.sysref.commands.update.ReleaseAsset
import com.sysref.commands.update.UpdateLogic
import com.sysref.commands.update.UpdateTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** Downloads the release APK into filesDir/updates and opens the system install prompt. */
class AndroidUpdater(private val activity: Activity) : AppUpdater {
    private val prefs = activity.getSharedPreferences("updates", Context.MODE_PRIVATE)

    override val currentVersion: String? =
        runCatching { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName }.getOrNull()
    override val target = UpdateTarget.ANDROID

    override fun now() = System.currentTimeMillis()
    override fun lastCheck() = prefs.getLong("checked_at", 0)
    override fun cachedRelease(): String? = prefs.getString("release_json", null)
    override fun saveCheck(time: Long, json: String) {
        prefs.edit().putLong("checked_at", time).putString("release_json", json)
            .putString("checked_for_version", currentVersion).apply()
    }

    override fun cachedForVersion(): String? = prefs.getString("checked_for_version", null)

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

    override suspend fun download(asset: ReleaseAsset, onProgress: (Long, Long) -> Unit): String =
        withContext(Dispatchers.IO) {
            val dir = File(activity.filesDir, "updates").apply { mkdirs() }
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
                var lastPct = -1L
                c.inputStream.use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            val pct = if (total > 0) done * 100 / total else done / (256 * 1024)
                            if (pct != lastPct) {
                                lastPct = pct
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

    override fun install(path: String): InstallResult {
        val file = File(path)
        if (Build.VERSION.SDK_INT >= 26 && !activity.packageManager.canRequestPackageInstalls()) {
            prefs.edit().putString("pending_install", path).apply()
            return try {
                activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}")))
                InstallResult.NeedsPermission
            } catch (e: Exception) {
                InstallResult.Failed(e.message ?: "settings unavailable")
            }
        }
        return try {
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.updates", file)
            activity.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            InstallResult.Started
        } catch (e: Exception) {
            InstallResult.Failed(e.message ?: e::class.java.simpleName)
        }
    }

    /** Back from "Install unknown apps": continue the pending install once allowed. */
    fun resumePendingInstall() {
        val path = prefs.getString("pending_install", null) ?: return
        if (!File(path).exists()) {
            prefs.edit().remove("pending_install").apply()
            return
        }
        if (Build.VERSION.SDK_INT < 26 || activity.packageManager.canRequestPackageInstalls()) {
            prefs.edit().remove("pending_install").apply()
            install(path)
        }
    }

    override fun openUrl(url: String) {
        runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
