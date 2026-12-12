package com.ios26.suite.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.ios26.suite.core.Bus
import com.ios26.suite.core.MediaInfo
import com.ios26.suite.core.Permissions

object MediaSessionTracker {
    private var started = false
    private var controller: MediaController? = null
    private val handler = Handler(Looper.getMainLooper())
    private var msm: MediaSessionManager? = null
    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() {
            select(emptyList())
        }
    }

    fun start(ctx: Context) {
        if (started) return
        val app = ctx.applicationContext
        if (!Permissions.notificationAccess(app)) return
        val manager = app.getSystemService(MediaSessionManager::class.java) ?: return
        val cn = ComponentName(app, IosNotificationListener::class.java)
        try {
            val l = MediaSessionManager.OnActiveSessionsChangedListener { list -> select(list.orEmpty()) }
            manager.addOnActiveSessionsChangedListener(l, cn, handler)
            sessionListener = l
            msm = manager
            started = true
            select(manager.getActiveSessions(cn))
        } catch (_: SecurityException) {
        }
    }

    fun reset() {
        try {
            sessionListener?.let { msm?.removeOnActiveSessionsChangedListener(it) }
        } catch (_: Exception) {
        }
        controller?.unregisterCallback(callback)
        controller = null
        sessionListener = null
        started = false
        Bus.media.value = null
    }

    private fun select(list: List<MediaController>) {
        val pick = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        if (pick?.sessionToken == controller?.sessionToken && pick != null) {
            publish()
            return
        }
        controller?.unregisterCallback(callback)
        controller = pick
        pick?.registerCallback(callback, handler)
        publish()
    }

    private fun publish() {
        val c = controller
        if (c == null) {
            Bus.media.value = null
            return
        }
        val md = c.metadata
        val st = c.playbackState
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: "Unknown"
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        Bus.media.value = MediaInfo(
            pkg = c.packageName,
            title = title,
            artist = artist,
            art = art,
            isPlaying = st?.state == PlaybackState.STATE_PLAYING,
            positionMs = st?.position?.coerceAtLeast(0L) ?: 0L,
            durationMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
            speed = st?.playbackSpeed ?: 1f,
            stampElapsed = st?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
        )
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.transportControls?.seekTo(ms)
    }
}
