package com.ios26.suite.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.launcher.AppRepository
import com.ios26.suite.launcher.LauncherModel
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSegmented
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.IosToggleRow
import com.ios26.suite.ui.components.fmt

private val gridPresets = listOf(4 to 6, 5 to 6, 4 to 5, 5 to 5)

@Composable
fun HomeLayoutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val s by SuiteStore.settings.collectAsState()
    val shapes = listOf("squircle", "circle", "rounded")
    IosScaffold("Home Screen", onBack) {
        IosSection(header = "Grid") {
            IosSegmented(
                gridPresets.map { "${it.first}×${it.second}" },
                gridPresets.indexOf(s.gridCols to s.gridRows).coerceAtLeast(0),
                { SuiteStore.set(K.GRID_COLS, gridPresets[it].first); SuiteStore.set(K.GRID_ROWS, gridPresets[it].second) },
            )
            IosSliderRow("Icon size", s.iconSizeDp, 44f..76f, "${s.iconSizeDp.fmt()} dp") { SuiteStore.set(K.ICON_SIZE, it) }
            IosToggleRow("Show labels", s.showLabels) { SuiteStore.set(K.SHOW_LABELS, it) }
        }
        IosSection(header = "Icons", footer = "Tinted icons use monochrome icon layers where the app ships them (Android 13+), otherwise a tinted grayscale fallback.") {
            IosSegmented(listOf("Squircle", "Circle", "Rounded"), shapes.indexOf(s.iconShape).coerceAtLeast(0), { SuiteStore.set(K.ICON_SHAPE, shapes[it]) })
            IosToggleRow("Tinted icons", s.tintedIcons) { SuiteStore.set(K.TINTED_ICONS, it) }
        }
        IosSection(header = "Launcher") {
            IosButtonRow("Set as default home app") {
                try {
                    ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
            }
            IosButtonRow("Reset home screen layout", destructive = true) {
                LauncherModel.reset()
                AppRepository.reload(ctx)
            }
        }
    }
}
