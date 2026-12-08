package com.sysref.commands

import com.sysref.commands.update.AppUpdater
import com.sysref.commands.update.InstallResult
import com.sysref.commands.update.ReleaseAsset
import com.sysref.commands.update.UpdateLogic
import com.sysref.commands.update.UpdateTarget
import com.sysref.commands.update.detectTarget
import com.sysref.commands.update.linuxInstallCommand
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateDesktopTest {
    private class Fake(override val currentVersion: String?, var json: String?, var fail: Boolean = false) : AppUpdater {
        var fetches = 0
        var last = 0L
        var cached: String? = null
        var forVersion: String? = null
        var nowMs = 100L * 3_600_000
        override fun cachedForVersion(): String? = forVersion
        override val target = UpdateTarget.LINUX_RPM
        override fun now() = nowMs
        override fun lastCheck() = last
        override fun cachedRelease() = cached
        override fun saveCheck(time: Long, json: String) { last = time; cached = json; forVersion = currentVersion }
        override suspend fun fetch(url: String): String { fetches++; if (fail) throw IOException("offline"); return json!! }
        override suspend fun download(asset: ReleaseAsset, onProgress: (Long, Long) -> Unit) = error("unused")
        override fun install(path: String) = InstallResult.Started
        override fun openUrl(url: String) {}
    }

    private fun rel(tag: String) = """{"tag_name":"$tag","assets":[]}"""

    @Test
    fun checkUsesCacheWithinSixHours() = runBlocking {
        val f = Fake("1.6.1", rel("v1.7.0"))
        assertEquals("1.7.0", UpdateLogic.check(f)?.version)
        assertEquals(1, f.fetches)
        f.json = rel("v1.8.0")
        assertEquals("1.7.0", UpdateLogic.check(f)?.version) // cached answer, no network
        assertEquals(1, f.fetches)
        assertEquals("1.8.0", UpdateLogic.check(f, force = true)?.version)
        assertEquals(2, f.fetches)
    }

    @Test
    fun noPromptWhenCurrentOrUnknownOrOffline() = runBlocking {
        assertNull(UpdateLogic.check(Fake("1.7.0", rel("v1.7.0"))))
        val dev = Fake(null, rel("v9.0.0"))
        assertNull(UpdateLogic.check(dev))
        assertEquals(0, dev.fetches)
        assertNull(UpdateLogic.check(Fake("1.6.1", null, fail = true)))
    }

    @Test
    fun targets() {
        val none: (String) -> Boolean = { false }
        assertEquals(UpdateTarget.WINDOWS, detectTarget("Windows 11", "", none))
        assertEquals(UpdateTarget.LINUX_RPM, detectTarget("Linux", "NAME=\"openSUSE Leap\"\nID=\"opensuse-leap\"\nID_LIKE=\"suse opensuse\"", none))
        assertEquals(UpdateTarget.LINUX_DEB, detectTarget("Linux", "ID=ubuntu\nID_LIKE=debian", none))
        assertEquals(UpdateTarget.LINUX_RPM, detectTarget("Linux", "ID=fedora", none))
        assertEquals(UpdateTarget.LINUX_DEB, detectTarget("Linux", "ID=weird", { it == "dpkg" }))
        assertEquals(UpdateTarget.OTHER, detectTarget("Linux", "ID=weird", none))
        assertEquals(UpdateTarget.OTHER, detectTarget("Mac OS X", "", none))
    }

    @Test
    fun linuxCommands() {
        val all: (String) -> Boolean = { true }
        assertEquals(listOf("pkexec", "zypper", "--non-interactive", "install", "--allow-unsigned-rpm", "/t/a.rpm"),
            linuxInstallCommand("/t/a.rpm", UpdateTarget.LINUX_RPM, all))
        assertEquals(listOf("pkexec", "apt-get", "install", "-y", "/t/a.deb"), linuxInstallCommand("/t/a.deb", UpdateTarget.LINUX_DEB, all))
        assertEquals(listOf("xdg-open", "/t/a.deb"), linuxInstallCommand("/t/a.deb", UpdateTarget.LINUX_DEB) { false })
    }

    @Test
    fun staleNoUpdateCacheIsRefreshedAfterOneHour() = runBlocking {
        val f = Fake("1.7.0", rel("v1.7.0"))
        assertNull(UpdateLogic.check(f))
        assertEquals(1, f.fetches)
        f.json = rel("v1.8.0")
        f.nowMs += 30 * 60_000
        assertNull(UpdateLogic.check(f)) // 30 min: cached "nothing newer"
        assertEquals(1, f.fetches)
        f.nowMs += 31 * 60_000
        assertEquals("1.8.0", UpdateLogic.check(f)?.version) // after 1 h: network again
        assertEquals(2, f.fetches)
    }

    @Test
    fun cacheFromAnotherInstalledVersionIsIgnored() = runBlocking {
        val f = Fake("1.7.0", rel("v1.7.0"))
        UpdateLogic.check(f)
        assertEquals(1, f.fetches)
        // App upgraded to 1.8.0: the cache written by 1.7.0 is not reused even within the interval.
        val upgraded = Fake("1.8.0", rel("v1.8.1")).also { it.cached = f.cached; it.last = f.last; it.forVersion = "1.7.0"; it.nowMs = f.nowMs }
        assertEquals("1.8.1", UpdateLogic.check(upgraded)?.version)
        assertEquals(1, upgraded.fetches)
        // Cache written before 1.8.1 has no version: also refreshed.
        val legacy = Fake("1.8.0", rel("v1.8.1")).also { it.cached = rel("v1.8.0"); it.last = f.last; it.forVersion = null; it.nowMs = f.nowMs }
        assertEquals("1.8.1", UpdateLogic.check(legacy)?.version)
        assertEquals(1, legacy.fetches)
    }

    @Test
    fun manualCheckReportsErrorsAndLatest() = runBlocking {
        val offline = Fake("1.8.0", null, fail = true)
        var failed = false
        try { UpdateLogic.check(offline, force = true) } catch (e: IOException) { failed = true }
        assertTrue(failed)
        val latest = Fake("1.8.1", rel("v1.8.1"))
        assertNull(UpdateLogic.check(latest, force = true))
        assertEquals(1, latest.fetches)
        val newer = Fake("1.8.0", rel("v1.8.1"))
        assertEquals("1.8.1", UpdateLogic.check(newer, force = true)?.version)
    }
}
