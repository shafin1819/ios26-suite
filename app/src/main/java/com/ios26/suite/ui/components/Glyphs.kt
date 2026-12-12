package com.ios26.suite.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class Glyph {
    PLAY, PAUSE, NEXT, PREV, PHONE, BOLT, FLASHLIGHT, CAMERA, LOCK, RECORD, SUN, SPEAKER,
    WIFI, BLUETOOTH, AIRPLANE, CELLULAR, TIMER, BELL, CHEVRON_LEFT, CLOSE, CHECK,
}

private const val PHONE_D =
    "M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 0.55,0 1,0.45 1,1V20c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.25,1.02l-2.2,2.2z"
private const val BOLT_D =
    "M11,21h-1l1,-7H7.5c-0.88,0 -0.33,-0.75 -0.31,-0.78C8.48,10.94 10.42,7.54 13.01,3h1l-1,7h3.51c0.4,0 0.62,0.19 0.4,0.66C12.97,17.55 11,21 11,21z"
private const val PLANE_D =
    "M21,16v-2l-8,-5V3.5c0,-0.83 -0.67,-1.5 -1.5,-1.5S10,2.67 10,3.5V9l-8,5v2l8,-2.5V19l-2,1.5V22l3.5,-1 3.5,1v-1.5L13,19v-5.5l8,2.5z"
private const val BELL_D =
    "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"

private val phonePath by lazy { PathParser().parsePathString(PHONE_D).toPath() }
private val boltPath by lazy { PathParser().parsePathString(BOLT_D).toPath() }
private val planePath by lazy { PathParser().parsePathString(PLANE_D).toPath() }
private val bellPath by lazy { PathParser().parsePathString(BELL_D).toPath() }

private fun poly(u: Float, vararg c: Float): Path {
    val p = Path()
    p.moveTo(c[0] * u, c[1] * u)
    var i = 2
    while (i < c.size) {
        p.lineTo(c[i] * u, c[i + 1] * u)
        i += 2
    }
    p.close()
    return p
}

