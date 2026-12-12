package com.ios26.suite.island

import android.content.Context
import android.view.Gravity
import android.view.WindowManager
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.service.ComposeOverlay
import com.ios26.suite.service.OverlayParams
import com.ios26.suite.ui.theme.IosTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class DynamicIslandController(private val ctx: Context, type: Int) {
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val scope = MainScope()
    private val density = ctx.resources.displayMetrics.density
    private val marginDp = 16f
    private val params = OverlayParams.small(type, 10, 10, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
    private val overlay = ComposeOverlay(ctx, wm, params) { IosTheme { DynamicIslandRoot() } }
    private var shrinkJob: Job? = null

    fun start() {
        val data = combine(Bus.call, Bus.timer, Bus.media) { c, t, m -> Triple(c, t, m) }
        val ui = combine(IslandState.transient, IslandState.userExpanded, IslandState.preview) { a, b, c -> Triple(a, b, c) }
        scope.launch {
            combine(SuiteStore.settings, data, ui) { s, d, u -> Triple(s, d, u) }.collect { (s, d, u) ->
                if (!s.islandEnabled) {
                    overlay.hide()
                    return@collect
                }
                val snap = IslandLogic.resolve(d.first, d.second, d.third, u.first, u.second, u.third)
                val screenWDp = ctx.resources.displayMetrics.widthPixels / density
                val (wDp, hDp) = IslandLogic.sizeDp(snap, s, screenWDp)
                val targetW = ((wDp + marginDp * 2) * density).roundToInt()
                val targetH = ((hDp + marginDp) * density).roundToInt()
                val shrinking = targetW < params.width || targetH < params.height
                params.x = (s.islandXDp * density).roundToInt()
                params.y = (s.islandYDp * density).roundToInt()
                shrinkJob?.cancel()
                if (!overlay.attached) {
                    params.width = targetW
                    params.height = targetH
                    overlay.show()
                } else if (shrinking) {
                    overlay.update()
                    shrinkJob = launch {
                        delay(430)
                        params.width = targetW
                        params.height = targetH
                        overlay.update()
                    }
                } else {
                    params.width = targetW
                    params.height = targetH
                    overlay.update()
                }
            }
        }
    }

    fun destroy() {
        scope.cancel()
        overlay.destroy()
    }
}
