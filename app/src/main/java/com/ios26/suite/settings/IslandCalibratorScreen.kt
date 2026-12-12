package com.ios26.suite.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.island.IslandModule
import com.ios26.suite.island.IslandState
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.IosToggleRow
import com.ios26.suite.ui.components.fmt

@Composable
fun IslandCalibratorScreen(onBack: () -> Unit) {
    val s by SuiteStore.settings.collectAsState()
    IosScaffold("Dynamic Island", onBack) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(96.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2B3A67), Color(0xFF0B1020)))),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier.offset(x = s.islandXDp.dp, y = s.islandYDp.dp)
                    .size(s.islandWidthDp.dp, s.islandHeightDp.dp)
                    .clip(RoundedCornerShape(s.islandRadiusDp.dp))
                    .background(Color.Black)
            )
        }
        IosSection(
            header = "Island",
            footer = "The real island on your screen moves while you drag these sliders. Defaults are generic starting values, not measured for your camera cutout.",
        ) {
            IosToggleRow("Always-active island", s.islandEnabled) { SuiteStore.set(K.ISLAND_ENABLED, it) }
        }
        IosSection(header = "Calibration") {
            IosSliderRow("X offset", s.islandXDp, -160f..160f, "${s.islandXDp.fmt(1)} dp") { SuiteStore.set(K.ISLAND_X, it) }
            IosSliderRow("Y offset", s.islandYDp, -20f..80f, "${s.islandYDp.fmt(1)} dp") { SuiteStore.set(K.ISLAND_Y, it) }
            IosSliderRow("Width", s.islandWidthDp, 40f..240f, "${s.islandWidthDp.fmt(1)} dp") { SuiteStore.set(K.ISLAND_W, it) }
            IosSliderRow("Height", s.islandHeightDp, 16f..80f, "${s.islandHeightDp.fmt(1)} dp") { SuiteStore.set(K.ISLAND_H, it) }
            IosSliderRow("Corner radius", s.islandRadiusDp, 0f..50f, "${s.islandRadiusDp.fmt(1)} dp") { SuiteStore.set(K.ISLAND_R, it) }
            IosButtonRow("Reset calibration", destructive = true) { SuiteStore.resetIsland() }
        }
        IosSection(header = "Preview modules", footer = "Shows each module on the live island for a few seconds, using sample data.") {
            IosButtonRow("Music with waveform and seek") { IslandState.showPreview(IslandModule.MEDIA) }
            IosButtonRow("Ongoing call") { IslandState.showPreview(IslandModule.CALL) }
            IosButtonRow("Timer countdown") { IslandState.showPreview(IslandModule.TIMER) }
            IosButtonRow("Charging animation") { IslandState.showPreview(IslandModule.CHARGING) }
            IosButtonRow("Notification popup") { IslandState.showPreview(IslandModule.NOTIFICATION) }
        }
    }
}
