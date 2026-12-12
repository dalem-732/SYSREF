package com.sysref.commands.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import java.util.Locale

@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back on desktop: Esc (AppShortcut.Escape) does the same job.
}

/** The JVM locale at startup, before ProvideAppLocale changed the default. */
private val startupLocale: Locale = Locale.getDefault()

actual fun systemLanguage(): String = startupLocale.language

private val LocalAppLocaleTag = staticCompositionLocalOf { startupLocale.toLanguageTag() }

@Composable
actual fun ProvideAppLocale(tag: String?, content: @Composable () -> Unit) {
    val locale = tag?.let { Locale.forLanguageTag(it) } ?: startupLocale
    // Compose resources and getString() read Locale.getDefault() on desktop.
    Locale.setDefault(locale)
    CompositionLocalProvider(LocalAppLocaleTag provides locale.toLanguageTag()) {
        key(locale.toLanguageTag()) { content() }
    }
}

@Composable
actual fun SystemBarsAppearance(dark: Boolean, background: Color) {
    // The desktop window keeps the system title bar.
}
