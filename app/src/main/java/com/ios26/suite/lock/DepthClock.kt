package com.ios26.suite.lock

import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.SuiteSettings
import com.ios26.suite.ui.components.rememberNow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

val clockFonts = listOf(
    "default" to "Default", "serif" to "Serif", "mono" to "Mono", "condensed" to "Condensed", "casual" to "Casual",
)

fun fontFamilyFor(name: String): FontFamily = when (name) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "casual" -> FontFamily.Cursive
    "condensed" -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    else -> FontFamily.SansSerif
}

@Composable
fun rememberTilt(): State<Offset> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val l = object : SensorEventListener {
            var fx = 0f
            var fy = 0f
            override fun onSensorChanged(e: SensorEvent) {
                fx += (e.values[0] - fx) * 0.12f
                fy += (e.values[1] - fy) * 0.12f
                st.value = Offset((-fx / 9.81f).coerceIn(-1f, 1f), (fy / 9.81f).coerceIn(-1f, 1f))
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(l) }
    }
    return st
}

@Composable
fun clockText(): String {
    val ctx = LocalContext.current
    val now by rememberNow(1000)
    val pattern = if (android.text.format.DateFormat.is24HourFormat(ctx)) "H:mm" else "h:mm"
    return remember(now / 60_000, pattern) { SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now)) }
}

@Composable
fun dateText(): String {
    val now by rememberNow(60_000)
    return remember(now / 3_600_000) {
        SimpleDateFormat(
            android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEMMMMd"),
            Locale.getDefault(),
        ).format(Date(now))
    }
}

@Composable
fun DepthClock(s: SuiteSettings, modifier: Modifier = Modifier, fontSize: TextUnit = 104.sp) {
    val time = clockText()
    val tilt = rememberTilt()
    val family = fontFamilyFor(s.clockFont)
    val weight = FontWeight(s.clockWeight.coerceIn(1, 1000))
    val c1 = Color(s.clockColorStart)
    val c2 = Color(s.clockColorEnd)
    val brush: Brush = if (s.clockGradient) Brush.verticalGradient(listOf(c1, c2)) else SolidColor(c1)
    fun style(b: Brush, a: Float = 1f) = TextStyle(
        brush = b, alpha = a, fontSize = fontSize, fontFamily = family, fontWeight = weight, letterSpacing = (-2).sp,
    )
    Box(modifier) {
        if (s.clockDepth) {
            Text(
                time, style = style(SolidColor(Color.Black), 0.38f),
                modifier = Modifier.blur(7.dp).offset { IntOffset((tilt.value.x * -16f).roundToInt(), (tilt.value.y * -12f + 6f).roundToInt()) },
            )
            Text(
                time, style = style(SolidColor(c2), 0.45f),
                modifier = Modifier.offset { IntOffset((tilt.value.x * -7f).roundToInt(), (tilt.value.y * -5f).roundToInt()) },
            )
        }
        Text(
            time, style = style(brush),
            modifier = Modifier.offset { IntOffset((tilt.value.x * 5f).roundToInt(), (tilt.value.y * 4f).roundToInt()) },
        )
    }
}
