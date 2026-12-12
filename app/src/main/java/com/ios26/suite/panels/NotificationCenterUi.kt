package com.ios26.suite.panels

import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.NotifItem
import com.ios26.suite.launcher.IconRenderer
import com.ios26.suite.service.IosNotificationListener
import com.ios26.suite.ui.components.rememberNow
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun NotificationCenterPanel(state: PanelState, close: () -> Unit) {
    val ctx = LocalContext.current
    val p by panelProgress(state)
    val items by Bus.notifications.collectAsState()
    val nowMs by rememberNow(1000)
    val blurOk = remember { ctx.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled }
    val pc = p.coerceIn(0f, 1f)
    val time = remember(nowMs / 60_000) { android.text.format.DateFormat.getTimeFormat(ctx).format(Date(nowMs)) }
    val date = remember(nowMs / 3_600_000) {
        SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEMMMMd"), Locale.getDefault())
            .format(Date(nowMs))
    }
    val groups = remember(items) {
        items.groupBy { it.pkg }.values.sortedByDescending { g -> g.maxOf { it.whenMs } }
            .map { g -> g.sortedByDescending { it.whenMs } }
    }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (if (blurOk) 0.34f else 0.7f) * pc))) {
        Column(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    translationY = -(1f - p) * size.height
                    alpha = pc
                }
                .padding(top = 48.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(date, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(time, color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Notification Center", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (items.isNotEmpty()) {
                    Box(
                        Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                            .clickable { IosNotificationListener.dismissAll() }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) { Text("Clear", color = Color.White, fontSize = 14.sp) }
                }
            }
            if (items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No Notifications", color = Color.White.copy(alpha = 0.55f), fontSize = 17.sp)
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(groups, key = { it.first().pkg }) { g -> NotifGroup(g, close) }
                }
            }
            var dragSum by remember { mutableIntStateOf(0) }
            Box(
                Modifier.fillMaxWidth().height(56.dp)
                    .pointerInput(Unit) { detectTapGestures { close() } }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(onDragStart = { dragSum = 0 }) { _, dy ->
                            dragSum += dy.toInt()
                            if (dragSum < -40) close()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.width(44.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.6f))) }
        }
    }
}

@Composable
private fun NotifGroup(group: List<NotifItem>, close: () -> Unit) {
    var expanded by remember(group.first().pkg) { mutableStateOf(false) }
    val stacked = group.size > 1 && !expanded
    fun open(n: NotifItem) {
        try {
            n.intent?.send()
        } catch (_: Exception) {
        }
        close()
    }
    Column {
        Box(Modifier.padding(bottom = if (stacked) 14.dp else 0.dp)) {
            if (stacked) {
                for (i in minOf(2, group.size - 1) downTo 1) {
                    Box(
                        Modifier.fillMaxWidth().padding(horizontal = (10 * i).dp).height(64.dp).offset(y = (9 * i).dp)
                            .liquidGlass(RoundedCornerShape(22.dp), strength = 0.6f)
                    )
                }
            }
            NotifCard(group.first(), onOpen = { if (stacked) expanded = true else open(group.first()) }, onDismiss = {
                IosNotificationListener.dismiss(group.first().key)
            })
        }
        if (expanded) {
            group.drop(1).forEach { n ->
                Spacer(Modifier.height(8.dp))
                NotifCard(n, onOpen = { open(n) }, onDismiss = { IosNotificationListener.dismiss(n.key) })
            }
            Text(
                "Show Less", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, start = 8.dp).clickable { expanded = false },
            )
        }
    }
}

@Composable
private fun NotifCard(n: NotifItem, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val off = remember { Animatable(0f) }
    var w by remember { mutableIntStateOf(1) }
    val icon = remember(n.pkg) { IconRenderer.forPackage(ctx, n.pkg, 96) }
    Row(
        Modifier.fillMaxWidth().onSizeChanged { w = it.width.coerceAtLeast(1) }
            .graphicsLayer {
                translationX = off.value
                alpha = 1f - (abs(off.value) / w).coerceIn(0f, 1f) * 0.85f
            }
            .liquidGlass(RoundedCornerShape(22.dp))
            .pointerInput(n.key) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(off.value) > w * 0.35f) {
                                off.animateTo(sign(off.value) * w, tween(160))
                                onDismiss()
                            } else off.animateTo(0f, spring(0.7f, 400f))
                        }
                    },
                    onDragCancel = { scope.launch { off.animateTo(0f) } },
                ) { ch, dx ->
                    ch.consume()
                    scope.launch { off.snapTo(off.value + dx) }
                }
            }
            .clickable { onOpen() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(icon, null, Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.appName.uppercase(), color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, maxLines = 1)
            Text(n.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n.text, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
