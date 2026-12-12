package com.ios26.suite.island

import android.app.PendingIntent
import android.content.Context
import android.media.RingtoneManager
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.BatteryInfo
import com.ios26.suite.core.CallInfo
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.MediaInfo
import com.ios26.suite.core.NotifItem
import com.ios26.suite.core.TimerInfo
import com.ios26.suite.launcher.IconRenderer
import com.ios26.suite.service.MediaSessionTracker
import com.ios26.suite.ui.components.Glyph
import com.ios26.suite.ui.components.GlyphIcon
import com.ios26.suite.ui.components.springPress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Green = Color(0xFF30D158)
private val Orange = Color(0xFFFF9F0A)
private val Red = Color(0xFFFF453A)

fun fmtTime(ms: Long): String {
    val s = (ms.coerceAtLeast(0L)) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

fun MediaInfo.positionAt(nowElapsed: Long): Long {
    if (!isPlaying) return positionMs
    val p = positionMs + ((nowElapsed - stampElapsed) * speed).toLong()
    return if (durationMs > 0) p.coerceIn(0L, durationMs) else p.coerceAtLeast(0L)
}

object TimerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    fun start(ctx: Context, seconds: Int) {
        cancel()
        val ms = seconds * 1000L
        val now = System.currentTimeMillis()
        com.ios26.suite.core.Bus.timer.value = TimerInfo(now + ms, ms)
        val app = ctx.applicationContext
        job = scope.launch {
            delay(ms)
            finish(app)
        }
    }

    fun cancel() {
        job?.cancel()
        com.ios26.suite.core.Bus.timer.value = null
    }

    private suspend fun finish(ctx: Context) {
        com.ios26.suite.core.Bus.timer.value = null
        IslandState.flash(
            IslandTransient(IslandModule.NOTIFICATION, NotifItem("timer", ctx.packageName, "Timer", "Timer", "Time's up", System.currentTimeMillis(), null, true)),
            6000,
        )
        val ring = try {
            RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        } catch (_: Exception) {
            null
        }
        ring?.play()
        repeat(3) {
            Haptics.heavy()
            delay(600)
        }
        delay(3000)
        ring?.stop()
    }
}

