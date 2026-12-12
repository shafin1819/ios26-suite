package com.ios26.suite.panels

import android.content.Context
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ios26.suite.service.ComposeOverlay
import com.ios26.suite.service.OverlayParams
import com.ios26.suite.ui.theme.IosTheme
import com.ios26.suite.ui.theme.LocalBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class PanelState {
    val progress = MutableStateFlow(0f)
    val dragging = MutableStateFlow(false)
}

@Composable
fun panelProgress(state: PanelState): State<Float> {
    val target by state.progress.collectAsState()
    val dragging by state.dragging.collectAsState()
    return animateFloatAsState(
        targetValue = target,
        animationSpec = if (dragging) snap() else spring(dampingRatio = 0.76f, stiffness = 330f),
        label = "panelProgress",
    )
}

class PanelHost(
    ctx: Context,
    type: Int,
    blurDp: Float,
    content: @Composable (PanelState, () -> Unit) -> Unit,
) {
    val state = PanelState()
    private val scope = MainScope()
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val params = OverlayParams.panel(type, (blurDp * ctx.resources.displayMetrics.density).roundToInt())
    private var hideJob: Job? = null
    private val overlay = ComposeOverlay(ctx, wm, params, onBack = { close() }) {
        IosTheme {
            CompositionLocalProvider(LocalBackdrop provides null) {
                content(state) { close() }
            }
        }
    }

    val isShown: Boolean get() = overlay.attached && state.progress.value > 0f

    fun begin() {
        hideJob?.cancel()
        state.dragging.value = true
        state.progress.value = 0f
        overlay.show()
    }

    fun drag(p: Float) {
        state.progress.value = p.coerceIn(0f, 1.04f)
    }

    fun release(open: Boolean) {
        state.dragging.value = false
        state.progress.value = if (open) 1f else 0f
        if (!open) scheduleHide()
    }

    fun open() {
        hideJob?.cancel()
        if (!overlay.attached) {
            state.dragging.value = false
            state.progress.value = 0f
            overlay.show()
        }
        scope.launch {
            delay(40)
            state.dragging.value = false
            state.progress.value = 1f
        }
    }

    fun close() {
        state.dragging.value = false
        state.progress.value = 0f
        scheduleHide()
    }

    private fun scheduleHide() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(460)
            if (state.progress.value == 0f && !state.dragging.value) overlay.hide()
        }
    }

    fun destroy() {
        scope.cancel()
        overlay.destroy()
    }
}
