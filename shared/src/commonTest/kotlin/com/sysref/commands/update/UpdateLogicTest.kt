package com.sysref.commands.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateLogicTest {
    private val v161 = listOf(
        "sysref-1.6.1-1.x86_64.rpm", "SYSREF-1.6.1.msi", "sysref-v1.6.1-linux-x64.tar.gz", "sysref-v1.6.1.apk", "sysref_1.6.1-1_amd64.deb",
    ).map { ReleaseAsset(it, "https://github.com/dalem-732/SYSREF/releases/download/v1.6.1/$it", 100) }

    @Test
    fun versions() {
        assertTrue(UpdateLogic.isNewer("v1.7.0", "1.6.1"))
        assertTrue(UpdateLogic.isNewer("1.10.0", "1.9.9"))
        assertTrue(UpdateLogic.isNewer("1.6.2", "1.6.1"))
        assertFalse(UpdateLogic.isNewer("v1.6.1", "1.6.1"))
        assertFalse(UpdateLogic.isNewer("1.7", "1.7.0"))
        assertFalse(UpdateLogic.isNewer("1.6.0", "1.6.1"))
        assertFalse(UpdateLogic.isNewer("1.7.0-rc1", "1.7.0"))
        assertTrue(UpdateLogic.isNewer("1.7.0", "1.7.0-rc1"))
    }

    @Test
    fun assetPerTarget() {
        assertEquals("sysref-v1.6.1.apk", UpdateLogic.pickAsset(v161, UpdateTarget.ANDROID)?.name)
        assertEquals("SYSREF-1.6.1.msi", UpdateLogic.pickAsset(v161, UpdateTarget.WINDOWS)?.name)
        assertEquals("sysref_1.6.1-1_amd64.deb", UpdateLogic.pickAsset(v161, UpdateTarget.LINUX_DEB)?.name)
        assertEquals("sysref-1.6.1-1.x86_64.rpm", UpdateLogic.pickAsset(v161, UpdateTarget.LINUX_RPM)?.name)
        assertNull(UpdateLogic.pickAsset(v161, UpdateTarget.OTHER))
        assertNull(UpdateLogic.pickAsset(v161.filter { !it.name.endsWith(".msi") }, UpdateTarget.WINDOWS))
        assertNull(UpdateLogic.pickAsset(listOf(ReleaseAsset("a.apk", "http://plain/a.apk", 1)), UpdateTarget.ANDROID))
    }

    @Test
    fun parseRelease() {
        val r = UpdateLogic.parse(
            """{"tag_name":"v1.7.0","name":"SYSREF 1.7.0","html_url":"https://github.com/dalem-732/SYSREF/releases/tag/v1.7.0",
               "body":"## What's new\r\n- **Updates** from the app","assets":[{"name":"sysref-v1.7.0.apk","size":42,
               "browser_download_url":"https://github.com/dalem-732/SYSREF/releases/download/v1.7.0/sysref-v1.7.0.apk"}],"draft":false}""",
        )
        assertEquals("1.7.0", r.version)
        assertEquals(42L, r.assets.single().size)
        assertEquals("What's new\n• Updates from the app", UpdateLogic.notesText(r.notes))
        assertFailsWith<IllegalArgumentException> { UpdateLogic.parse("{}") }
    }

    @Test
    fun interval() {
        val h = 3_600_000L
        assertTrue(UpdateLogic.shouldCheck(10 * h, 0))
        assertFalse(UpdateLogic.shouldCheck(10 * h, 5 * h))
        assertTrue(UpdateLogic.shouldCheck(11 * h, 5 * h))
        assertTrue(UpdateLogic.shouldCheck(4 * h, 5 * h))
    }

    @Test
    fun fileNames() {
        assertEquals("SYSREF-1.7.0.msi", UpdateLogic.safeFileName("SYSREF-1.7.0.msi"))
        assertEquals(".._x.deb", UpdateLogic.safeFileName("../x.deb"))
    }
}
