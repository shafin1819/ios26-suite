package com.ios26.suite.island

import android.content.pm.PackageManager
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.ui.components.rememberNow

@Composable
fun DynamicIslandRoot() {
    val ctx = LocalContext.current
    val s by SuiteStore.settings.collectAsState()
    val callReal by Bus.call.collectAsState()
    val timerReal by Bus.timer.collectAsState()
    val mediaReal by Bus.media.collectAsState()
    val battery by Bus.battery.collectAsState()
    val transient by IslandState.transient.collectAsState()
    val userExpanded by IslandState.userExpanded.collectAsState()
    val preview by IslandState.preview.collectAsState()
    val nowMs by rememberNow(1000)

    val call = callReal ?: if (preview == IslandModule.CALL) IslandDemo.call(nowMs) else null
    val timer = timerReal ?: if (preview == IslandModule.TIMER) IslandDemo.timer(nowMs) else null
    val media = mediaReal ?: if (preview == IslandModule.MEDIA) IslandDemo.media() else null

    val snap = IslandLogic.resolve(call, timer, media, transient, userExpanded, preview)
    val screenW = LocalConfiguration.current.screenWidthDp.toFloat()
    val (tw, th) = IslandLogic.sizeDp(snap, s, screenW)
    val w by animateDpAsState(tw.dp, spring<Dp>(dampingRatio = 0.7f, stiffness = 380f), label = "iw")
    val h by animateDpAsState(th.dp, spring<Dp>(dampingRatio = 0.7f, stiffness = 380f), label = "ih")
    val r by animateDpAsState(
        if (snap.expanded) 34.dp else s.islandRadiusDp.dp,
        spring<Dp>(dampingRatio = 0.8f, stiffness = 400f), label = "ir",
    )

    fun collapse() {
        if (preview != null) IslandState.clearPreview()
        else if (transient != null) IslandState.dismissTransient()
        IslandState.userExpanded.value = false
    }

    fun openMediaApp() {
        val pkg = media?.pkg ?: return
        try {
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
            ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: PackageManager.NameNotFoundException) {
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.size(w, h).clip(RoundedCornerShape(r)).background(Color.Black)
                .pointerInput(snap, media != null) {
                    detectTapGestures(
                        onTap = {
                            if (snap.expanded) collapse()
                            else if (snap.module != IslandModule.NONE || media != null) IslandState.userExpanded.value = true
                        },
                        onLongPress = { if (snap.module == IslandModule.MEDIA) openMediaApp() },
                    )
                }
                .pointerInput(snap.expanded) {
                    detectVerticalDragGestures { _, dy -> if (dy < -10f && snap.expanded) collapse() }
                }
        ) {
            AnimatedContent(
                targetState = snap,
                transitionSpec = { fadeIn(tween(220, 80)) togetherWith fadeOut(tween(100)) },
                label = "islandContent",
            ) { sn ->
                when (sn.module) {
                    IslandModule.NONE -> Box(Modifier.fillMaxSize())
                    IslandModule.MEDIA -> media?.let { if (sn.expanded) MediaExpanded(it, nowMs) else MediaCollapsed(it) }
                    IslandModule.CALL -> call?.let { if (sn.expanded) CallExpanded(it, nowMs) else CallCollapsed(it, nowMs) }
                    IslandModule.TIMER -> timer?.let {
                        if (sn.expanded) TimerExpanded(it, nowMs, timerReal == null) else TimerCollapsed(it, nowMs)
                    }
                    IslandModule.CHARGING -> ChargingExpanded(battery)
                    IslandModule.NOTIFICATION -> {
                        val n = transient?.notif ?: IslandDemo.notif(nowMs)
                        NotificationExpanded(n) {
                            try {
                                n.intent?.send()
                            } catch (_: Exception) {
                            }
                            collapse()
                        }
                    }
                }
            }
        }
    }
}
