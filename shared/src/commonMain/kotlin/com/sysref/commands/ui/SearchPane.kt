package com.sysref.commands.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysref.commands.CommandEntry
import com.sysref.commands.CommandExample
import com.sysref.commands.SearchFilter
import com.sysref.commands.CommandSearchIndex
import com.sysref.commands.DiagnosticOsFilter
import com.sysref.commands.DiagnosticScenario
import com.sysref.commands.ScenarioSearchIndex
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.chip_favorites
import com.sysref.commands.resources.chip_favorites_description
import com.sysref.commands.resources.favorites_count
import com.sysref.commands.resources.favorites_empty
import com.sysref.commands.resources.favorites_no_matches
import com.sysref.commands.resources.favorites_none_for_platform
import com.sysref.commands.resources.history_clear
import com.sysref.commands.resources.history_footer
import com.sysref.commands.resources.history_remove
import com.sysref.commands.resources.history_title
import com.sysref.commands.resources.matches_count
import com.sysref.commands.resources.no_matches
import com.sysref.commands.resources.query_placeholder
import com.sysref.commands.resources.search_intro
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchPane(
    commands: List<CommandEntry>,
    scenarios: List<DiagnosticScenario> = emptyList(),
    query: String,
    onQuery: (String) -> Unit,
    filter: SearchFilter,
    onFilter: (SearchFilter) -> Unit,
    favoritesOnly: Boolean,
    onFavoritesOnly: (Boolean) -> Unit,
    favorites: Set<String>,
    onToggleFavorite: (CommandEntry) -> Unit,
    onCopy: (CommandEntry) -> Unit,
    onCopyCommand: (String, Boolean) -> Unit = { _, _ -> },
    focusSearchTick: Int = 0,
    onCopyExample: (CommandEntry, CommandExample) -> Unit = { _, _ -> },
    history: List<String> = emptyList(),
    onSubmit: () -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val trimmed = query.trim()
    val commandIndex = remember(commands) { CommandSearchIndex(commands) }
    val scenarioIndex = remember(scenarios) { ScenarioSearchIndex(scenarios) }
    var diagOsFilter by remember(filter) { mutableStateOf(DiagnosticOsFilter.fromSearchFilter(filter)) }
    val scenarioMatches = remember(scenarioIndex, trimmed, favoritesOnly) {
        if (favoritesOnly || trimmed.isEmpty()) emptyList()
        else scenarioIndex.search(trimmed, DiagnosticOsFilter.ALL, limit = 8)
    }
    val results = remember(commandIndex, trimmed, filter, favorites, favoritesOnly) {
        commandIndex.search(trimmed, filter, favorites, favoritesOnly)
    }
    LaunchedEffect(Unit) {
        if (query.isEmpty() && !favoritesOnly) runCatching { focus.requestFocus() }
    }
    LaunchedEffect(focusSearchTick) {
        if (focusSearchTick > 0) runCatching { focus.requestFocus() }
    }
    Column(Modifier.fillMaxSize()) {
        PromptField(query = query, onQuery = onQuery, focusRequester = focus, onSubmit = onSubmit)
        FilterRow(
            selected = filter,
            onSelect = onFilter,
            favoritesOnly = favoritesOnly,
            onFavoritesOnly = onFavoritesOnly,
        )
        Rule()
        val blank = trimmed.isEmpty()
        when {
            favoritesOnly && favorites.isEmpty() ->
                CenterNote(stringResource(Res.string.favorites_empty))
            !favoritesOnly && blank && history.isNotEmpty() ->
                HistoryList(history = history, onPick = onQuery, onRemove = onRemoveHistory, onClear = onClearHistory)
            !favoritesOnly && blank ->
                CenterNote(stringResource(Res.string.search_intro))
            results.isEmpty() && favoritesOnly && blank ->
                CenterNote(stringResource(Res.string.favorites_none_for_platform))
            results.isEmpty() && favoritesOnly ->
                CenterNote(stringResource(Res.string.favorites_no_matches))
            results.isEmpty() && scenarioMatches.isEmpty() -> CenterNote(stringResource(Res.string.no_matches))
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (scenarioMatches.isNotEmpty()) {
                    item(key = "diagnostics-section") {
                        DiagnosticSection(
                            matches = scenarioMatches,
                            osFilter = diagOsFilter,
                            onOsFilter = { diagOsFilter = it },
                            onCopyCommand = onCopyCommand,
                            onSearchCommand = { cmdQuery ->
                                onFilter(SearchFilter.ALL)
                                onQuery(cmdQuery)
                            },
                        )
                        Rule()
                    }
                }
                if (results.isNotEmpty()) {
                    item {
                        Hint(
                            if (favoritesOnly && blank) {
                                pluralStringResource(Res.plurals.favorites_count, results.size, results.size)
                            } else {
                                pluralStringResource(Res.plurals.matches_count, results.size, results.size)
                            },
                        )
                    }
                }
                items(results, key = { it.id }) { entry ->
                    CommandBlock(
                        entry = entry,
                        query = trimmed,
                        onCopy = onCopy,
                        favorite = entry.id in favorites,
                        onToggleFavorite = { onToggleFavorite(entry) },
                        onCopyExample = onCopyExample,
                    )
                    Rule()
                }
            }
        }
    }
}

