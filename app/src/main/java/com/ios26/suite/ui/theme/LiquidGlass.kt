package com.ios26.suite.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Liquid-glass surface: samples the pre-blurred wallpaper under the surface (when a backdrop is
 * available), adds a tint, a diagonal specular sheen and a gradient rim light.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    strength: Float = 1f,
    tint: Color? = null,
    border: Boolean = true,
): Modifier {
    val pal = LocalPalette.current
    val backdrop = LocalBackdrop.current
    val base = tint ?: pal.glassTint
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .clip(shape)
        .drawBehind {
            val b = backdrop
            if (b != null) {
                val bw = b.blurred.width
                val bh = b.blurred.height
                val sx = bw / b.width.toFloat()
                val sy = bh / b.height.toFloat()
                val sw = (size.width * sx).roundToInt().coerceIn(1, bw)
                val sh = (size.height * sy).roundToInt().coerceIn(1, bh)
                val ox = (origin.x * sx).roundToInt().coerceIn(0, bw - sw)
                val oy = (origin.y * sy).roundToInt().coerceIn(0, bh - sh)
                drawImage(
                    b.blurred,
                    srcOffset = IntOffset(ox, oy),
                    srcSize = IntSize(sw, sh),
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Low,
                )
                drawRect(base)
            } else {
                drawRect(base.copy(alpha = (base.alpha + 0.22f).coerceAtMost(0.7f)))
            }
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.26f * strength), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.65f, size.height * 0.65f),
                )
            )
            if (border) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.62f * strength),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.28f * strength),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
}
