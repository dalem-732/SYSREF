package com.sysref.commands.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.sysref.commands.AppSettings
import com.sysref.commands.CommandEntry
import com.sysref.commands.DiagnosticScenario
import com.sysref.commands.CommandExample
import com.sysref.commands.FavoritesStorage
import com.sysref.commands.HistoryStorage
import com.sysref.commands.MemoryHistoryStorage
import com.sysref.commands.MemorySettingsStorage
import com.sysref.commands.SettingsStorage
import com.sysref.commands.isEnglishUi
import com.sysref.commands.SearchFilter
import com.sysref.commands.addToHistory
import com.sysref.commands.hasPlaceholders
import com.sysref.commands.loadCommands
import com.sysref.commands.loadDiagnosticScenarios
import com.sysref.commands.migrateFavorites
import com.sysref.commands.rememberParams
import com.sysref.commands.removeFromHistory
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.copied
import com.sysref.commands.resources.copied_danger
import com.sysref.commands.resources.favorite_added
import com.sysref.commands.resources.favorite_removed
import com.sysref.commands.resources.load_error
import com.sysref.commands.resources.loading
import com.sysref.commands.toggleFavorite
import com.sysref.commands.update.AppUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** True when command descriptions should be shown in English (the UI language is English). */
internal val LocalEnglishDescriptions = staticCompositionLocalOf { false }

private sealed interface LoadState {
    data object Loading : LoadState
    data class Ready(val commands: List<CommandEntry>, val scenarios: List<DiagnosticScenario>) : LoadState
    data class Failed(val message: String) : LoadState
}

@Composable
fun SysRefRoot(
    favoritesStorage: FavoritesStorage,
    historyStorage: HistoryStorage = MemoryHistoryStorage(),
    initialMode: String = Screen.BROWSE.id,
    initialPlatform: String? = null,
    initialCategory: String? = null,
    initialQuery: String = "",
    initialFilter: String = SearchFilter.ALL.id,
    initialFavoritesOnly: Boolean = false,
    shortcuts: Flow<AppShortcut> = emptyFlow(),
    updater: AppUpdater? = null,
    settingsStorage: SettingsStorage = MemorySettingsStorage(),
    initialFocusSearch: Boolean = false,
) {
    var settings by remember { mutableStateOf(settingsStorage.load()) }
    val state by produceState<LoadState>(LoadState.Loading) {
        value = try {
            coroutineScope {
                val cmds = async { loadCommands() }
                val diags = async { runCatching { loadDiagnosticScenarios() }.getOrDefault(emptyList()) }
                LoadState.Ready(cmds.await(), diags.await())
            }
        } catch (error: Exception) {
            LoadState.Failed(error.message ?: error::class.simpleName.orEmpty())
        }
    }
    val target = remember(initialMode, initialPlatform, initialCategory) {
        launchTarget(initialMode, initialPlatform, initialCategory)
    }
    val english = isEnglishUi(settings.language, systemLanguage())
    ProvideAppLocale(settings.language.tag) {
        SysRefTheme(dark = isDarkTheme(settings.theme)) {
            CompositionLocalProvider(LocalEnglishDescriptions provides english) {
                SysRefApp(
            commands = (state as? LoadState.Ready)?.commands,
            scenarios = (state as? LoadState.Ready)?.scenarios.orEmpty(),
            loadError = (state as? LoadState.Failed)?.message,
            favoritesStorage = favoritesStorage,
            historyStorage = historyStorage,
            initialScreen = target.screen,
            initialPlatform = target.platformId,
            initialCategory = target.categoryId,
            initialQuery = initialQuery,
            initialFilter = SearchFilter.fromId(initialFilter),
            initialFavoritesOnly = initialFavoritesOnly,
            shortcuts = shortcuts,
            updater = updater,
            settings = settings,
            onSettings = { updated ->
                if (updated != settings) {
                    settings = updated
                    settingsStorage.save(updated)
                }
            },
            initialFocusSearch = initialFocusSearch,
        )
                UpdatePrompt(updater)
            }
        }
    }
}

