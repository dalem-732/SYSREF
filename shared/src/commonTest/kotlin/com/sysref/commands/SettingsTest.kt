package com.sysref.commands

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsTest {
    @Test
    fun defaultsKeepTheDarkLookAndSystemLanguage() {
        assertEquals(AppSettings(ThemeMode.DARK, AppLanguage.SYSTEM), AppSettings())
        assertEquals(AppSettings(), settingsOf(null, null))
    }

    @Test
    fun storedIdsAreParsedAndUnknownOnesFallBack() {
        assertEquals(AppSettings(ThemeMode.LIGHT, AppLanguage.EN), settingsOf("light", "en"))
        assertEquals(AppSettings(ThemeMode.SYSTEM, AppLanguage.RU), settingsOf("system", "ru"))
        assertEquals(AppSettings(), settingsOf("sepia", "de"))
    }

    @Test
    fun idsRoundTrip() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromId(it.id)) }
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.fromId(it.id)) }
    }

    @Test
    fun englishUiFollowsTheSettingAndThenTheDevice() {
        assertTrue(isEnglishUi(AppLanguage.EN, "ru"))
        assertFalse(isEnglishUi(AppLanguage.RU, "en"))
        assertFalse(isEnglishUi(AppLanguage.SYSTEM, "ru"))
        assertFalse(isEnglishUi(AppLanguage.SYSTEM, "RU"))
        assertTrue(isEnglishUi(AppLanguage.SYSTEM, "en"))
        // Any other device language gets the English UI, the default resources.
        assertTrue(isEnglishUi(AppLanguage.SYSTEM, "de"))
    }

    @Test
    fun memoryStorageKeepsTheLastSave() {
        val storage = MemorySettingsStorage()
        storage.save(AppSettings(ThemeMode.LIGHT, AppLanguage.EN))
        assertEquals(AppSettings(ThemeMode.LIGHT, AppLanguage.EN), storage.load())
    }
}
