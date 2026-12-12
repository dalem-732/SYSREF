package com.sysref.commands.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** System back gesture/button. Android wires it to BackHandler; desktop uses Esc instead. */
@Composable
expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Keyboard shortcuts delivered by the host window (desktop). */
enum class AppShortcut {
    /** Ctrl+F: open search and focus the query field. */
    FocusSearch,

    /** Esc: clear the query, or go one level back. */
    Escape,
}

/**
 * Applies the app language to everything below: Compose resources and texts.
 * [tag] is a language tag ("ru", "en"); null follows the device language.
 */
@Composable
expect fun ProvideAppLocale(tag: String?, content: @Composable () -> Unit)

/** The device language ("ru", "en", ...), not affected by [ProvideAppLocale]. */
expect fun systemLanguage(): String

/** Light or dark status and navigation bar icons to match the theme (Android); nothing on desktop. */
@Composable
expect fun SystemBarsAppearance(dark: Boolean, background: Color)