@Composable
fun SysRefApp(
    commands: List<CommandEntry>?,
    scenarios: List<DiagnosticScenario> = emptyList(),
    loadError: String? = null,
    favoritesStorage: FavoritesStorage,
    historyStorage: HistoryStorage = MemoryHistoryStorage(),
    initialScreen: Screen = Screen.BROWSE,
    initialPlatform: String? = null,
    initialCategory: String? = null,
    initialQuery: String = "",
    initialFilter: SearchFilter = SearchFilter.ALL,
    initialFavoritesOnly: Boolean = false,
    shortcuts: Flow<AppShortcut> = emptyFlow(),
    updater: AppUpdater? = null,
    settings: AppSettings = AppSettings(),
    onSettings: (AppSettings) -> Unit = {},
    initialFocusSearch: Boolean = false,
) {
    var screen by rememberSaveable { mutableStateOf(initialScreen) }
    var platformId by rememberSaveable { mutableStateOf(initialPlatform) }
    var categoryId by rememberSaveable { mutableStateOf(initialCategory) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var favoritesOnly by rememberSaveable { mutableStateOf(initialFavoritesOnly) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var favorites by remember {
        val loaded = favoritesStorage.load()
        val migrated = migrateFavorites(loaded)
        if (migrated != loaded) favoritesStorage.save(migrated)
        mutableStateOf(migrated)
    }
    // The home-screen widget opens search with the cursor already in the query field.
    var focusSearchTick by remember { mutableIntStateOf(if (initialFocusSearch && initialScreen == Screen.SEARCH) 1 else 0) }
    var history by remember { mutableStateOf(historyStorage.loadQueries()) }
    var params by remember { mutableStateOf(historyStorage.loadParams()) }
    var pendingCopy by remember { mutableStateOf<CopyRequest?>(null) }

    /** Remembers the current query once it proved useful: Enter/search key, or an actual copy or a star from the results. */
    fun recordQuery() {
        if (screen != Screen.SEARCH) return
        val updated = addToHistory(history, query)
        if (updated != history) {
            history = updated
            historyStorage.saveQueries(updated)
        }
    }

    fun updateHistory(updated: List<String>) {
        history = updated
        historyStorage.saveQueries(updated)
    }

    fun goBack() {
        when {
            screen == Screen.SEARCH || screen == Screen.SETTINGS -> screen = Screen.BROWSE
            categoryId != null -> categoryId = null
            platformId != null -> platformId = null
        }
    }

    SystemBackHandler(enabled = screen != Screen.BROWSE || platformId != null) { goBack() }

    LaunchedEffect(shortcuts) {
        shortcuts.collect { shortcut ->
            when (shortcut) {
                AppShortcut.FocusSearch -> {
                    screen = Screen.SEARCH
                    focusSearchTick++
                }
                AppShortcut.Escape -> when {
                    pendingCopy != null -> pendingCopy = null
                    screen == Screen.SEARCH && query.isNotEmpty() -> query = ""
                    else -> goBack()
                }
            }
        }
    }

    fun notify(message: StringResource, command: String) {
        scope.launch {
            val text = getString(message, command)
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text)
        }
    }

    fun copyText(text: String, danger: Boolean) {
        recordQuery()
        scope.launch { clipboard.setClipEntry(plainTextClipEntry(text)) }
        notify(if (danger) Res.string.copied_danger else Res.string.copied, text)
    }

    /** Commands with `<name>` parameters open the fill-in dialog first; the rest go straight to the clipboard. */
    fun requestCopy(text: String, danger: Boolean) {
        if (hasPlaceholders(text)) pendingCopy = CopyRequest(text, danger) else copyText(text, danger)
    }

    fun copy(entry: CommandEntry) = requestCopy(entry.command, entry.danger)

    fun copyExample(entry: CommandEntry, example: CommandExample) =
        requestCopy(example.command, example.danger)

    fun toggleStar(entry: CommandEntry) {
        recordQuery()
        val added = entry.id !in favorites
        favorites = toggleFavorite(favorites, entry.id)
        favoritesStorage.save(favorites)
        notify(if (added) Res.string.favorite_added else Res.string.favorite_removed, entry.command)
    }

    val favoritesCount = remember(commands, favorites) {
        commands?.count { it.id in favorites } ?: 0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TermBg)
            .systemBarsPadding()
            .imePadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(count = commands?.size)
            Rule()
            ModeSwitch(screen = screen, onScreen = { screen = it })
            Rule()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val currentPlatform = platformId
                val currentCategory = categoryId
                when {
                    loadError != null -> CenterNote(stringResource(Res.string.load_error, loadError))
                    commands == null -> CenterNote(stringResource(Res.string.loading))
                    screen == Screen.SETTINGS -> SettingsPane(settings = settings, onSettings = onSettings)
                    screen == Screen.SEARCH -> SearchPane(
                        commands = commands,
                        scenarios = scenarios,
                        query = query,
                        onQuery = { query = it },
                        filter = filter,
                        onFilter = { filter = it },
                        favoritesOnly = favoritesOnly,
                        onFavoritesOnly = { favoritesOnly = it },
                        favorites = favorites,
                        onToggleFavorite = ::toggleStar,
                        onCopy = ::copy,
                        onCopyCommand = ::requestCopy,
                        focusSearchTick = focusSearchTick,
                        onCopyExample = ::copyExample,
                        history = history,
                        onSubmit = ::recordQuery,
                        onRemoveHistory = { updateHistory(removeFromHistory(history, it)) },
                        onClearHistory = { updateHistory(emptyList()) },
                    )
                    currentPlatform == null -> PlatformPane(
                        commands = commands,
                        favoritesCount = favoritesCount,
                        onOpen = { platformId = it },
                        onOpenFavorites = {
                            favoritesOnly = true
                            screen = Screen.SEARCH
                        },
                        updater = updater,
                    )
                    currentCategory == null -> CategoryPane(
                        commands = commands,
                        platformId = currentPlatform,
                        onBack = { platformId = null },
                        onOpen = { categoryId = it },
                    )
                    else -> CommandPane(
                        commands = commands,
                        platformId = currentPlatform,
                        categoryId = currentCategory,
                        onBack = { categoryId = null },
                        favorites = favorites,
                        onToggleFavorite = ::toggleStar,
                        onCopy = ::copy,
                        onCopyExample = ::copyExample,
                    )
                }
            }
        }
        pendingCopy?.let { request ->
            ParamsDialog(
                request = request,
                remembered = params,
                onDismiss = { pendingCopy = null },
                onCopy = { text, values ->
                    pendingCopy = null
                    val updated = rememberParams(params, values)
                    if (updated != params) {
                        params = updated
                        historyStorage.saveParams(updated)
                    }
                    copyText(text, request.danger)
                },
            )
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp),
        ) { data ->
            Text(
                text = data.visuals.message,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TermPanel)
                    .border(1.dp, Amber)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                color = Amber,
                fontFamily = Mono,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
