package com.ios26.suite.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.ios26.suite.core.Haptics
import com.ios26.suite.ui.theme.liquidGlass
import kotlin.math.roundToInt

/** Vertical iOS-style pill slider with haptic ticks every 1/16 of the range. */
@Composable
fun PillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    glyph: Glyph,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {},
) {
    var heightPx by remember { mutableIntStateOf(1) }
    var lastStep by remember { mutableIntStateOf((value * 16).roundToInt()) }
    fun update(y: Float) {
        val f = (1f - y / heightPx.toFloat()).coerceIn(0f, 1f)
        val step = (f * 16).roundToInt()
        if (step != lastStep) {
            lastStep = step
            Haptics.tick()
        }
        onValueChange(f)
    }
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .liquidGlass(shape)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = onFinished,
                    onDragCancel = onFinished,
                ) { change, _ ->
                    change.consume()
                    update(change.position.y)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    update(it.y)
                    onFinished()
                })
            }
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(value.coerceIn(0f, 1f))
                .background(Color.White.copy(alpha = 0.92f))
        )
        GlyphIcon(
            glyph,
            tint = if (value > 0.1f) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .size(24.dp),
        )
    }
}