@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        val stroke = Stroke(width = 1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            Glyph.PLAY -> drawPath(poly(u, 8f, 5f, 19f, 12f, 8f, 19f), tint)
            Glyph.PAUSE -> {
                drawRoundRect(tint, o(6f, 5f), Size(4.2f * u, 14f * u), CornerRadius(1.2f * u))
                drawRoundRect(tint, o(13.8f, 5f), Size(4.2f * u, 14f * u), CornerRadius(1.2f * u))
            }
            Glyph.NEXT -> {
                drawPath(poly(u, 5f, 5f, 15f, 12f, 5f, 19f), tint)
                drawRoundRect(tint, o(16.2f, 5f), Size(2.8f * u, 14f * u), CornerRadius(1f * u))
            }
            Glyph.PREV -> {
                drawPath(poly(u, 19f, 5f, 9f, 12f, 19f, 19f), tint)
                drawRoundRect(tint, o(5f, 5f), Size(2.8f * u, 14f * u), CornerRadius(1f * u))
            }
            Glyph.PHONE -> scale(u, u, Offset.Zero) { drawPath(phonePath, tint) }
            Glyph.BOLT -> scale(u, u, Offset.Zero) { drawPath(boltPath, tint) }
            Glyph.AIRPLANE -> scale(u, u, Offset.Zero) { drawPath(planePath, tint) }
            Glyph.BELL -> scale(u, u, Offset.Zero) { drawPath(bellPath, tint) }
            Glyph.FLASHLIGHT -> {
                drawPath(poly(u, 7f, 2.5f, 17f, 2.5f, 17f, 6f, 14.5f, 9f, 9.5f, 9f, 7f, 6f), tint)
                drawRoundRect(tint, o(9.5f, 10.5f), Size(5f * u, 10.5f * u), CornerRadius(1.6f * u))
            }
            Glyph.CAMERA -> {
                drawRoundRect(tint, o(3f, 7f), Size(18f * u, 13f * u), CornerRadius(3f * u), style = stroke)
                drawRoundRect(tint, o(8.5f, 4f), Size(7f * u, 3f * u), CornerRadius(1f * u), style = stroke)
                drawCircle(tint, 3.6f * u, o(12f, 13.5f), style = stroke)
            }
            Glyph.LOCK -> {
                drawRoundRect(tint, o(5f, 11f), Size(14f * u, 10f * u), CornerRadius(2.2f * u))
                drawArc(tint, 180f, 180f, false, o(8f, 4f), Size(8f * u, 8f * u), style = stroke)
                drawLine(tint, o(8f, 8f), o(8f, 11f), 1.9f * u, StrokeCap.Round)
                drawLine(tint, o(16f, 8f), o(16f, 11f), 1.9f * u, StrokeCap.Round)
            }
            Glyph.RECORD -> {
                drawCircle(tint, 9f * u, o(12f, 12f), style = stroke)
                drawCircle(tint, 5f * u, o(12f, 12f))
            }
            Glyph.SUN -> {
                drawCircle(tint, 4f * u, o(12f, 12f))
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val c = cos(a).toFloat()
                    val s = sin(a).toFloat()
                    drawLine(tint, o(12f + c * 6.6f, 12f + s * 6.6f), o(12f + c * 9.6f, 12f + s * 9.6f), 1.9f * u, StrokeCap.Round)
                }
            }
            Glyph.SPEAKER -> {
                drawPath(poly(u, 4f, 9f, 8f, 9f, 13f, 5f, 13f, 19f, 8f, 15f, 4f, 15f), tint)
                drawArc(tint, -50f, 100f, false, o(9f, 8f), Size(8f * u, 8f * u), style = stroke)
                drawArc(tint, -55f, 110f, false, o(6f, 5f), Size(14f * u, 14f * u), style = stroke)
            }
            Glyph.WIFI -> {
                for (r in listOf(4f, 8f, 12f)) {
                    drawArc(tint, 225f, 90f, false, o(12f - r, 19f - r), Size(2f * r * u, 2f * r * u), style = stroke)
                }
                drawCircle(tint, 1.7f * u, o(12f, 19f))
            }
            Glyph.BLUETOOTH -> {
                val p = Path()
                p.moveTo(7f * u, 7f * u); p.lineTo(17f * u, 17f * u); p.lineTo(12f * u, 22f * u)
                p.lineTo(12f * u, 2f * u); p.lineTo(17f * u, 7f * u); p.lineTo(7f * u, 17f * u)
                drawPath(p, tint, style = stroke)
            }
            Glyph.CELLULAR -> {
                for (i in 0 until 4) {
                    val h = (4f + i * 4f) * u
                    drawRoundRect(tint, o(4f + i * 4.6f, 20f - h / u), Size(3f * u, h), CornerRadius(1f * u))
                }
            }
            Glyph.TIMER -> {
                drawCircle(tint, 8f * u, o(12f, 13.5f), style = stroke)
                drawLine(tint, o(12f, 13.5f), o(12f, 9f), 1.9f * u, StrokeCap.Round)
                drawRoundRect(tint, o(10f, 2f), Size(4f * u, 2f * u), CornerRadius(0.8f * u))
            }
            Glyph.CHEVRON_LEFT -> {
                val p = Path()
                p.moveTo(15f * u, 5f * u); p.lineTo(8f * u, 12f * u); p.lineTo(15f * u, 19f * u)
                drawPath(p, tint, style = stroke)
            }
            Glyph.CLOSE -> {
                drawLine(tint, o(6f, 6f), o(18f, 18f), 2f * u, StrokeCap.Round)
                drawLine(tint, o(18f, 6f), o(6f, 18f), 2f * u, StrokeCap.Round)
            }
            Glyph.CHECK -> {
                val p = Path()
                p.moveTo(5f * u, 12.5f * u); p.lineTo(10f * u, 17.5f * u); p.lineTo(19f * u, 7f * u)
                drawPath(p, tint, style = stroke)
            }
        }
    }
}