@Composable
fun Waveform(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "wave")
    val periods = listOf(420, 560, 360, 640, 480)
    val hs = periods.mapIndexed { i, p ->
        t.animateFloat(
            0.25f, 1f,
            infiniteRepeatable(tween(p, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar$i",
        )
    }
    Canvas(modifier) {
        val n = hs.size
        val bw = size.width / (n * 2 - 1)
        hs.forEachIndexed { i, st ->
            val f = if (active) st.value else 0.18f
            val h = size.height * f
            drawRoundRect(color, Offset(i * 2 * bw, (size.height - h) / 2f), Size(bw, h), CornerRadius(bw / 2f))
        }
    }
}

@Composable
fun Seekbar(fraction: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    var w by remember { mutableIntStateOf(1) }
    var drag by remember { mutableStateOf<Float?>(null) }
    val f = (drag ?: fraction).coerceIn(0f, 1f)
    Box(
        modifier.height(18.dp).onSizeChanged { w = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = fraction },
                    onDragEnd = { drag?.let(onSeek); drag = null },
                    onDragCancel = { drag = null },
                ) { ch, _ ->
                    ch.consume()
                    drag = (ch.position.x / w).coerceIn(0f, 1f)
                }
            }
            .pointerInput(Unit) { detectTapGestures { onSeek((it.x / w).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)))
        Box(Modifier.fillMaxWidth(f).height(5.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun ArtTile(art: android.graphics.Bitmap?, size: androidx.compose.ui.unit.Dp) {
    val shape = RoundedCornerShape(size / 4)
    if (art != null) {
        Image(art.asImageBitmap(), null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(
            Modifier.size(size).clip(shape).background(Brush.linearGradient(listOf(Color(0xFFFF375F), Color(0xFF5E5CE6)))),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.PLAY, Color.White.copy(alpha = 0.85f), Modifier.size(size / 2)) }
    }
}

@Composable
fun MediaCollapsed(media: MediaInfo) {
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        ArtTile(media.art, 22.dp)
        Spacer(Modifier.weight(1f))
        Waveform(media.isPlaying, Color(0xFFFF375F), Modifier.size(width = 22.dp, height = 16.dp))
    }
}

@Composable
fun MediaExpanded(media: MediaInfo, tick: Long) {
    val pos = media.positionAt(SystemClock.elapsedRealtime())
    val frac = if (media.durationMs > 0) pos / media.durationMs.toFloat() else 0f
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtTile(media.art, 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(media.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Waveform(media.isPlaying, Color(0xFFFF375F), Modifier.size(width = 30.dp, height = 22.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(fmtTime(pos), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
            Seekbar(frac, { f -> MediaSessionTracker.seekTo((f * media.durationMs).toLong()) }, Modifier.weight(1f).padding(horizontal = 8.dp))
            Text("-" + fmtTime((media.durationMs - pos).coerceAtLeast(0L)), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.springPress { MediaSessionTracker.previous() }.padding(6.dp)) { GlyphIcon(Glyph.PREV, Color.White, Modifier.size(26.dp)) }
            Box(Modifier.springPress { MediaSessionTracker.playPause() }.padding(6.dp)) {
                GlyphIcon(if (media.isPlaying) Glyph.PAUSE else Glyph.PLAY, Color.White, Modifier.size(32.dp))
            }
            Box(Modifier.springPress { MediaSessionTracker.next() }.padding(6.dp)) { GlyphIcon(Glyph.NEXT, Color.White, Modifier.size(26.dp)) }
        }
    }
}

@Composable
fun CallCollapsed(call: CallInfo, nowMs: Long) {
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.PHONE, Green, Modifier.size(16.dp))
        Spacer(Modifier.weight(1f))
        Text(
            if (call.incoming) "Ringing" else fmtTime(nowMs - call.startMs),
            color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun safeSend(pi: PendingIntent) {
    try {
        pi.send()
    } catch (_: PendingIntent.CanceledException) {
    }
}

@Composable
fun CallExpanded(call: CallInfo, nowMs: Long) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.PHONE, Color.White, Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(call.caller, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (call.incoming) "Incoming call" else "Call in progress  " + fmtTime(nowMs - call.startMs),
                    color = Green, fontSize = 13.sp,
                )
            }
        }
        if (call.actions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                call.actions.forEach { a ->
                    val t = a.title.lowercase()
                    val color = when {
                        listOf("decline", "reject", "hang", "end").any { it in t } -> Red
                        listOf("answer", "accept").any { it in t } -> Green
                        else -> Color.White.copy(alpha = 0.22f)
                    }
                    Box(
                        Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(17.dp)).background(color)
                            .clickable { safeSend(a.intent) },
                        contentAlignment = Alignment.Center,
                    ) { Text(a.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
fun TimerCollapsed(timer: TimerInfo, nowMs: Long) {
    Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.TIMER, Orange, Modifier.size(16.dp))
        Spacer(Modifier.weight(1f))
        Text(fmtTime(timer.endAtMs - nowMs), color = Orange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TimerExpanded(timer: TimerInfo, nowMs: Long, preview: Boolean) {
    val remaining = (timer.endAtMs - nowMs).coerceAtLeast(0L)
    val frac = if (timer.totalMs > 0) remaining / timer.totalMs.toFloat() else 0f
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(Glyph.TIMER, Orange, Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(fmtTime(remaining), color = Orange, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                    .clickable { if (preview) IslandState.clearPreview() else TimerController.cancel() },
                contentAlignment = Alignment.Center,
            ) { GlyphIcon(Glyph.CLOSE, Color.White, Modifier.size(16.dp)) }
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
            Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().background(Orange))
        }
    }
}

@Composable
fun ChargingExpanded(battery: BatteryInfo) {
    Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Green.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.BOLT, Green, Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Charging", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(battery.percent / 100f).fillMaxHeight().background(Green))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("${battery.percent}%", color = Green, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NotificationExpanded(n: NotifItem, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val icon = remember(n.pkg) { IconRenderer.forPackage(ctx, n.pkg, 96) }
    Row(
        Modifier.fillMaxSize().clickable { onOpen() }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(icon, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.appName.uppercase(), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, maxLines = 1)
            Text(n.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n.text, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
