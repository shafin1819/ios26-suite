package com.ios26.suite.lock

import android.app.AlarmManager
import android.app.PendingIntent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.NotifItem
import com.ios26.suite.core.WeatherClient
import com.ios26.suite.island.Waveform
import com.ios26.suite.launcher.IconRenderer
import com.ios26.suite.ui.theme.liquidGlass
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun LockPills() {
    val battery by Bus.battery.collectAsState()
    val weather by Bus.weather.collectAsState()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        weather?.let {
            val (emoji, label) = WeatherClient.symbol(it.code)
            Pill("$emoji  ${it.tempC}°  $label")
        }
        Pill((if (battery.charging) "⚡ " else "🔋 ") + "${battery.percent}%")
    }
}

@Composable
private fun Pill(text: String) {
    Box(Modifier.liquidGlass(CircleShape, strength = 0.8f).padding(horizontal = 14.dp, vertical = 7.dp)) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun LockWidgetsRow(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val battery by Bus.battery.collectAsState()
    val weather by Bus.weather.collectAsState()
    val media by Bus.media.collectAsState()
    val alarm = remember {
        ctx.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime?.let {
            SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEjmm"), Locale.getDefault()).format(Date(it))
        }
    }
    val cal = remember { Calendar.getInstance() }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        WidgetTile(Modifier.weight(1f)) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(46.dp)) {
                    val w = 5.dp.toPx()
                    drawCircle(Color.White.copy(alpha = 0.22f), size.minDimension / 2 - w / 2, style = Stroke(w))
                    drawArc(
                        if (battery.charging) Color(0xFF30D158) else Color.White, -90f, 360f * battery.percent / 100f, false,
                        Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round),
                    )
                }
                Text("${battery.percent}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        WidgetTile(Modifier.weight(1f)) {
            val w = weather
            if (w == null) Text("—", color = Color.White, fontSize = 20.sp)
            else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(WeatherClient.symbol(w.code).first, fontSize = 22.sp)
                    Text("${w.tempC}°", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        WidgetTile(Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time).uppercase(), color = Color(0xFFFF453A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${cal.get(Calendar.DAY_OF_MONTH)}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        WidgetTile(Modifier.weight(1f)) {
            val m = media
            if (m != null && m.isPlaying) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Waveform(true, Color(0xFFFF375F), Modifier.size(width = 28.dp, height = 20.dp))
                    Text(m.title, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⏰", fontSize = 20.sp)
                    Text(alarm ?: "No alarm", color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun WidgetTile(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier.aspectRatio(1f).liquidGlass(RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun LockNotificationStack(items: List<NotifItem>, onTap: (NotifItem) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.take(3).forEach { n ->
            val icon = remember(n.pkg) { IconRenderer.forPackage(ctx, n.pkg, 96) }
            Row(
                Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(22.dp)).clickable { onTap(n) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(icon, null, Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.title.ifEmpty { n.appName }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(n.text, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
