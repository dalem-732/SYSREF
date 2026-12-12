package com.sysref.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.sysref.commands.FileFavoritesStorage
import com.sysref.commands.FileHistoryStorage
import com.sysref.commands.FileSettingsStorage
import com.sysref.commands.ui.AppShortcut
import com.sysref.commands.ui.SysRefRoot
import kotlinx.coroutines.flow.MutableSharedFlow
import org.jetbrains.skia.Image
import java.awt.Dimension

private class LaunchArgs(args: Array<String>) {
    private val values: Map<String, String> = args.filter { it.startsWith("--") && "=" in it }
        .associate { it.removePrefix("--").substringBefore("=") to it.substringAfter("=") }
    val screen: String = values["screen"].orEmpty()
    val platform: String? = values["platform"]
    val category: String? = values["category"]
    val query: String = values["query"].orEmpty().take(200)
    val filter: String = values["filter"].orEmpty()
    val favoritesOnly: Boolean = "--favorites" in args
}

fun main(args: Array<String>) {
    val launch = LaunchArgs(args)
    application {
        val shortcuts = remember { MutableSharedFlow<AppShortcut>(extraBufferCapacity = 8) }
        val storage = remember { FileFavoritesStorage() }
        val history = remember { FileHistoryStorage() }
        val settings = remember { FileSettingsStorage() }
        val updater = remember { DesktopUpdater() }
        val icon = remember {
            val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("sysref-icon.png")
            stream?.use { BitmapPainter(Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap()) }
        }
        Window(
            onCloseRequest = ::exitApplication,
            title = "SYSREF",
            icon = icon,
            state = rememberWindowState(size = DpSize(540.dp, 860.dp)),
            onPreviewKeyEvent = { event ->
                when {
                    event.type != KeyEventType.KeyDown -> false
                    (event.isCtrlPressed || event.isMetaPressed) && event.key == Key.F ->
                        shortcuts.tryEmit(AppShortcut.FocusSearch)
                    event.key == Key.Escape -> shortcuts.tryEmit(AppShortcut.Escape)
                    else -> false
                }
            },
        ) {
            window.minimumSize = Dimension(420, 560)
            SysRefRoot(
                favoritesStorage = storage,
                historyStorage = history,
                initialMode = launch.screen,
                initialPlatform = launch.platform,
                initialCategory = launch.category,
                initialQuery = launch.query,
                initialFilter = launch.filter,
                initialFavoritesOnly = launch.favoritesOnly,
                shortcuts = shortcuts,
                updater = updater,
                settingsStorage = settings,
            )
        }
    }
}
