package com.sysref.commands.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import java.util.Locale

@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

/** The device locale from the system resources: our own Locale.setDefault never changes it. */
private fun deviceLocale(): Locale =
    Resources.getSystem().configuration.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()

actual fun systemLanguage(): String = deviceLocale().language

@Suppress("DEPRECATION")
@Composable
actual fun ProvideAppLocale(tag: String?, content: @Composable () -> Unit) {
    val locale = tag?.let { Locale.forLanguageTag(it) } ?: deviceLocale()
    // Compose resources and getString() read Locale.getDefault(); the configuration makes Android pick values-ru too.
    Locale.setDefault(locale)
    val context = LocalContext.current
    val configuration = Configuration(LocalConfiguration.current).apply { setLocale(locale) }
    context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    CompositionLocalProvider(LocalConfiguration provides configuration) {
        key(locale.toLanguageTag()) { content() }
    }
}

@Composable
actual fun SystemBarsAppearance(dark: Boolean, background: Color) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
