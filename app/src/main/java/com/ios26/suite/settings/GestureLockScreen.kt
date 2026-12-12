package com.ios26.suite.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ios26.suite.core.K
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.ui.components.IosScaffold
import com.ios26.suite.ui.components.IosSection
import com.ios26.suite.ui.components.IosSegmented
import com.ios26.suite.ui.components.IosSliderRow
import com.ios26.suite.ui.components.IosToggleRow
import com.ios26.suite.ui.components.fmt

@Composable
fun GestureLockScreen(onBack: () -> Unit) {
    val s by SuiteStore.settings.collectAsState()
    IosScaffold("Gestures & Lock", onBack) {
        IosSection(
            header = "Swipe up to lock",
            footer = "\"Empty space\" locks when the swipe starts on a blank spot of the home screen. \"Zone\" locks from a strip above the dock, even over icons. Needs the Accessibility service or Device Admin.",
        ) {
            IosToggleRow("Swipe up to lock", s.swipeUpLock) { SuiteStore.set(K.SWIPE_UP_LOCK, it) }
            IosSegmented(listOf("Empty space", "Zone above dock"), if (s.lockZoneMode == "zone") 1 else 0, { SuiteStore.set(K.LOCK_ZONE_MODE, if (it == 1) "zone" else "empty") })
            if (s.lockZoneMode == "zone") {
                IosSliderRow("Zone height", s.lockZoneHeightDp, 60f..240f, "${s.lockZoneHeightDp.fmt()} dp") { SuiteStore.set(K.LOCK_ZONE_HEIGHT, it) }
            }
        }
        IosSection(
            header = "Control Center and Notification Center",
            footer = "Swipe down from the top-right for Control Center, from the top-left or centre for Notification Center.",
        ) {
            IosToggleRow("Top-edge swipe triggers", s.edgeTriggers) { SuiteStore.set(K.EDGE_TRIGGERS, it) }
            IosSliderRow("Sensitivity", s.panelSensitivity, 0.5f..2.5f, "${s.panelSensitivity.fmt(1)}×") { SuiteStore.set(K.PANEL_SENSITIVITY, it) }
        }
        IosSection(
            header = "Navigation gestures",
            footer = "Draws the home indicator and edge-swipe Back above other apps. Use the system's gesture navigation with its own gesture line hidden to avoid doubles.",
        ) {
            IosToggleRow("Home indicator and edge Back", s.navGestures) { SuiteStore.set(K.NAV_GESTURES, it) }
        }
    }
}
