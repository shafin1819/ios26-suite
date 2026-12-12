package com.ios26.suite.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.lock.FingerprintIcon
import com.ios26.suite.lock.FpState
import com.ios26.suite.lock.fingerprintVariants
import com.ios26.suite.ui.components.IosButtonRow
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSegmented
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.IosToggleRow
import com.ios26.suite.ui.components.WallpaperImage
import com.ios26.suite.ui.components.fmt

@Composable
fun FingerprintCalibratorScreen(onBack: () -> Unit) {
    val s by SuiteStore.settings.collectAsState()
    var demo by remember { mutableStateOf(FpState.Idle) }
    IosScaffold("Fingerprint", onBack) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(360.dp).clip(RoundedCornerShape(24.dp))
        ) {
            WallpaperImage(blurAlpha = 0.6f)
            FingerprintIcon(
                variant = s.fpVariant, state = demo, sizeDp = s.fpSizeDp,
                onClick = { demo = FpState.Scanning },
                modifier = Modifier.offset(x = maxWidth * s.fpX - s.fpSizeDp.dp, y = maxHeight * s.fpY - s.fpSizeDp.dp),
            )
        }
        IosSection(header = "Animation variant", footer = "The system BiometricPrompt still performs the actual authentication; this icon animates around it.") {
            IosSegmented(
                fingerprintVariants.map { it.second.substringBefore(' ') },
                fingerprintVariants.indexOfFirst { it.first == s.fpVariant }.coerceAtLeast(0),
                { SuiteStore.set(K.FP_VARIANT, fingerprintVariants[it].first) },
            )
        }
        IosSection(header = "Position and size") {
            IosToggleRow("Fingerprint unlock", s.useBiometric) { SuiteStore.set(K.USE_BIOMETRIC, it) }
            IosSliderRow("Size", s.fpSizeDp, 40f..120f, "${s.fpSizeDp.fmt()} dp") { SuiteStore.set(K.FP_SIZE, it) }
            IosSliderRow("Horizontal", s.fpX, 0.1f..0.9f, "${(s.fpX * 100).toInt()}%") { SuiteStore.set(K.FP_X, it) }
            IosSliderRow("Vertical", s.fpY, 0.4f..0.97f, "${(s.fpY * 100).toInt()}%") { SuiteStore.set(K.FP_Y, it) }
        }
        IosSection(header = "Test animation") {
            IosButtonRow("Scanning") { demo = FpState.Scanning }
            IosButtonRow("Success") { demo = FpState.Success }
            IosButtonRow("Failed") { demo = FpState.Fail }
            IosButtonRow("Idle") { demo = FpState.Idle }
        }
    }
}
