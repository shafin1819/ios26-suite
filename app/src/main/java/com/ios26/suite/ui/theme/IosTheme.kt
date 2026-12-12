package com.ios26.suite.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ios26.suite.core.Backdrop
import com.ios26.suite.core.BackdropProvider
import com.ios26.suite.core.SuiteSettings
import com.ios26.suite.core.SuiteStore

@Immutable
data class IosPalette(
    val isDark: Boolean,
    val tinted: Boolean,
    val tint: Color,
    val glassTint: Color,
    val label: Color,
    val secondary: Color,
    val accent: Color,
    val scrim: Color,
    val groupedBg: Color,
    val cell: Color,
    val separator: Color,
    val uiLabel: Color,
    val uiSecondary: Color,
)

fun paletteFor(s: SuiteSettings): IosPalette {
    val tint = Color(s.tintColor)
    return when (s.theme) {
        "light" -> IosPalette(
            isDark = false, tinted = false, tint = tint,
            glassTint = Color(0x40FFFFFF), label = Color.White, secondary = Color(0xCCFFFFFF),
            accent = Color(0xFF007AFF), scrim = Color(0x10FFFFFF),
            groupedBg = Color(0xFFF2F2F7), cell = Color.White, separator = Color(0x33000000),
            uiLabel = Color.Black, uiSecondary = Color(0x993C3C43),
        )
        "tinted" -> IosPalette(
            isDark = true, tinted = true, tint = tint,
            glassTint = tint.copy(alpha = 0.34f), label = Color.White, secondary = Color(0xB3FFFFFF),
            accent = tint, scrim = Color(0x33000000),
            groupedBg = Color(0xFF000000), cell = Color(0xFF1C1C1E), separator = Color(0x33FFFFFF),
            uiLabel = Color.White, uiSecondary = Color(0x99EBEBF5),
        )
        else -> IosPalette(
            isDark = true, tinted = false, tint = tint,
            glassTint = Color(0x402A2A2E), label = Color.White, secondary = Color(0xB3FFFFFF),
            accent = Color(0xFF0A84FF), scrim = Color(0x40000000),
            groupedBg = Color(0xFF000000), cell = Color(0xFF1C1C1E), separator = Color(0x33FFFFFF),
            uiLabel = Color.White, uiSecondary = Color(0x99EBEBF5),
        )
    }
}

val LocalPalette = staticCompositionLocalOf { paletteFor(SuiteSettings()) }
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalSuiteSettings = staticCompositionLocalOf { SuiteSettings() }

@Composable
fun IosTheme(content: @Composable () -> Unit) {
    val s by SuiteStore.settings.collectAsState()
    val backdrop by BackdropProvider.backdrop.collectAsState()
    val pal = remember(s.theme, s.tintColor) { paletteFor(s) }
    val scheme = if (pal.isDark) darkColorScheme(primary = pal.accent) else lightColorScheme(primary = pal.accent)
    CompositionLocalProvider(
        LocalPalette provides pal,
        LocalBackdrop provides backdrop,
        LocalSuiteSettings provides s,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
