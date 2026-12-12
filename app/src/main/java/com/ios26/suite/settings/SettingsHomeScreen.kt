package com.ios26.suite.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ios26.suite.ui.components.Glyph
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.theme.LocalPalette

@Composable
fun SettingsHomeScreen(onNavigate: (String) -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val missing = remember(tick) { missingPermissionCount(ctx) }

    IosScaffold("iOS Customizer", onBack = null) {
        IosSection(
            header = "Setup",
            footer = if (missing == 0) "Everything the suite needs is granted." else "$missing item(s) still need your attention.",
        ) {
            IosRow(
                "Permission Wizard", glyph = Glyph.CHECK, glyphBg = Color(0xFF34C759),
                trailing = { Text(if (missing == 0) "All set" else "$missing left", color = pal.uiSecondary, fontSize = 15.sp) },
                onClick = { onNavigate("perms") },
            )
        }
        IosSection(header = "Appearance") {
            IosRow("Theme & Wallpaper", glyph = Glyph.SUN, glyphBg = Color(0xFF0A84FF), onClick = { onNavigate("theme") })
            IosRow("Home Screen", glyph = Glyph.CELLULAR, glyphBg = Color(0xFF5E5CE6), onClick = { onNavigate("homescreen") })
        }
        IosSection(header = "System") {
            IosRow("Lock Screen & AOD", glyph = Glyph.LOCK, glyphBg = Color(0xFFFF453A), onClick = { onNavigate("lock") })
            IosRow("Dynamic Island", glyph = Glyph.PHONE, glyphBg = Color(0xFF1C1C1E), onClick = { onNavigate("island") })
            IosRow("Fingerprint", glyph = Glyph.BOLT, glyphBg = Color(0xFFFF9F0A), onClick = { onNavigate("fp") })
            IosRow("Gestures & Lock Controls", glyph = Glyph.CHEVRON_LEFT, glyphBg = Color(0xFF30B0C7), onClick = { onNavigate("gestures") })
        }
        IosSection(header = "Launcher") {
            IosButtonRow("Set as default home app") {
                try {
                    ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
            }
        }
    }
}
