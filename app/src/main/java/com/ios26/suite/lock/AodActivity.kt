package com.ios26.suite.lock

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.ui.theme.IosTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

class AodActivity : FragmentActivity(), SensorEventListener {
    private var lastMag = 0f
    private var firstHit = 0L
    private var hits = 0
    private var woke = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.also { it.screenBrightness = 0.02f }
        LockCoordinator.uiStarted()
        setContent { IosTheme { AodUi(onWake = ::wake) } }

        lifecycleScope.launch { LockCoordinator.aodClose.collect { finish() } }
        val minutes = SuiteStore.settings.value.aodTimeoutMin
        if (minutes > 0) {
            lifecycleScope.launch {
                delay(minutes * 60_000L)
                LockCoordinator.aodTimedOut()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val sm = getSystemService(SensorManager::class.java)
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        getSystemService(SensorManager::class.java)?.unregisterListener(this)
        super.onPause()
    }

    /** Raise-to-wake heuristic: two sharp changes in acceleration magnitude within 700 ms. Untuned. */
    override fun onSensorChanged(e: SensorEvent) {
        val mag = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        val d = abs(mag - lastMag)
        lastMag = mag
        if (d < 1.8f) return
        val now = SystemClock.elapsedRealtime()
        if (now - firstHit > 700) {
            firstHit = now
            hits = 1
        } else if (++hits >= 2) {
            hits = 0
            wake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun wake() {
        if (woke) return
        woke = true
        LockCoordinator.wakeFromAod(this)
    }

    override fun onDestroy() {
        LockCoordinator.aodShowing = false
        LockCoordinator.uiStopped()
        super.onDestroy()
    }
}
