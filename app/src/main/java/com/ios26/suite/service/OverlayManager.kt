package com.ios26.suite.service

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import com.ios26.suite.island.DynamicIslandController
import com.ios26.suite.launcher.NavGestureController
import com.ios26.suite.panels.EdgeTriggerController

/** Owns every always-on overlay window. Prefers accessibility-overlay windows (they draw above the keyguard). */
object OverlayManager {
    private var ctx: Context? = null
    private var viaAccessibility = false
    private var island: DynamicIslandController? = null
    private var edge: EdgeTriggerController? = null
    private var nav: NavGestureController? = null
    private val main = Handler(Looper.getMainLooper())

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else main.post(block)
    }

    fun ensure(context: Context, accessibility: Boolean) = onMain {
        if (ctx != null && (viaAccessibility || !accessibility)) return@onMain
        if (!accessibility && !Settings.canDrawOverlays(context)) return@onMain
        teardown()
        ctx = context
        viaAccessibility = accessibility
        val type = if (accessibility) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        island = DynamicIslandController(context, type).also { it.start() }
        edge = EdgeTriggerController(context, type).also { it.start() }
        nav = NavGestureController(context, type).also { it.start() }
    }

    fun release(owner: Context) = onMain {
        if (ctx === owner) teardown()
    }

    private fun teardown() {
        island?.destroy(); island = null
        edge?.destroy(); edge = null
        nav?.destroy(); nav = null
        ctx = null
        viaAccessibility = false
    }
}
