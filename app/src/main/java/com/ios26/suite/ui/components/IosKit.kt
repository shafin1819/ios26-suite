package com.ios26.suite.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.ui.theme.LocalPalette
import com.ios26.suite.ui.theme.Motion
import kotlin.math.roundToInt

@Composable
fun IosScaffold(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPalette.current
    Column(Modifier.fillMaxSize().background(pal.groupedBg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).clickable { onBack() }.padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlyphIcon(Glyph.CHEVRON_LEFT, pal.accent, Modifier.size(22.dp))
                    Text("Back", color = pal.accent, fontSize = 17.sp)
                }
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Text(
                title, color = pal.uiLabel, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            )
            content()
            Spacer(Modifier.height(48.dp))
        }
    }
}

@Composable
fun IosSection(
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pal = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        if (header != null) {
            Text(
                header.uppercase(), color = pal.uiSecondary, fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp)).background(pal.cell),
            content = content,
        )
        if (footer != null) {
            Text(
                footer, color = pal.uiSecondary, fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 6.dp),
            )
        }
    }
}

@Composable
fun IosRow(
    title: String,
    subtitle: String? = null,
    glyph: Glyph? = null,
    glyphBg: Color = Color(0xFF0A84FF),
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val pal = LocalPalette.current
    Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (glyph != null) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(glyphBg),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(glyph, Color.White, Modifier.size(18.dp)) }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = pal.uiLabel, fontSize = 17.sp)
                if (subtitle != null) Text(subtitle, color = pal.uiSecondary, fontSize = 13.sp)
            }
            if (trailing != null) trailing()
            else if (onClick != null) Text("›", color = pal.uiSecondary, fontSize = 22.sp)
        }
        Box(Modifier.fillMaxWidth().padding(start = if (glyph != null) 58.dp else 16.dp).height(0.5.dp).background(pal.separator))
    }
}

@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, Motion.smooth(), label = "sw")
    val bg by animateColorAsState(if (checked) Color(0xFF34C759) else Color(0x66808088), label = "swc")
    Box(
        Modifier.width(51.dp).height(31.dp).clip(CircleShape).background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onChange(!checked) }
            .padding(2.dp)
    ) {
        Box(Modifier.offset(x = offset).size(27.dp).shadow(3.dp, CircleShape).background(Color.White, CircleShape))
    }
}

@Composable
fun IosToggleRow(title: String, checked: Boolean, subtitle: String? = null, glyph: Glyph? = null, glyphBg: Color = Color(0xFF0A84FF), onChange: (Boolean) -> Unit) {
    IosRow(title, subtitle, glyph, glyphBg, trailing = { IosSwitch(checked, onChange) })
}

@Composable
fun IosSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val pal = LocalPalette.current
    var widthPx by remember { mutableIntStateOf(1) }
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    fun at(x: Float) {
        val f = (x / widthPx.toFloat()).coerceIn(0f, 1f)
        onValueChange(range.start + f * (range.endInclusive - range.start))
    }
    Box(
        modifier.fillMaxWidth().height(32.dp).onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); at(change.position.x) } }
            .pointerInput(Unit) { detectTapGestures { at(it.x) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(pal.separator.copy(alpha = 0.5f)))
        Box(Modifier.fillMaxWidth(frac).height(4.dp).clip(CircleShape).background(pal.accent))
        val knobOffset = with(androidx.compose.ui.platform.LocalDensity.current) { (frac * widthPx).toDp() - 14.dp }
        Box(Modifier.offset(x = knobOffset).size(28.dp).shadow(3.dp, CircleShape).background(Color.White, CircleShape))
    }
}

@Composable
fun IosSliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, valueLabel: String, onChange: (Float) -> Unit) {
    val pal = LocalPalette.current
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = pal.uiLabel, fontSize = 17.sp)
                Text(valueLabel, color = pal.uiSecondary, fontSize = 15.sp)
            }
            IosSlider(value, onChange, range)
        }
        Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(pal.separator))
    }
}

@Composable
fun IosSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(9.dp)).background(pal.separator.copy(alpha = 0.35f)).padding(2.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (on) (if (pal.isDark) Color(0xFF636366) else Color.White) else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = pal.uiLabel, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun IosButtonRow(text: String, destructive: Boolean = false, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Column(Modifier.fillMaxWidth().clickable { onClick() }) {
        Text(
            text, color = if (destructive) Color(0xFFFF453A) else pal.accent, fontSize = 17.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        )
        Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(pal.separator))
    }
}

@Composable
fun ColorSwatchRow(colors: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    val pal = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        colors.forEach { c ->
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Color(c))
                    .border(if (c == selected) 2.5.dp else 0.5.dp, if (c == selected) pal.uiLabel else pal.separator, CircleShape)
                    .clickable { onPick(c) }
            )
        }
    }
}

@Composable
fun GlassCircleButton(size: Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size).springPress(onClick = onClick).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

fun Float.fmt(decimals: Int = 0): String = if (decimals == 0) roundToInt().toString() else "%.${decimals}f".format(this)
