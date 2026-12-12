package com.ios26.suite.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.lock.DepthClock
import com.ios26.suite.lock.PasscodeKeypad
import com.ios26.suite.lock.PasscodeStore
import com.ios26.suite.lock.PinResult
import com.ios26.suite.lock.clockFonts
import com.ios26.suite.ui.components.ColorSwatchRow
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSegmented
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.IosToggleRow
import com.ios26.suite.ui.components.WallpaperImage
import com.ios26.suite.ui.theme.LocalPalette
import kotlin.math.roundToInt

private val clockColors = listOf(
    0xFFFFFFFF.toInt(), 0xFF9EC8FF.toInt(), 0xFFFFB3D1.toInt(), 0xFFFFE08A.toInt(),
    0xFFA6F0C6.toInt(), 0xFFFFA559.toInt(), 0xFFC8B6FF.toInt(), 0xFF111111.toInt(),
)

@Composable
fun LockSettingsScreen(onBack: () -> Unit, onSetPasscode: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    val s by SuiteStore.settings.collectAsState()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val pinSet = remember(tick) { PasscodeStore.isSet(ctx) }

    IosScaffold("Lock Screen & AOD", onBack) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(190.dp).clip(RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            WallpaperImage(blurAlpha = 0f)
            DepthClock(s, fontSize = 84.sp)
        }
        IosSection(header = "Lock screen", footer = "The suite's lock screen sits above the system keyguard. Set the system screen lock to None or Swipe so you are not asked twice.") {
            IosToggleRow("Use suite lock screen", s.lockEnabled) { SuiteStore.set(K.LOCK_ENABLED, it) }
            IosToggleRow("Fingerprint unlock", s.useBiometric) { SuiteStore.set(K.USE_BIOMETRIC, it) }
        }
        IosSection(header = "Passcode", footer = "Digits are stored only as a salted PBKDF2 hash. Changing the length applies to the next passcode you set.") {
            IosSegmented(listOf("4 digits", "6 digits"), if (s.passcodeLength == 6) 1 else 0, { SuiteStore.set(K.PASSCODE_LENGTH, if (it == 1) 6 else 4) })
            IosButtonRow(if (pinSet) "Change passcode" else "Set passcode") { onSetPasscode() }
            if (pinSet) IosButtonRow("Remove passcode", destructive = true) { PasscodeStore.clear(ctx); tick++ }
        }
        IosSection(header = "Always-On Display", footer = "Implemented as a dimmed black screen kept awake over the lock screen. Lift detection is a heuristic and untuned.") {
            IosToggleRow("Always-On Display", s.aodEnabled) { SuiteStore.set(K.AOD_ENABLED, it) }
            IosToggleRow("Show notification icons", s.aodNotifications) { SuiteStore.set(K.AOD_NOTIFICATIONS, it) }
            IosSliderRow(
                "Turn off after", s.aodTimeoutMin.toFloat(), 0f..60f,
                if (s.aodTimeoutMin == 0) "Never" else "${s.aodTimeoutMin} min",
            ) { SuiteStore.set(K.AOD_TIMEOUT_MIN, it.roundToInt()) }
        }
        IosSection(header = "Clock font") {
            clockFonts.forEach { (id, label) ->
                IosRow(label, trailing = { if (s.clockFont == id) Text("✓", color = pal.accent, fontSize = 18.sp) }, onClick = { SuiteStore.set(K.CLOCK_FONT, id) })
            }
            IosSliderRow("Thickness", s.clockWeight.toFloat(), 100f..900f, "${s.clockWeight}") { SuiteStore.set(K.CLOCK_WEIGHT, (it / 50f).roundToInt() * 50) }
        }
        IosSection(header = "Clock colour") {
            ColorSwatchRow(clockColors, s.clockColorStart) { SuiteStore.set(K.CLOCK_COLOR_START, it) }
            IosToggleRow("Gradient", s.clockGradient) { SuiteStore.set(K.CLOCK_GRADIENT, it) }
            if (s.clockGradient) ColorSwatchRow(clockColors, s.clockColorEnd) { SuiteStore.set(K.CLOCK_COLOR_END, it) }
            IosToggleRow("Depth effect", s.clockDepth, subtitle = "Layered shadow that shifts as you tilt the phone") { SuiteStore.set(K.CLOCK_DEPTH, it) }
        }
    }
}

@Composable
fun PasscodeSetupScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val s by SuiteStore.settings.collectAsState()
    var step by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        WallpaperImage(blurAlpha = 1f)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PasscodeKeypad(
                title = if (step == 0) "Enter a new passcode" else "Confirm passcode",
                subtitle = if (step == 0) "${s.passcodeLength} digits" else null,
                length = s.passcodeLength,
                onCancel = onDone,
                onComplete = { pin ->
                    if (step == 0) {
                        first = pin
                        step = 1
                        PinResult.Continue
                    } else if (pin == first) {
                        PasscodeStore.set(ctx, pin)
                        onDone()
                        PinResult.Accepted
                    } else {
                        step = 0
                        first = ""
                        PinResult.Rejected
                    }
                },
            )
        }
    }
}
