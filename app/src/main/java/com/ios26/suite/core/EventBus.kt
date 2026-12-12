package com.ios26.suite.core

import android.app.PendingIntent
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

data class MediaInfo(
    val pkg: String,
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val speed: Float,
    val stampElapsed: Long,
)

data class NotifItem(
    val key: String,
    val pkg: String,
    val appName: String,
    val title: String,
    val text: String,
    val whenMs: Long,
    val intent: PendingIntent?,
    val clearable: Boolean,
)

data class CallAction(val title: String, val intent: PendingIntent)

data class CallInfo(
    val caller: String,
    val incoming: Boolean,
    val startMs: Long,
    val actions: List<CallAction>,
)

data class BatteryInfo(val percent: Int, val charging: Boolean)

data class TimerInfo(val endAtMs: Long, val totalMs: Long)

data class WeatherInfo(val tempC: Int, val code: Int)

object Bus {
    val media = MutableStateFlow<MediaInfo?>(null)
    val notifications = MutableStateFlow<List<NotifItem>>(emptyList())
    val call = MutableStateFlow<CallInfo?>(null)
    val battery = MutableStateFlow(BatteryInfo(100, false))
    val timer = MutableStateFlow<TimerInfo?>(null)
    val weather = MutableStateFlow<WeatherInfo?>(null)
    val lockUiActive = MutableStateFlow(false)
    val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}
