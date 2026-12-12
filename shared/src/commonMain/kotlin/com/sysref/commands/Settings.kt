package com.sysref.commands

/** Color theme setting. [SYSTEM] follows the OS light/dark mode. */
enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromId(id: String?): ThemeMode? = entries.firstOrNull { it.id == id }
    }
}

/** Interface language. [SYSTEM] follows the device language: Russian for "ru", English for everything else. */
enum class AppLanguage(val id: String, val tag: String?) {
    SYSTEM("system", null),
    RU("ru", "ru"),
    EN("en", "en"),
    ;

    companion object {
        fun fromId(id: String?): AppLanguage? = entries.firstOrNull { it.id == id }
    }
}

/**
 * User settings. The default theme stays dark: that is how SYSREF looked before the setting existed,
 * so an upgrade does not change the look on its own.
 */
data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
)

/** True when the UI (and command descriptions) should be English for [language] on a device whose language is [systemLanguage]. */
fun isEnglishUi(language: AppLanguage, systemLanguage: String): Boolean = when (language) {
    AppLanguage.RU -> false
    AppLanguage.EN -> true
    AppLanguage.SYSTEM -> !systemLanguage.lowercase().startsWith("ru")
}

/** Settings from stored ids; unknown or missing values fall back to the defaults. */
fun settingsOf(theme: String?, language: String?): AppSettings {
    val defaults = AppSettings()
    return AppSettings(
        theme = ThemeMode.fromId(theme) ?: defaults.theme,
        language = AppLanguage.fromId(language) ?: defaults.language,
    )
}

/** Where settings are kept: SharedPreferences on Android, settings.json next to favorites.json on desktop. */
interface SettingsStorage {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

/** In-memory storage for previews and tests. */
class MemorySettingsStorage(private var settings: AppSettings = AppSettings()) : SettingsStorage {
    override fun load(): AppSettings = settings
    override fun save(settings: AppSettings) {
        this.settings = settings
    }
}
