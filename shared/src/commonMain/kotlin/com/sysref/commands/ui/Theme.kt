package com.sysref.commands.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sysref.commands.ThemeMode
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.jetbrains_mono_bold
import com.sysref.commands.resources.jetbrains_mono_regular
import org.jetbrains.compose.resources.Font

/** Terminal colors. The names come from the original green-on-black look; the light palette keeps the roles. */
@Immutable
data class TermPalette(
    val dark: Boolean,
    val background: Color,
    val panel: Color,
    val phosphor: Color,
    val phosphorSoft: Color,
    val phosphorDim: Color,
    val phosphorMuted: Color,
    val amber: Color,
    /** Text on an amber background: selected keys, chips, search hits. */
    val onAmber: Color,
    val line: Color,
    val danger: Color,
    val param: Color,
)

/** The original look: phosphor green and amber on black. */
val DarkPalette = TermPalette(
    dark = true,
    background = Color(0xFF000000),
    panel = Color(0xFF071008),
    phosphor = Color(0xFF3CFF6E),
    phosphorSoft = Color(0xFFD7FFE0),
    phosphorDim = Color(0xFF1E7A38),
    phosphorMuted = Color(0xFF8FCB9C),
    amber = Color(0xFFFFB000),
    onAmber = Color(0xFF000000),
    line = Color(0xFF16331C),
    danger = Color(0xFFFF5C5C),
    param = Color(0xFF6FD3FF),
)

/** Paper terminal: dark green and brown-amber ink on an off-white background, readable in daylight. */
val LightPalette = TermPalette(
    dark = false,
    background = Color(0xFFF7F7F0),
    panel = Color(0xFFE8F0E6),
    phosphor = Color(0xFF0B6B2A),
    phosphorSoft = Color(0xFF1B2A1F),
    phosphorDim = Color(0xFF6A8C72),
    phosphorMuted = Color(0xFF3F5E47),
    amber = Color(0xFF9A5600),
    onAmber = Color(0xFFFFFFFF),
    line = Color(0xFFC5D6C8),
    danger = Color(0xFFC62828),
    param = Color(0xFF0A5FA0),
)

internal val LocalTermPalette = staticCompositionLocalOf { DarkPalette }

val TermBg: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.background
val TermPanel: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.panel
val Phosphor: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.phosphor
val PhosphorSoft: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.phosphorSoft
val PhosphorDim: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.phosphorDim
val PhosphorMuted: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.phosphorMuted
val Amber: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.amber
val OnAmber: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.onAmber
val Line: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.line
val Danger: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.danger

/** `<name>` parameters in commands. */
val Param: Color @Composable @ReadOnlyComposable get() = LocalTermPalette.current.param

val Mono: FontFamily
    @Composable get() {
        val regular = Font(Res.font.jetbrains_mono_regular, FontWeight.Normal)
        val bold = Font(Res.font.jetbrains_mono_bold, FontWeight.Bold)
        return remember(regular, bold) { FontFamily(regular, bold) }
    }

/** Dark or light for a theme setting; [ThemeMode.SYSTEM] follows the OS. */
@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

private fun schemeOf(palette: TermPalette): ColorScheme = if (palette.dark) {
    darkColorScheme(
        background = palette.background,
        surface = palette.background,
        primary = palette.phosphor,
        onPrimary = palette.onAmber,
        secondary = palette.amber,
        onSecondary = palette.onAmber,
        onBackground = palette.phosphor,
        onSurface = palette.phosphor,
    )
} else {
    lightColorScheme(
        background = palette.background,
        surface = palette.background,
        primary = palette.phosphor,
        onPrimary = palette.onAmber,
        secondary = palette.amber,
        onSecondary = palette.onAmber,
        onBackground = palette.phosphor,
        onSurface = palette.phosphor,
    )
}

@Composable
private fun typography(palette: TermPalette) = Typography(
    bodyLarge = TextStyle(fontFamily = Mono, fontSize = 16.sp, color = palette.phosphor),
    bodyMedium = TextStyle(fontFamily = Mono, fontSize = 14.sp, color = palette.phosphor),
    labelLarge = TextStyle(fontFamily = Mono, fontSize = 14.sp, color = palette.amber),
)

@Composable
fun SysRefTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    SystemBarsAppearance(dark = dark, background = palette.background)
    CompositionLocalProvider(LocalTermPalette provides palette) {
        MaterialTheme(colorScheme = schemeOf(palette), typography = typography(palette)) {
            CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides TextStyle(
                    fontFamily = Mono,
                    color = palette.phosphor,
                    fontSize = 14.sp,
                ),
            ) {
                content()
            }
        }
    }
}