@Composable
private fun PromptField(
    query: String,
    onQuery: (String) -> Unit,
    focusRequester: FocusRequester,
    onSubmit: () -> Unit,
) {
    val state = rememberTextFieldState(query)
    val currentOnQuery by rememberUpdatedState(onQuery)
    val currentQuery by rememberUpdatedState(query)
    // Values we reported through onQuery that the hoisted `query` has not caught up with yet.
    // They are not external changes, so the field must not be reset to them.
    val pending = remember { ArrayDeque<String>() }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (pending.lastOrNull() != text && !(pending.isEmpty() && text == currentQuery)) {
                pending.addLast(text)
                currentOnQuery(text)
            }
        }
    }
    LaunchedEffect(query) {
        val index = pending.indexOf(query)
        if (index >= 0) {
            repeat(index + 1) { pending.removeFirst() }
        } else {
            // Changed from outside (e.g. Back clears the query): push it into the field.
            pending.clear()
            if (state.text.toString() != query) state.setTextAndPlaceCursorAtEnd(query)
        }
    }

    BasicTextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        textStyle = TextStyle(
            color = Phosphor,
            fontFamily = Mono,
            fontSize = 16.sp,
        ),
        cursorBrush = SolidColor(Amber),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Search,
            autoCorrectEnabled = false,
        ),
        onKeyboardAction = { performDefault ->
            onSubmit()
            performDefault()
        },
        decorator = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("> ", color = Amber, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Box(Modifier.weight(1f)) {
                    if (state.text.isEmpty()) {
                        Text(stringResource(Res.string.query_placeholder), color = PhosphorDim, fontFamily = Mono, fontSize = 16.sp)
                    }
                    inner()
                }
            }
        },
    )
}

/** Recent queries under an empty search field: tap to search again, × to forget one. */
@Composable
private fun HistoryList(
    history: List<String>,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Hint(stringResource(Res.string.history_title)) }
        items(history, key = { it }) { query ->
            val removeDescription = stringResource(Res.string.history_remove, query)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "↺ $query",
                    color = Phosphor,
                    fontFamily = Mono,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPick(query) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onRemove(query) }
                        .semantics { contentDescription = removeDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = PhosphorDim, fontFamily = Mono, fontSize = 18.sp)
                }
            }
        }
        item {
            Text(
                text = stringResource(Res.string.history_clear),
                color = Amber,
                fontFamily = Mono,
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable(onClick = onClear)
                    .padding(vertical = 6.dp),
            )
            Hint(stringResource(Res.string.history_footer))
        }
    }
}

@Composable
private fun FilterRow(
    selected: SearchFilter,
    onSelect: (SearchFilter) -> Unit,
    favoritesOnly: Boolean,
    onFavoritesOnly: (Boolean) -> Unit,
) {
    val favoritesDescription = stringResource(Res.string.chip_favorites_description)
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.chip_favorites),
            color = if (favoritesOnly) OnAmber else Amber,
            fontFamily = Mono,
            fontSize = 12.sp,
            modifier = Modifier
                .background(if (favoritesOnly) Amber else Color.Transparent)
                .border(1.dp, Amber)
                .toggleable(value = favoritesOnly, role = Role.Checkbox, onValueChange = onFavoritesOnly)
                .semantics { contentDescription = favoritesDescription }
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
        SearchFilter.entries.forEach { chip ->
            val on = chip == selected
            Text(
                text = chip.labelRes?.let { stringResource(it) } ?: chip.label,
                color = if (on) OnAmber else PhosphorMuted,
                fontFamily = Mono,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(if (on) Amber else Color.Transparent)
                    .border(1.dp, if (on) Amber else PhosphorDim)
                    .clickable { onSelect(chip) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
