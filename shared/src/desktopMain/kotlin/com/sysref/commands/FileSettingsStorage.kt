package com.sysref.commands

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class SettingsJson(val theme: String? = null, val language: String? = null)

/** Settings in `settings.json` in the same directory as favorites.json, saved atomically. */
class FileSettingsStorage(private val dir: File = defaultConfigDir()) : SettingsStorage {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val file get() = File(dir, "settings.json")

    override fun load(): AppSettings = try {
        if (file.isFile) {
            val stored = json.decodeFromString(SettingsJson.serializer(), file.readText())
            settingsOf(stored.theme, stored.language)
        } else {
            AppSettings()
        }
    } catch (error: Exception) {
        AppSettings()
    }

    override fun save(settings: AppSettings) {
        writeAtomically(file, json.encodeToString(SettingsJson.serializer(), SettingsJson(settings.theme.id, settings.language.id)))
    }
}
