package com.ios26.suite.lock

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Haptics
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PinResult { Accepted, Rejected, Continue }

private val letters = mapOf(
    "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
)

@Composable
fun PasscodeKeypad(
    title: String,
    length: Int,
    onComplete: (String) -> PinResult,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showEmergency: Boolean = false,
    cancelLabel: String = "Cancel",
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    val shake = remember { Animatable(0f) }

    fun press(d: String) {
        if (pin.length >= length) return
        Haptics.tick()
        pin += d
        if (pin.length == length) {
            when (onComplete(pin)) {
                PinResult.Rejected -> scope.launch {
                    Haptics.reject()
                    repeat(3) {
                        shake.animateTo(16f, tween(45))
                        shake.animateTo(-16f, tween(45))
                    }
                    shake.animateTo(0f, tween(45))
                    pin = ""
                }
                PinResult.Continue -> pin = ""
                PinResult.Accepted -> Unit
            }
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        Row(
            Modifier.padding(vertical = 26.dp).offset { IntOffset(shake.value.roundToInt(), 0) },
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            repeat(length) { i ->
                val filled = i < pin.length
                Box(
                    Modifier.size(13.dp)
                        .then(if (filled) Modifier.background(Color.White, CircleShape) else Modifier.border(BorderStroke(1.5.dp, Color.White), CircleShape))
                )
            }
        }
        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { d -> KeyButton(d, letters[d].orEmpty()) { press(d) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                    if (showEmergency) {
                        Text(
                            "Emergency", color = Color.White, fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Exception) {
                                }
                            },
                        )
                    }
                }
                KeyButton("0", "") { press("0") }
                Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (pin.isEmpty()) cancelLabel else "Delete", color = Color.White, fontSize = 16.sp,
                        modifier = Modifier.clickable {
                            if (pin.isEmpty()) onCancel() else {
                                Haptics.tick()
                                pin = pin.dropLast(1)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyButton(label: String, sub: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        Modifier.size(78.dp)
            .liquidGlass(CircleShape, tint = if (pressed) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f))
            .clickable(interactionSource = source, indication = null) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            if (sub.isNotEmpty()) Text(sub, color = Color.White, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
    }
}
