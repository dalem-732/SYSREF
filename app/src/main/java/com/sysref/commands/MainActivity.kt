package com.sysref.commands

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sysref.commands.ui.SysRefRoot

class MainActivity : ComponentActivity() {
    private val updaterSupport: UpdaterSupport = FlavorUpdaterSupport

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val favoritesStorage = SharedPrefsFavoritesStorage(this)
        val historyStorage = SharedPrefsHistoryStorage(this)
        val settingsStorage = SharedPrefsSettingsStorage(this)
        val screen = intent.safeString("screen")
        val platform = intent.safeString("platform")
        val category = intent.safeString("category")
        val query = intent.safeString("query").orEmpty().take(MAX_QUERY_LENGTH)
        val filter = intent.safeString("filter")
        val favoritesOnly = runCatching { intent.getBooleanExtra("favorites", false) }.getOrDefault(false)
        val focusSearch = runCatching { intent.getBooleanExtra(EXTRA_FOCUS, false) }.getOrDefault(false)
        setContent {
            SysRefRoot(
                favoritesStorage = favoritesStorage,
                historyStorage = historyStorage,
                initialMode = screen.orEmpty(),
                initialPlatform = platform,
                initialCategory = category,
                initialQuery = query,
                initialFilter = filter.orEmpty(),
                initialFavoritesOnly = favoritesOnly,
                updater = updaterSupport.create(this),
                settingsStorage = settingsStorage,
                initialFocusSearch = focusSearch,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        updaterSupport.onResume()
    }

    private fun Intent.safeString(key: String): String? = runCatching { getStringExtra(key) }.getOrNull()

    companion object {
        private const val MAX_QUERY_LENGTH = 200

        /** Boolean extra: put the cursor into the search field right away (home-screen widget). */
        const val EXTRA_FOCUS = "focus"
    }
}
