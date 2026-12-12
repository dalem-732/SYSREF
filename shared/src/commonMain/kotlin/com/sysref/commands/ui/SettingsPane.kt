package com.sysref.commands.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysref.commands.AppLanguage
import com.sysref.commands.AppSettings
import com.sysref.commands.ThemeMode
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.language_en
import com.sysref.commands.resources.language_ru
import com.sysref.commands.resources.language_system
import com.sysref.commands.resources.settings_language
import com.sysref.commands.resources.settings_language_hint
import com.sysref.commands.resources.settings_theme
import com.sysref.commands.resources.settings_title
import com.sysref.commands.resources.theme_dark
import com.sysref.commands.resources.theme_light
import com.sysref.commands.resources.theme_system
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val ThemeMode.labelRes: StringResource
    get() = when (this) {
        ThemeMode.SYSTEM -> Res.string.theme_system
        ThemeMode.LIGHT -> Res.string.theme_light
        ThemeMode.DARK -> Res.string.theme_dark
    }

internal val AppLanguage.labelRes: StringResource
    get() = when (this) {
        AppLanguage.SYSTEM -> Res.string.language_system
        AppLanguage.RU -> Res.string.language_ru
        AppLanguage.EN -> Res.string.language_en
    }

/** Theme and language, as terminal-style radio rows: (•) selected, ( ) not. */
@Composable
internal fun SettingsPane(settings: AppSettings, onSettings: (AppSettings) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "title") { Hint(stringResource(Res.string.settings_title)) }
        item(key = "theme") {
            OptionGroup(
                title = stringResource(Res.string.settings_theme),
                options = ThemeMode.entries,
                selected = settings.theme,
                label = { stringResource(it.labelRes) },
                onSelect = { onSettings(settings.copy(theme = it)) },
            )
            Rule()
        }
        item(key = "language") {
            OptionGroup(
                title = stringResource(Res.string.settings_language),
                options = AppLanguage.entries,
                selected = settings.language,
                label = { stringResource(it.labelRes) },
                onSelect = { onSettings(settings.copy(language = it)) },
            )
            Hint(stringResource(Res.string.settings_language_hint))
            Rule()
        }
    }
}

@Composable
private fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = "> $title",
            color = Phosphor,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                val on = option == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(start = 30.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (on) "(•) " else "( ) ",
                        color = if (on) Amber else PhosphorDim,
                        fontFamily = Mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = label(option),
                        color = if (on) Amber else PhosphorSoft,
                        fontFamily = Mono,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}
