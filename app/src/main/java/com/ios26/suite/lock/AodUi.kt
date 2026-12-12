package com.ios26.suite.lock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.WeatherClient
import com.ios26.suite.launcher.IconRenderer
import com.ios26.suite.ui.components.rememberNow

@Composable
fun AodUi(onWake: () -> Unit) {
    val ctx = LocalContext.current
    val s by SuiteStore.settings.collectAsState()
    val notifs by Bus.notifications.collectAsState()
    val battery by Bus.battery.collectAsState()
    val weather by Bus.weather.collectAsState()
    val now by rememberNow(60_000)
    // OLED burn-in protection: nudge the layout a few dp every minute.
    val minute = (now / 60_000L).toInt()
    val dx = ((minute % 5) - 2) * 3
    val dy = (((minute / 5) % 5) - 2) * 3
    val dim = Color.White.copy(alpha = 0.72f)
    Box(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { onWake() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.offset(dx.dp, dy.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(dateText(), color = dim, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            DepthClock(s.copy(clockDepth = false, clockGradient = false, clockColorStart = 0xB3FFFFFF.toInt(), clockWeight = 300), fontSize = 110.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text((if (battery.charging) "⚡" else "🔋") + " ${battery.percent}%", color = dim, fontSize = 15.sp)
                weather?.let { Text("${WeatherClient.symbol(it.code).first} ${it.tempC}°", color = dim, fontSize = 15.sp) }
            }
            if (s.aodNotifications && notifs.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifs.map { it.pkg }.distinct().take(5).forEach { pkg ->
                        val icon = remember(pkg) { IconRenderer.forPackage(ctx, pkg, 72) }
                        Image(icon, null, Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)), alpha = 0.7f)
                    }
                }
            }
        }
    }
}
