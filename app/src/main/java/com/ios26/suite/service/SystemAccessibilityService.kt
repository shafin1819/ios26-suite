package com.ios26.suite.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import com.ios26.suite.launcher.RecentsStore
import kotlinx.coroutines.flow.MutableStateFlow

class SystemAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: SystemAccessibilityService? = null
        val foregroundPkg = MutableStateFlow<String?>(null)

        private fun act(a: Int): Boolean = instance?.performGlobalAction(a) ?: false
        fun lockScreen() = act(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
        fun back() = act(AccessibilityService.GLOBAL_ACTION_BACK)
        fun home() = act(AccessibilityService.GLOBAL_ACTION_HOME)
        fun recents() = act(AccessibilityService.GLOBAL_ACTION_RECENTS)

        fun captureForeground(cb: (String?, Bitmap?) -> Unit) {
            val svc = instance
            val pkg = foregroundPkg.value
            if (svc == null) {
                cb(pkg, null)
                return
            }
            svc.takeScreenshot(
                Display.DEFAULT_DISPLAY,
                svc.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                        val hb = screenshot.hardwareBuffer
                        val bmp: Bitmap? = try {
                            Bitmap.wrapHardwareBuffer(hb, screenshot.colorSpace)?.let { hw ->
                                val soft = hw.copy(Bitmap.Config.ARGB_8888, false)
                                hw.recycle()
                                Bitmap.createScaledBitmap(soft, soft.width / 3, soft.height / 3, true)
                            }
                        } catch (_: Exception) {
                            null
                        } finally {
                            hb.close()
                        }
                        cb(pkg, bmp)
                    }

                    override fun onFailure(errorCode: Int) {
                        cb(pkg, null)
                    }
                },
            )
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        OverlayManager.ensure(this, true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "android") return
        if (foregroundPkg.value != pkg) {
            foregroundPkg.value = pkg
            RecentsStore.note(pkg)
        }
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        OverlayManager.release(this)
        OverlayService.instance?.let { OverlayManager.ensure(it, false) }
        return super.onUnbind(intent)
    }
}
