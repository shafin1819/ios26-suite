package com.ios26.suite.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowManager
import com.ios26.suite.core.Bus
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.panels.PanelHost
import com.ios26.suite.service.OverlayParams
import com.ios26.suite.service.SystemAccessibilityService
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs

private class PillView(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6FFFFFF.toInt() }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x40000000
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
    }

    override fun onDraw(canvas: Canvas) {
        val w = 134 * d
        val h = 5 * d
        val l = (width - w) / 2f
        val t = height - h - 8 * d
        val r = RectF(l, t, l + w, t + h)
        canvas.drawRoundRect(r, h / 2, h / 2, rim)
        canvas.drawRoundRect(r, h / 2, h / 2, fill)
    }
}

/** Bottom home-indicator pill (swipe up = Home, swipe up and hold = Recents) plus left/right edge-swipe Back. */
class NavGestureController(private val ctx: Context, private val type: Int) {
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val scope = MainScope()
    private val density = ctx.resources.displayMetrics.density
    private val screenH = ctx.resources.displayMetrics.heightPixels
    private val handler = Handler(Looper.getMainLooper())
    private val recents = PanelHost(ctx, type, 40f) { st, close -> RecentsPanel(st, close) }

    private val pill = PillView(ctx)
    private val left = View(ctx)
    private val right = View(ctx)
    private var attached = false

    private val pillParams = OverlayParams.small(type, WindowManager.LayoutParams.MATCH_PARENT, (30 * density).toInt(), Gravity.BOTTOM)
    private val leftParams = OverlayParams.small(type, (18 * density).toInt(), (screenH * 0.55f).toInt(), Gravity.START or Gravity.CENTER_VERTICAL)
    private val rightParams = OverlayParams.small(type, (18 * density).toInt(), (screenH * 0.55f).toInt(), Gravity.END or Gravity.CENTER_VERTICAL)

    private var startY = 0f
    private var anchorY = 0f
    private var dragging = false
    private var triggered = false
    private var holdArmed = false
    private var vt: VelocityTracker? = null
    private val holdRunnable = Runnable {
        if (dragging && !triggered) {
            triggered = true
            Haptics.click()
            openRecents()
        }
    }

    fun start() {
        pill.setOnTouchListener { _, e -> onPillTouch(e) }
        left.setOnTouchListener(edgeListener())
        right.setOnTouchListener(edgeListener())
        scope.launch {
            combine(SuiteStore.settings.map { it.navGestures }.distinctUntilChanged(), Bus.lockUiActive) { on, locked -> on && !locked }
                .distinctUntilChanged()
                .collect { show -> if (show) attach() else detach() }
        }
    }

    private fun attach() {
        if (attached) return
        try {
            wm.addView(left, leftParams)
            wm.addView(right, rightParams)
            wm.addView(pill, pillParams)
            attached = true
        } catch (_: Exception) {
            detach()
        }
    }

    private fun detach() {
        for (v in listOf(left, right, pill)) {
            try {
                if (v.isAttachedToWindow) wm.removeViewImmediate(v)
            } catch (_: Exception) {
            }
        }
        attached = false
    }

    private fun openRecents() {
        SystemAccessibilityService.captureForeground { pkg, bmp ->
            if (pkg != null && bmp != null) RecentsStore.putShot(pkg, bmp)
            if (pkg != null) RecentsStore.note(pkg)
            recents.open()
        }
    }

    private fun onPillTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startY = e.rawY
                anchorY = e.rawY
                dragging = true
                triggered = false
                holdArmed = false
                vt?.recycle()
                vt = VelocityTracker.obtain().also { it.addMovement(e) }
            }
            MotionEvent.ACTION_MOVE -> {
                vt?.addMovement(e)
                val dy = startY - e.rawY
                pill.translationY = -(dy.coerceIn(0f, 48 * density)) * 0.4f
                if (dy > 110 * density && !triggered) {
                    if (!holdArmed || abs(e.rawY - anchorY) > 22 * density) {
                        holdArmed = true
                        anchorY = e.rawY
                        handler.removeCallbacks(holdRunnable)
                        handler.postDelayed(holdRunnable, 340)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(holdRunnable)
                pill.animate().translationY(0f).setDuration(180).start()
                val dy = startY - e.rawY
                vt?.computeCurrentVelocity(1000)
                val vy = vt?.yVelocity ?: 0f
                if (!triggered && e.actionMasked == MotionEvent.ACTION_UP && (dy > 56 * density || vy < -900f)) {
                    SystemAccessibilityService.home()
                }
                dragging = false
                vt?.recycle()
                vt = null
            }
        }
        return true
    }

    private fun edgeListener(): View.OnTouchListener {
        var x0 = 0f
        var y0 = 0f
        var fired = false
        return View.OnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x0 = e.rawX
                    y0 = e.rawY
                    fired = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(e.rawX - x0)
                    if (!fired && dx > 70 * density && abs(e.rawY - y0) < dx * 0.9f) {
                        fired = true
                        Haptics.tick()
                    }
                }
                MotionEvent.ACTION_UP -> if (fired) SystemAccessibilityService.back()
            }
            true
        }
    }

    fun destroy() {
        scope.cancel()
        handler.removeCallbacks(holdRunnable)
        detach()
        recents.destroy()
    }
}
