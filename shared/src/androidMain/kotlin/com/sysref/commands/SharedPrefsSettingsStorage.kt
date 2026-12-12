package com.sysref.commands

import android.content.Context

/** Settings in app-private SharedPreferences, file "settings": keys "theme" and "language" (ids from [ThemeMode] and [AppLanguage]). */
class SharedPrefsSettingsStorage(context: Context) : SettingsStorage {
    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    override fun load(): AppSettings = runCatching {
        settingsOf(prefs.getString(THEME, null), prefs.getString(LANGUAGE, null))
    }.getOrNull() ?: AppSettings()

    override fun save(settings: AppSettings) {
        prefs.edit()
            .putString(THEME, settings.theme.id)
            .putString(LANGUAGE, settings.language.id)
            .apply()
    }

    private companion object {
        const val THEME = "theme"
        const val LANGUAGE = "language"
    }
}
