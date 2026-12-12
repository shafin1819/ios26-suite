package com.ios26.suite.lock

import android.app.Activity
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SuiteStore
import kotlinx.coroutines.flow.MutableSharedFlow

/** State machine tying screen on/off broadcasts to the AOD and lock screen activities. */
object LockCoordinator {
    @Volatile var locked = false
    @Volatile var aodShowing = false
    @Volatile var suppressAod = false
    @Volatile var lockAlive = false
    @Volatile var pendingAfterUnlock: PendingIntent? = null
    val aodClose = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var uiCount = 0

    fun uiStarted() {
        uiCount++
        Bus.lockUiActive.value = true
    }

    fun uiStopped() {
        uiCount = (uiCount - 1).coerceAtLeast(0)
        if (uiCount == 0) Bus.lockUiActive.value = false
    }

    fun onScreenOff(ctx: Context) {
        val s = SuiteStore.settings.value
        if (!s.lockEnabled) return
        if (aodShowing) {
            suppressAod = true
            aodShowing = false
            locked = true
            aodClose.tryEmit(Unit)
            return
        }
        locked = true
        if (s.aodEnabled && !suppressAod) startAod(ctx)
    }

    fun onScreenOn(ctx: Context) {
        val s = SuiteStore.settings.value
        if (!s.lockEnabled || !locked) return
        if (aodShowing) return
        suppressAod = false
        if (!lockAlive) startLock(ctx)
    }

    private fun startAod(ctx: Context) {
        aodShowing = true
        try {
            ctx.startActivity(
                Intent(ctx, AodActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            )
        } catch (_: Exception) {
            aodShowing = false
        }
    }

    fun startLock(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(ctx, LockScreenActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        } catch (_: Exception) {
        }
    }

    fun wakeFromAod(ctx: Context) {
        aodShowing = false
        startLock(ctx)
        aodClose.tryEmit(Unit)
    }

    fun aodTimedOut() {
        suppressAod = true
        aodShowing = false
        aodClose.tryEmit(Unit)
    }

    fun onUnlocked(activity: Activity) {
        locked = false
        aodShowing = false
        suppressAod = false
        val km = activity.getSystemService(KeyguardManager::class.java)
        km?.requestDismissKeyguard(activity, null)
        pendingAfterUnlock?.let {
            try {
                it.send()
            } catch (_: Exception) {
            }
        }
        pendingAfterUnlock = null
    }
}
