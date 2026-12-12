package com.ios26.suite.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import com.ios26.suite.R
import com.ios26.suite.core.BatteryInfo
import com.ios26.suite.core.Bus
import com.ios26.suite.core.WeatherClient
import com.ios26.suite.island.IslandModule
import com.ios26.suite.island.IslandState
import com.ios26.suite.island.IslandTransient
import com.ios26.suite.lock.LockCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class OverlayService : Service() {
    companion object {
        @Volatile var instance: OverlayService? = null
        private const val CHANNEL = "overlay"

        fun ensureRunning(ctx: Context) {
            try {
                ctx.startForegroundService(Intent(ctx, OverlayService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> LockCoordinator.onScreenOff(this@OverlayService)
                Intent.ACTION_SCREEN_ON -> LockCoordinator.onScreenOn(this@OverlayService)
                Intent.ACTION_POWER_CONNECTED -> IslandState.flash(IslandTransient(IslandModule.CHARGING), 3200)
                Intent.ACTION_BATTERY_CHANGED -> updateBattery(i)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "System overlays", NotificationManager.IMPORTANCE_MIN))
        val n: Notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("iOS 26 Suite is active")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)

        val f = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        registerReceiver(receiver, f)?.let { updateBattery(it) }

        if (SystemAccessibilityService.instance == null) OverlayManager.ensure(this, false)
        MediaSessionTracker.start(this)
        scope.launch {
            while (isActive) {
                WeatherClient.refresh(this@OverlayService)
                delay(30 * 60_000L)
            }
        }
    }

    private fun updateBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        Bus.battery.value = BatteryInfo(level * 100 / scale, charging)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        instance = null
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        OverlayManager.release(this)
        scope.cancel()
        super.onDestroy()
    }
}
