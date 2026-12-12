package com.ios26.suite.lock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.Bus
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.NotifItem
import com.ios26.suite.core.Permissions
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.SystemControls
import com.ios26.suite.ui.components.Glyph
import com.ios26.suite.ui.components.GlyphIcon
import com.ios26.suite.ui.components.WallpaperImage
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

@Composable
fun LockScreenUi(
    fp: StateFlow<FpState>,
    onBiometric: () -> Unit,
    onUnlocked: () -> Unit,
    onCamera: () -> Unit,
) {
    val ctx = LocalContext.current
    val s by SuiteStore.settings.collectAsState()
    val notifs by Bus.notifications.collectAsState()
    val fpState by fp.collectAsState()
    val torch by SystemControls.torchOn.collectAsState()
    var showKeypad by remember { mutableStateOf(false) }
    var failCount by remember { mutableStateOf(0) }
    var lockedUntil by remember { mutableLongStateOf(0L) }
    val pinSet = remember { PasscodeStore.isSet(ctx) }
    val kp by animateFloatAsState(if (showKeypad) 1f else 0f, spring(0.85f, 260f), label = "keypad")
    val biometricAvailable = s.useBiometric && Permissions.biometricReady(ctx) && pinSet

    fun requestUnlock() {
        if (!pinSet) {
            onUnlocked()
        } else {
            showKeypad = true
        }
    }

    BackHandler(enabled = showKeypad) { showKeypad = false }
    LaunchedEffect(showKeypad) {
        if (showKeypad && biometricAvailable) onBiometric()
    }

    val screenH = LocalConfiguration.current.screenHeightDp
    val density = LocalDensity.current

    Box(
        Modifier.fillMaxSize()
            .pointerInput(showKeypad) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -140.dp.toPx() && !showKeypad) requestUnlock()
                        else if (total > 140.dp.toPx() && showKeypad) showKeypad = false
                    },
                ) { _, dy -> total += dy }
            }
    ) {
        WallpaperImage(blurAlpha = kp)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f + 0.22f * kp)))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .graphicsLayer { alpha = 1f - kp; scaleX = 1f - 0.06f * kp; scaleY = 1f - 0.06f * kp }
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(62.dp))
            Text(dateText(), color = Color.White.copy(alpha = 0.92f), fontSize = 20.sp, fontWeight = FontWeight.Medium)
            DepthClock(s, Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(6.dp))
            LockPills()
            Spacer(Modifier.height(20.dp))
            LockWidgetsRow()
            Spacer(Modifier.height(18.dp))
            LockNotificationStack(notifs, onTap = { n: NotifItem ->
                LockCoordinator.pendingAfterUnlock = n.intent
                requestUnlock()
            })
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                QuickButton(Glyph.FLASHLIGHT, torch) { SystemControls.toggleTorch(ctx) }
                QuickButton(Glyph.CAMERA, false) { onCamera() }
            }
        }

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .graphicsLayer { alpha = kp; translationY = (1f - kp) * 120f }
                .padding(top = 70.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showKeypad) {
                val now = System.currentTimeMillis()
                val waiting = now < lockedUntil
                PasscodeKeypad(
                    title = "Enter Passcode",
                    subtitle = if (waiting) "Try again in ${((lockedUntil - now) / 1000 + 1)}s" else null,
                    length = PasscodeStore.length(ctx),
                    showEmergency = true,
                    onCancel = { showKeypad = false },
                    onComplete = { pin ->
                        if (System.currentTimeMillis() < lockedUntil) PinResult.Rejected
                        else if (PasscodeStore.verify(ctx, pin)) {
                            onUnlocked()
                            PinResult.Accepted
                        } else {
                            failCount++
                            if (failCount >= 5) lockedUntil = System.currentTimeMillis() + 30_000L * (failCount - 4)
                            PinResult.Rejected
                        }
                    },
                )
            }
        }

        if (s.useBiometric && pinSet && Permissions.biometricReady(ctx)) {
            val sizePx = with(density) { (s.fpSizeDp * 2f).dp.roundToPx() }
            val widthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
            val heightPx = with(density) { screenH.dp.roundToPx() }
            FingerprintIcon(
                variant = s.fpVariant, state = fpState, sizeDp = s.fpSizeDp,
                onClick = { Haptics.click(); onBiometric() },
                modifier = Modifier.offset {
                    IntOffset((s.fpX * widthPx - sizePx / 2f).roundToInt(), (s.fpY * heightPx - sizePx / 2f).roundToInt())
                },
            )
        }

        Box(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp)
                .width(134.dp).height(5.dp).background(Color.White.copy(alpha = 0.85f), CircleShape)
        )
    }
}

@Composable
private fun QuickButton(glyph: Glyph, active: Boolean, onActivate: () -> Unit) {
    val ctx = LocalContext.current
    Box(
        Modifier.size(54.dp)
            .liquidGlass(CircleShape, tint = if (active) Color.White.copy(alpha = 0.85f) else null)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    Haptics.tick()
                    val released = withTimeoutOrNull(320) { tryAwaitRelease() }
                    if (released == null) {
                        Haptics.heavy()
                        onActivate()
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, if (active) Color.Black.copy(alpha = 0.75f) else Color.White, Modifier.size(24.dp)) }
}
