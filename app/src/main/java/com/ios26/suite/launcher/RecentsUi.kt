package com.ios26.suite.launcher

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.panels.PanelState
import com.ios26.suite.panels.panelProgress
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Foreground-app history (from the accessibility service) plus screenshots taken when the Recents gesture fires. */
object RecentsStore {
    val order = MutableStateFlow<List<String>>(emptyList())
    val shots = MutableStateFlow<Map<String, Bitmap>>(emptyMap())

    fun note(pkg: String) {
        order.value = (listOf(pkg) + order.value.filter { it != pkg }).take(12)
    }

    fun putShot(pkg: String, bmp: Bitmap) {
        shots.value = shots.value + (pkg to bmp)
    }

    fun remove(pkg: String) {
        order.value = order.value - pkg
        shots.value = shots.value - pkg
    }

    fun clear() {
        order.value = emptyList()
        shots.value = emptyMap()
    }
}

@Composable
fun RecentsPanel(state: PanelState, close: () -> Unit) {
    val ctx = LocalContext.current
    val p by panelProgress(state)
    val order by RecentsStore.order.collectAsState()
    val shots by RecentsStore.shots.collectAsState()
    val pc = p.coerceIn(0f, 1f)
    val screenW = LocalConfiguration.current.screenWidthDp
    val cardW = (screenW * 0.62f).dp

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f * pc))
            .pointerInput(Unit) { detectTapGestures { close() } }
    ) {
        if (order.isEmpty()) {
            Text("No Recent Apps", color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp, modifier = Modifier.align(Alignment.Center))
        } else {
            val listState = rememberLazyListState()
            LazyRow(
                state = listState,
                flingBehavior = rememberSnapFlingBehavior(listState),
                contentPadding = PaddingValues(horizontal = ((screenW - cardW.value) / 2f).dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.align(Alignment.Center)
                    .graphicsLayer { scaleX = 0.86f + 0.14f * pc; scaleY = 0.86f + 0.14f * pc; alpha = pc },
            ) {
                items(order, key = { it }) { pkg ->
                    RecentCard(pkg, shots[pkg], cardW, onOpen = {
                        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
                            ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        close()
                    }, onDismiss = { RecentsStore.remove(pkg) })
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                    .clickable { RecentsStore.clear(); close() }
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) { Text("Close All", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

@Composable
private fun RecentCard(pkg: String, shot: Bitmap?, width: androidx.compose.ui.unit.Dp, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val off = remember { Animatable(0f) }
    val icon = remember(pkg) { IconRenderer.forPackage(ctx, pkg, 96) }
    val label = remember(pkg) {
        try {
            ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            pkg
        }
    }
    Column(
        Modifier.width(width)
            .graphicsLayer { translationY = off.value; alpha = 1f - (-off.value / 900f).coerceIn(0f, 1f) }
            .pointerInput(pkg) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (off.value < -220f) {
                                off.animateTo(-1400f, tween(180))
                                onDismiss()
                            } else off.animateTo(0f, spring(0.7f, 400f))
                        }
                    },
                    onDragCancel = { scope.launch { off.animateTo(0f) } },
                ) { ch, dy ->
                    ch.consume()
                    scope.launch { off.snapTo((off.value + dy).coerceAtMost(0f)) }
                }
            },
    ) {
        Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(icon, null, Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)))
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.5f).clip(RoundedCornerShape(28.dp))
                .liquidGlass(RoundedCornerShape(28.dp))
                .clickable { onOpen() },
            contentAlignment = Alignment.Center,
        ) {
            if (shot != null) {
                Image(shot.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Image(icon, null, Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)))
            }
        }
    }
}
