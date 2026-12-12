package com.ios26.suite.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.WallpaperEngine
import com.ios26.suite.ui.components.ColorSwatchRow
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSegmented
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.fmt
import com.ios26.suite.ui.theme.LocalPalette

private val tintChoices = listOf(
    0xFF0A84FF.toInt(), 0xFF5E5CE6.toInt(), 0xFFBF5AF2.toInt(), 0xFFFF375F.toInt(),
    0xFFFF9F0A.toInt(), 0xFF30D158.toInt(), 0xFF64D2FF.toInt(), 0xFF8E8E93.toInt(),
)

@Composable
fun ThemeWallpaperScreen(onBack: () -> Unit, onPickWallpaper: () -> Unit) {
    val s by SuiteStore.settings.collectAsState()
    val pal = LocalPalette.current
    val themes = listOf("light", "dark", "tinted")
    IosScaffold("Theme & Wallpaper", onBack) {
        IosSection(header = "Appearance", footer = "Tinted uses your accent colour for glass, icons and controls (monochrome app icons are used where the app provides them).") {
            IosSegmented(listOf("Light", "Dark", "Tinted"), themes.indexOf(s.theme).coerceAtLeast(0), { SuiteStore.set(K.THEME, themes[it]) })
            if (s.theme == "tinted") ColorSwatchRow(tintChoices, s.tintColor) { SuiteStore.set(K.TINT_COLOR, it) }
        }
        IosSection(header = "Liquid glass") {
            IosSliderRow("Blur intensity", s.glassBlur, 0f..1f, "${(s.glassBlur * 100).toInt()}%") { SuiteStore.set(K.GLASS_BLUR, it) }
        }
        IosSection(header = "Wallpaper") {
            val rows = WallpaperEngine.builtinNames.indices.chunked(3)
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { idx ->
                            val bmp = remember(idx) { WallpaperEngine.renderBuiltin(idx, 120, 260).asImageBitmap() }
                            Box(
                                Modifier.weight(1f).aspectRatio(0.5f).clip(RoundedCornerShape(14.dp))
                                    .border(if (s.wallpaperIndex == idx) 3.dp else 0.dp, pal.accent, RoundedCornerShape(14.dp))
                                    .clickable { SuiteStore.set(K.WALLPAPER_INDEX, idx) },
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Image(bmp, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                                Text(WallpaperEngine.builtinNames[idx], color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp, modifier = Modifier.padding(6.dp))
                            }
                        }
                    }
                }
            }
            IosButtonRow(if (s.wallpaperIndex < 0) "Choose another photo…" else "Choose from Photos…") { onPickWallpaper() }
        }
    }
}
