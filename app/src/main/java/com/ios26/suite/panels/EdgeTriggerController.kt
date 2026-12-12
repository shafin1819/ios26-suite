package com.ios26.suite.panels

import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowManager
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SuiteStore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Top strip: swipe down from the right side opens Control Center, from the left/center opens Notification Center. */
class EdgeTriggerController(private val ctx: Context, private val type: Int) {
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val scope = MainScope()
    private val density = ctx.resources.displayMetrics.density
    private val screenW = ctx.resources.displayMetrics.widthPixels
    private val screenH = ctx.resources.displayMetrics.heightPixels

    private val cc = PanelHost(ctx, type, 30f) { st, close -> ControlCenterPanel(st, close) }
    private val nc = PanelHost(ctx, type, 30f) { st, close -> NotificationCenterPanel(st, close) }

    private val strip = View(ctx)
    private var stripAttached = false
    private val stripParams = com.ios26.suite.service.OverlayParams.small(
        type, WindowManager.LayoutParams.MATCH_PARENT, (26 * density).toInt(), Gravity.TOP
    )

    private var downX = 0f
    private var downY = 0f
    private var zoneCc = false
    private var active: PanelHost? = null
    private var vt: VelocityTracker? = null

    fun start() {
        strip.setOnTouchListener { _, e -> onTouch(e) }
        scope.launch {
            combine(
                SuiteStore.settings.map { it.edgeTriggers }.distinctUntilChanged(),
                Bus.lockUiActive,
            ) { enabled, locked -> enabled && !locked }
                .distinctUntilChanged()
                .collect { show -> if (show) attach() else detach() }
        }
    }

    private fun attach() {
        if (stripAttached) return
        try {
            wm.addView(strip, stripParams)
            stripAttached = true
        } catch (_: Exception) {
        }
    }

    private fun detach() {
        if (!stripAttached) return
        try {
            wm.removeViewImmediate(strip)
        } catch (_: Exception) {
        }
        stripAttached = false
    }

    private fun onTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                zoneCc = e.rawX > screenW * 0.55f
                active = null
                vt?.recycle()
                vt = VelocityTracker.obtain().also { it.addMovement(e) }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                vt?.addMovement(e)
                val dy = e.rawY - downY
                val sens = SuiteStore.settings.value.panelSensitivity.coerceIn(0.4f, 3f)
                if (active == null && dy > 8 * density && abs(e.rawX - downX) < dy * 1.5f) {
                    val target = if (zoneCc) cc else nc
                    (if (zoneCc) nc else cc).close()
                    target.begin()
                    active = target
                }
                active?.drag(dy * sens / (screenH * 0.45f))
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val p = active
                if (p != null) {
                    vt?.computeCurrentVelocity(1000)
                    val vy = vt?.yVelocity ?: 0f
                    p.release(p.state.progress.value > 0.33f || vy > 1200f)
                }
                vt?.recycle()
                vt = null
                active = null
                return true
            }
        }
        return false
    }

    fun destroy() {
        scope.cancel()
        detach()
        cc.destroy()
        nc.destroy()
    }
}
