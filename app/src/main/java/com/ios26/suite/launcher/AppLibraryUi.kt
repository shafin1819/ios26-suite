package com.ios26.suite.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ios26.suite.core.SuiteSettings
import com.ios26.suite.ui.theme.liquidGlass
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun LibraryIcon(
    entry: AppEntry,
    s: SuiteSettings,
    sizeDp: Float,
    showLabel: Boolean,
    onLaunch: (AppEntry, Rect, ImageBitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val px = with(density) { (sizeDp * 1.6f).dp.roundToPx() }
    val bmp = remember(entry.key, s.iconShape, s.tintedIcons, s.tintColor, px) { IconRenderer.forApp(entry, s, px) }
    var rect by remember { mutableStateOf(Rect.Zero) }
    Column(
        modifier.pointerInput(entry.key) { detectTapGestures { onLaunch(entry, rect, bmp) } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(bmp, null, Modifier.size(sizeDp.dp).onGloballyPositioned { rect = it.boundsInRoot() })
        if (showLabel) {
            Text(
                entry.label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = TextStyle(color = Color.White, fontSize = 11.sp),
                modifier = Modifier.padding(top = 4.dp).width((sizeDp + 12f).dp),
            )
        }
    }
}

@Composable
fun AppLibraryUi(
    apps: List<AppEntry>,
    s: SuiteSettings,
    onLaunch: (AppEntry, Rect, ImageBitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var openCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember(apps) { apps.groupBy { it.category }.toList().sortedBy { it.first } }

    BackHandler(enabled = openCategory != null) { openCategory = null }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().height(44.dp)
                    .liquidGlass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("App Library", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        inner()
                    },
                )
            }
            if (query.isNotBlank()) {
                val hits = remember(query, apps) { apps.filter { it.label.contains(query, ignoreCase = true) } }
                LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(hits, key = { it.key }) { e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LibraryIcon(e, s, 44f, false, onLaunch)
                            Spacer(Modifier.width(14.dp))
                            Text(e.label, color = Color.White, fontSize = 17.sp)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(categories, key = { it.first }) { (name, list) ->
                        Column {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).liquidGlass(RoundedCornerShape(26.dp))
                                    .clickable { openCategory = name }.padding(14.dp),
                            ) {
                                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                                    list.take(4).chunked(2).forEach { row ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            row.forEach { LibraryIcon(it, s, 42f, false, onLaunch) }
                                        }
                                    }
                                }
                            }
                            Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                        }
                    }
                }
            }
        }
        val cat = openCategory
        if (cat != null) {
            val list = categories.firstOrNull { it.first == cat }?.second.orEmpty()
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable { openCategory = null },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier.padding(20.dp).fillMaxWidth().liquidGlass(RoundedCornerShape(34.dp)).clickable(enabled = false) {}.padding(18.dp),
                ) {
                    Text(cat, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 12.dp))
                    LazyVerticalGrid(
                        GridCells.Fixed(4),
                        modifier = Modifier.height(360.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(list, key = { it.key }) { e -> LibraryIcon(e, s, 52f, true, onLaunch) }
                    }
                }
            }
        }
    }
}
