package com.ios26.suite.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class FpState { Idle, Scanning, Success, Fail }

val fingerprintVariants = listOf(
    "ripple" to "Liquid Ripple",
    "neon" to "Neon Pulse",
    "cyber" to "Cyber Ring",
    "minimal" to "Minimal Glow",
)

private val OkGreen = Color(0xFF30D158)
private val ErrRed = Color(0xFFFF453A)
private val NeonCyan = Color(0xFF00F0FF)
private val NeonMagenta = Color(0xFFFF2BD6)
private val CyberGreen = Color(0xFF7CFFCB)

private fun DrawScope.fingerprintGlyph(c: Offset, r: Float, color: Color, w: Float) {
    val radii = floatArrayOf(0.24f, 0.40f, 0.56f, 0.72f, 0.88f)
    val starts = floatArrayOf(210f, 200f, 195f, 205f, 215f)
    val sweeps = floatArrayOf(120f, 150f, 170f, 150f, 110f)
    for (i in radii.indices) {
        val rr = r * radii[i]
        val tl = Offset(c.x - rr, c.y - rr)
        drawArc(color, starts[i], sweeps[i], false, tl, Size(rr * 2, rr * 2), style = Stroke(w, cap = StrokeCap.Round))
        drawArc(color, starts[i] + sweeps[i] + 42f, 70f - i * 6f, false, tl, Size(rr * 2, rr * 2), style = Stroke(w, cap = StrokeCap.Round))
    }
    drawLine(color, Offset(c.x, c.y - r * 0.12f), Offset(c.x, c.y + r * 0.34f), w, StrokeCap.Round)
}

@Composable
fun FingerprintIcon(
    variant: String,
    state: FpState,
    sizeDp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = rememberInfiniteTransition(label = "fp")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "phase")
    val burst = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == FpState.Success || state == FpState.Fail) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(650))
        } else burst.snapTo(0f)
    }
    LaunchedEffect(state) {
        if (state == FpState.Fail) {
            repeat(3) {
                shake.animateTo(10f, tween(40))
                shake.animateTo(-10f, tween(40))
            }
            shake.animateTo(0f, tween(40))
        }
    }
    val base = when (variant) {
        "neon" -> NeonCyan
        "cyber" -> CyberGreen
        else -> Color.White
    }
    val iconColor = when (state) {
        FpState.Success -> OkGreen
        FpState.Fail -> ErrRed
        else -> base
    }
    Canvas(
        modifier.size((sizeDp * 2f).dp).offset { IntOffset(shake.value.roundToInt(), 0) }
            .pointerInput(Unit) { detectTapGestures { onClick() } }
    ) {
        val c = center
        val r = sizeDp.dp.toPx() / 2f
        val w = (sizeDp * 0.045f).dp.toPx().coerceAtLeast(1.5f)
        val pulse = (0.5f + 0.5f * sin(phase * 2f * PI.toFloat()))
        when (variant) {
            "neon" -> {
                drawCircle(
                    Brush.radialGradient(listOf(NeonCyan.copy(alpha = 0.18f + 0.22f * pulse), Color.Transparent), c, r * 2f),
                    r * 2f, c,
                )
                rotate(phase * 360f, c) {
                    drawCircle(
                        Brush.sweepGradient(listOf(NeonCyan, NeonMagenta, NeonCyan), c),
                        r * 1.18f, c, style = Stroke(w * 1.2f),
                    )
                }
            }
            "cyber" -> {
                drawCircle(
                    CyberGreen.copy(alpha = 0.8f), r * 1.18f, c,
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), phase * 96f)),
                )
                rotate(phase * 360f, c) {
                    val rr = r * 1.34f
                    drawArc(
                        CyberGreen, 0f, 70f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2, rr * 2),
                        style = Stroke(w * 1.6f, cap = StrokeCap.Round),
                    )
                }
            }
            "minimal" -> {
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f + 0.12f * pulse), Color.Transparent), c, r * 1.8f),
                    r * 1.8f, c,
                )
            }
            else -> {
                for (k in 0 until 3) {
                    val tt = (phase + k / 3f) % 1f
                    drawCircle(Color.White.copy(alpha = (1f - tt) * 0.34f), r * (1f + tt * 0.9f), c, style = Stroke(w))
                }
            }
        }
        if (burst.value > 0f && burst.value < 1f) {
            val col = if (state == FpState.Fail) ErrRed else OkGreen
            drawCircle(col.copy(alpha = (1f - burst.value) * 0.65f), r * (1f + burst.value * 1.5f), c, style = Stroke(w * 1.6f))
        }
        fingerprintGlyph(c, r, iconColor, w)
    }
}
