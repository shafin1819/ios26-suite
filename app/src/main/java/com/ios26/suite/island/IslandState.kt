package com.ios26.suite.island

import android.os.SystemClock
import com.ios26.suite.core.CallInfo
import com.ios26.suite.core.MediaInfo
import com.ios26.suite.core.NotifItem
import com.ios26.suite.core.SuiteSettings
import com.ios26.suite.core.TimerInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.min

enum class IslandModule { NONE, CALL, TIMER, MEDIA, CHARGING, NOTIFICATION }

data class IslandSnapshot(val module: IslandModule, val expanded: Boolean)

data class IslandTransient(val module: IslandModule, val notif: NotifItem? = null)

object IslandState {
    private val scope = MainScope()
    val transient = MutableStateFlow<IslandTransient?>(null)
    val userExpanded = MutableStateFlow(false)
    val preview = MutableStateFlow<IslandModule?>(null)
    private var transientJob: Job? = null
    private var previewJob: Job? = null

    fun flash(t: IslandTransient, ms: Long) {
        transientJob?.cancel()
        transient.value = t
        transientJob = scope.launch {
            delay(ms)
            transient.value = null
        }
    }

    fun dismissTransient() {
        transientJob?.cancel()
        transient.value = null
    }

    fun showPreview(m: IslandModule, ms: Long = 5000) {
        previewJob?.cancel()
        preview.value = m
        previewJob = scope.launch {
            delay(ms)
            preview.value = null
        }
    }

    fun clearPreview() {
        previewJob?.cancel()
        preview.value = null
    }
}

object IslandLogic {
    fun resolve(
        call: CallInfo?,
        timer: TimerInfo?,
        media: MediaInfo?,
        transient: IslandTransient?,
        userExpanded: Boolean,
        preview: IslandModule?,
    ): IslandSnapshot {
        if (preview != null && preview != IslandModule.NONE) return IslandSnapshot(preview, true)
        if (transient != null) return IslandSnapshot(transient.module, true)
        val module = when {
            call != null -> IslandModule.CALL
            timer != null -> IslandModule.TIMER
            media != null && media.isPlaying -> IslandModule.MEDIA
            else -> IslandModule.NONE
        }
        if (module == IslandModule.NONE) {
            return if (userExpanded && media != null) IslandSnapshot(IslandModule.MEDIA, true)
            else IslandSnapshot(IslandModule.NONE, false)
        }
        return IslandSnapshot(module, userExpanded)
    }

    fun sizeDp(snap: IslandSnapshot, s: SuiteSettings, screenWidthDp: Float): Pair<Float, Float> {
        val maxW = min(screenWidthDp - 24f, 372f)
        if (!snap.expanded) {
            val w = if (snap.module == IslandModule.NONE) s.islandWidthDp else min(s.islandWidthDp + 72f, maxW)
            return w to s.islandHeightDp
        }
        val h = when (snap.module) {
            IslandModule.CALL -> 108f
            IslandModule.TIMER -> 104f
            IslandModule.MEDIA -> 188f
            IslandModule.CHARGING -> 84f
            IslandModule.NOTIFICATION -> 96f
            IslandModule.NONE -> s.islandHeightDp
        }
        return maxW to h
    }
}

object IslandDemo {
    fun media() = MediaInfo(
        pkg = "preview", title = "Preview Track", artist = "Calibration Mode", art = null,
        isPlaying = true, positionMs = 42_000, durationMs = 215_000, speed = 1f,
        stampElapsed = SystemClock.elapsedRealtime(),
    )

    fun call(nowMs: Long) = CallInfo("Preview Caller", false, nowMs - 83_000, emptyList())
    fun timer(nowMs: Long) = TimerInfo(nowMs + 300_000, 300_000)
    fun notif(nowMs: Long) = NotifItem(
        "preview", "preview", "Messages", "Preview notification",
        "This is how an interactive popup looks.", nowMs, null, true,
    )
}
