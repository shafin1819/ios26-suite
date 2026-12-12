package com.ios26.suite.panels

import android.content.Intent
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SystemControls
import com.ios26.suite.island.TimerController
import com.ios26.suite.island.fmtTime
import com.ios26.suite.service.MediaSessionTracker
import com.ios26.suite.service.ScreenRecordService
import com.ios26.suite.ui.components.Glyph
import com.ios26.suite.ui.components.GlyphIcon
import com.ios26.suite.ui.components.PillSlider
import com.ios26.suite.ui.components.rememberNow
import com.ios26.suite.ui.components.springPress
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.delay

private val Blue = Color(0xFF0A84FF)
private val Green = Color(0xFF30D158)
private val Orange = Color(0xFFFF9F0A)
private val Red = Color(0xFFFF453A)

@Composable
fun ControlCenterPanel(state: PanelState, close: () -> Unit) {
    val ctx = LocalContext.current
    val p by panelProgress(state)
    val blurOk = remember { ctx.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled }
    val scrimMax = if (blurOk) 0.28f else 0.6f
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val airplane = remember(tick) { SystemControls.airplaneOn(ctx) }
    val mobile = remember(tick) { SystemControls.mobileDataOn(ctx) }
    val wifi = remember(tick) { SystemControls.wifiOn(ctx) }
    val bt = remember(tick) { SystemControls.bluetoothOn(ctx) }
    val torch by SystemControls.torchOn.collectAsState()
    val recording by ScreenRecordService.recording.collectAsState()
    val timer by Bus.timer.collectAsState()
    val media by Bus.media.collectAsState()
    val nowMs by rememberNow(1000)
    var brightness by remember { mutableFloatStateOf(SystemControls.brightness(ctx)) }
    var volume by remember { mutableFloatStateOf(SystemControls.volume(ctx)) }

    fun openAndClose(action: String) {
        close()
        SystemControls.openSettings(ctx, action)
    }

    val pc = p.coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrimMax * pc))
            .pointerInput(Unit) { detectTapGestures { close() } }
    ) {
        BoxWithConstraints(
            Modifier.align(Alignment.TopCenter).padding(top = 44.dp, start = 16.dp, end = 16.dp)
                .graphicsLayer {
                    translationY = -(1f - p) * (size.height + 120.dp.toPx())
                    alpha = pc
                    scaleX = 0.92f + 0.08f * pc
                    scaleY = 0.92f + 0.08f * pc
                    transformOrigin = TransformOrigin(1f, 0f)
                }
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            val gap = 12.dp
            val unit = (maxWidth - gap * 3) / 4
            val big = unit * 2 + gap
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Box(Modifier.size(big).liquidGlass(RoundedCornerShape(26.dp)).padding(12.dp)) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                RoundToggle(airplane, Orange, Glyph.AIRPLANE) { openAndClose(Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
                                RoundToggle(mobile, Green, Glyph.CELLULAR) { openAndClose(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                RoundToggle(wifi, Blue, Glyph.WIFI) { openAndClose(Settings.Panel.ACTION_WIFI) }
                                RoundToggle(bt, Blue, Glyph.BLUETOOTH) { openAndClose(Settings.ACTION_BLUETOOTH_SETTINGS) }
                            }
                        }
                    }
                    Box(Modifier.size(big).liquidGlass(RoundedCornerShape(26.dp)).padding(12.dp)) {
                        val m = media
                        if (m == null) {
                            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                                GlyphIcon(Glyph.PLAY, Color.White.copy(alpha = 0.5f), Modifier.size(28.dp))
                                Text("Not Playing", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        } else {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (m.art != null) {
                                        Image(m.art.asImageBitmap(), null, Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.2f)))
                                    }
                                }
                                Column {
                                    Text(m.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(m.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.springPress { MediaSessionTracker.previous() }.padding(4.dp)) { GlyphIcon(Glyph.PREV, Color.White, Modifier.size(22.dp)) }
                                    Box(Modifier.springPress { MediaSessionTracker.playPause() }.padding(4.dp)) {
                                        GlyphIcon(if (m.isPlaying) Glyph.PAUSE else Glyph.PLAY, Color.White, Modifier.size(26.dp))
                                    }
                                    Box(Modifier.springPress { MediaSessionTracker.next() }.padding(4.dp)) { GlyphIcon(Glyph.NEXT, Color.White, Modifier.size(22.dp)) }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    PillSlider(
                        brightness,
                        { brightness = it; if (!SystemControls.setBrightness(ctx, it)) Toast.makeText(ctx, "Grant Write Settings in the iOS Customizer", Toast.LENGTH_SHORT).show() },
                        Glyph.SUN, Modifier.size(unit, big),
                    )
                    PillSlider(volume, { volume = it; SystemControls.setVolume(ctx, it) }, Glyph.SPEAKER, Modifier.size(unit, big))
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            CcTile(unit, torch, Color.White, Glyph.FLASHLIGHT, null) { SystemControls.toggleTorch(ctx) }
                            CcTile(unit, recording, Red, Glyph.RECORD, null) {
                                if (recording) ScreenRecordService.requestStop()
                                else {
                                    close()
                                    ctx.startActivity(
                                        Intent(ctx, ScreenRecordRequestActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            CcTile(unit, false, Color.White, Glyph.LOCK, null) {
                                close()
                                SystemControls.lockNow(ctx)
                            }
                            CcTile(unit, timer != null, Orange, Glyph.TIMER, timer?.let { fmtTime(it.endAtMs - nowMs) }) {
                                if (timer != null) TimerController.cancel() else TimerController.start(ctx, 300)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundToggle(on: Boolean, color: Color, glyph: Glyph, onClick: () -> Unit) {
    Box(
        Modifier.size(54.dp).springPress(onClick = onClick).clip(CircleShape)
            .background(if (on) color else Color.White.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, Color.White, Modifier.size(24.dp)) }
}

@Composable
private fun CcTile(size: Dp, active: Boolean, activeColor: Color, glyph: Glyph, label: String?, onClick: () -> Unit) {
    Box(
        Modifier.size(size).springPress(onClick = onClick).liquidGlass(RoundedCornerShape(22.dp))
            .background(if (active) activeColor.copy(alpha = if (activeColor == Color.White) 0.92f else 0.85f) else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GlyphIcon(glyph, if (active && activeColor == Color.White) Color.Black.copy(alpha = 0.7f) else Color.White, Modifier.size(26.dp))
            if (label != null) {
                Spacer(Modifier.height(2.dp))
                Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
