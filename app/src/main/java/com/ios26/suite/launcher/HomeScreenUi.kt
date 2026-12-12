package com.ios26.suite.launcher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.ios26.suite.core.Bus
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.SuiteSettings
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.SystemControls
import com.ios26.suite.ui.components.WallpaperImage
import com.ios26.suite.ui.theme.liquidGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class DragController {
    var item by mutableStateOf<HomeItem?>(null)
    var from by mutableStateOf<Slot?>(null)
    var pos by mutableStateOf(Offset.Zero)
    var travel by mutableFloatStateOf(0f)
    val active: Boolean get() = item != null

    fun begin(i: HomeItem, s: Slot, p: Offset) {
        item = i
        from = s
        pos = p
        travel = 0f
    }

    fun move(d: Offset) {
        pos += d
        travel += d.getDistance()
    }

    fun clear() {
        item = null
        from = null
    }
}

private class DropTarget(val slot: Slot, val merge: Boolean, val rect: Rect)
private class LaunchInfo(val rect: Rect, val bmp: ImageBitmap)
private class MenuState(val item: HomeItem, val slot: Slot, val anchor: Offset)
private class MenuAction(val label: String, val destructive: Boolean = false, val run: () -> Unit)

private class HomeEnv(
    val s: SuiteSettings,
    val appMap: Map<String, AppEntry>,
    val editing: Boolean,
    val drag: DragController,
    val jiggle: androidx.compose.runtime.State<Float>,
    val onTap: (HomeItem, Rect, ImageBitmap?) -> Unit,
    val onRemove: (HomeItem, Slot) -> Unit,
    val onDragEnd: () -> Unit,
)

@Composable
fun LauncherRoot() {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val s by SuiteStore.settings.collectAsState()
    val layout by LauncherModel.layout.collectAsState()
    val apps by AppRepository.apps.collectAsState()
    val appMap = remember(apps) { apps.associateBy { it.key } }
    val scope = rememberCoroutineScope()
    val pagesCount = layout.pages.size
    val pager = rememberPagerState(pageCount = { pagesCount + 1 })
    var editing by remember { mutableStateOf(false) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf<MenuState?>(null) }
    var renaming by remember { mutableStateOf<FolderItem?>(null) }
    val drag = remember { DragController() }
    var gridBounds by remember { mutableStateOf(Rect.Zero) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var launchInfo by remember { mutableStateOf<LaunchInfo?>(null) }
    val launchP = remember { Animatable(0f) }
    var sawPause by remember { mutableStateOf(false) }
    val lockP = remember { Animatable(0f) }
    val jiggle = remember { mutableFloatStateOf(0f) }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val reserve = bottomInset + 150.dp

    LaunchedEffect(apps, s.gridCols, s.gridRows) {
        if (apps.isNotEmpty()) LauncherModel.reconcile(apps, s.gridCols * s.gridRows, AppRepository.defaultDockPackages(ctx))
    }
    LaunchedEffect(Unit) {
        Bus.homePressed.collect {
            editing = false
            openFolderId = null
            menu = null
            pager.animateScrollToPage(0)
        }
    }
    LaunchedEffect(editing) {
        if (editing) {
            val a = Animatable(-1.4f)
            while (true) {
                a.animateTo(1.4f, tween(110, easing = LinearEasing)) { jiggle.floatValue = value }
                a.animateTo(-1.4f, tween(110, easing = LinearEasing)) { jiggle.floatValue = value }
            }
        } else jiggle.floatValue = 0f
    }

    BackHandler {
        when {
            menu != null -> menu = null
            renaming != null -> renaming = null
            openFolderId != null -> openFolderId = null
            editing -> editing = false
            pager.currentPage != 0 -> scope.launch { pager.animateScrollToPage(0) }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { sawPause = true }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (launchInfo != null && sawPause) {
            scope.launch {
                launchP.animateTo(0f, spring(0.82f, 300f))
                launchInfo = null
            }
        }
    }

    fun startLaunch(entry: AppEntry, rect: Rect, bmp: ImageBitmap) {
        if (launchInfo != null) return
        launchInfo = LaunchInfo(rect, bmp)
        sawPause = false
        scope.launch {
            launchP.snapTo(0f)
            launch { launchP.animateTo(1f, spring(0.86f, 320f)) }
            delay(130)
            AppRepository.launch(ctx, entry, rect.toAndroidRect(), true)
            delay(900)
            if (!sawPause && launchInfo != null) {
                launchP.animateTo(0f, spring(0.82f, 300f))
                launchInfo = null
            }
        }
    }

    fun findFolder(id: String): FolderItem? =
        (layout.pages.flatten() + layout.dock).firstOrNull { it.id == id } as? FolderItem

    fun cellIndexAt(p: Offset): Triple<Int, Int, Int>? {
        if (gridBounds == Rect.Zero || !gridBounds.contains(p)) return null
        val cw = gridBounds.width / s.gridCols
        val ch = gridBounds.height / s.gridRows
        val col = ((p.x - gridBounds.left) / cw).toInt().coerceIn(0, s.gridCols - 1)
        val row = ((p.y - gridBounds.top) / ch).toInt().coerceIn(0, s.gridRows - 1)
        return Triple(col, row, row * s.gridCols + col)
    }

    fun computeTarget(): DropTarget? {
        val dragged = drag.item ?: return null
        val p = drag.pos
        if (dockBounds != Rect.Zero && dockBounds.contains(p)) {
            val w = dockBounds.width / 4f
            val idx = ((p.x - dockBounds.left) / w).toInt().coerceIn(0, 3)
            val existing = layout.dock.getOrNull(idx)
            val cx = dockBounds.left + w * (idx + 0.5f)
            val merge = existing != null && dragged is AppItem && existing.id != dragged.id && abs(p.x - cx) < w * 0.28f
            return DropTarget(
                Slot(true, 0, idx.coerceAtMost(layout.dock.size)), merge,
                Rect(dockBounds.left + w * idx, dockBounds.top, dockBounds.left + w * (idx + 1), dockBounds.bottom),
            )
        }
        val cell = cellIndexAt(p)
        if (cell != null && pager.currentPage < pagesCount) {
            val (col, row, idx) = cell
            val cw = gridBounds.width / s.gridCols
            val ch = gridBounds.height / s.gridRows
            val page = layout.pages[pager.currentPage]
            val existing = page.getOrNull(idx)
            val cx = gridBounds.left + cw * (col + 0.5f)
            val cy = gridBounds.top + ch * (row + 0.5f)
            val merge = existing != null && dragged is AppItem && existing.id != dragged.id &&
                abs(p.x - cx) < cw * 0.26f && abs(p.y - cy) < ch * 0.26f
            return DropTarget(
                Slot(false, pager.currentPage, idx.coerceAtMost(page.size)), merge,
                Rect(gridBounds.left + cw * col, gridBounds.top + ch * row, gridBounds.left + cw * (col + 1), gridBounds.top + ch * (row + 1)),
            )
        }
        return null
    }

    fun finishDrag() {
        val item = drag.item
        val from = drag.from
        if (item == null || from == null) {
            drag.clear()
            return
        }
        val travelled = drag.travel
        val t = computeTarget()
        val anchor = drag.pos
        drag.clear()
        if (travelled < with(density) { 10.dp.toPx() }) {
            menu = MenuState(item, from, anchor)
            return
        }
        if (t != null) {
            if (t.merge) LauncherModel.mergeIntoFolder(from, t.slot) else LauncherModel.move(from, t.slot)
            editing = true
        }
    }

    fun isOccupied(pos: Offset): Boolean {
        if (dockBounds != Rect.Zero && dockBounds.contains(pos)) return true
        val cell = cellIndexAt(pos) ?: return false
        if (pager.currentPage >= pagesCount) return false
        return layout.pages[pager.currentPage].getOrNull(cell.third) != null
    }

    fun triggerLock() {
        scope.launch {
            lockP.animateTo(1f, tween(230))
            if (!SystemControls.lockNow(ctx)) {
                Toast.makeText(ctx, "Enable the Accessibility service or Device Admin first", Toast.LENGTH_LONG).show()
            }
            delay(500)
            lockP.snapTo(0f)
        }
    }

    val sNow = rememberUpdatedState(s)
    val editingNow = rememberUpdatedState(editing)
    val occupiedNow = rememberUpdatedState<(Offset) -> Boolean> { isOccupied(it) }
    val lockNow = rememberUpdatedState<() -> Unit> { triggerLock() }
    val inZoneNow = rememberUpdatedState<(Offset) -> Boolean> { p ->
        val zone = with(density) { sNow.value.lockZoneHeightDp.dp.toPx() }
        gridBounds != Rect.Zero && p.y in (gridBounds.bottom - zone)..(gridBounds.bottom + 80f)
    }

    val edge = if (!drag.active || gridBounds == Rect.Zero) 0 else when {
        drag.pos.x < gridBounds.left + with(density) { 36.dp.toPx() } -> -1
        drag.pos.x > gridBounds.right - with(density) { 36.dp.toPx() } -> 1
        else -> 0
    }
    LaunchedEffect(drag.active, edge, pager.currentPage) {
        if (drag.active && edge != 0) {
            delay(650)
            val target = (pager.currentPage + edge).coerceIn(0, (pagesCount - 1).coerceAtLeast(0))
            if (target != pager.currentPage) pager.animateScrollToPage(target)
        }
    }

    val libraryProgress = (pager.currentPage + pager.currentPageOffsetFraction - (pagesCount - 1)).coerceIn(0f, 1f)
    val env = HomeEnv(
        s = s, appMap = appMap, editing = editing, drag = drag, jiggle = jiggle,
        onTap = { item, rect, bmp ->
            if (!editing) {
                when (item) {
                    is AppItem -> appMap[item.key]?.let { e -> if (bmp != null) startLaunch(e, rect, bmp) }
                    is FolderItem -> openFolderId = item.fid
                }
            }
        },
        onRemove = { item, slot ->
            LauncherModel.removeFromHome(slot)
            if (item is FolderItem && openFolderId == item.fid) openFolderId = null
        },
        onDragEnd = { finishDrag() },
    )

    Box(
        Modifier.fillMaxSize().onSizeChanged { rootSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val cfg = sNow.value
                    if (!cfg.swipeUpLock || editingNow.value) return@awaitEachGesture
                    val startOk = if (cfg.lockZoneMode == "zone") inZoneNow.value(down.position) else !occupiedNow.value(down.position)
                    if (!startOk) return@awaitEachGesture
                    val threshold = 130.dp.toPx()
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val dy = ch.position.y - down.position.y
                        val dx = ch.position.x - down.position.x
                        if (dy < -threshold && abs(dx) < abs(dy) * 0.6f) {
                            lockNow.value()
                            break
                        }
                    }
                }
            }
    ) {
        WallpaperImage(
            blurAlpha = libraryProgress * 0.9f, scale = 1.1f,
            offsetX = -(pager.currentPage + pager.currentPageOffsetFraction) * with(density) { 22.dp.toPx() },
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (s.theme == "light") 0.02f else 0.16f)))

        // Invisible reference box: measures the grid area in root coordinates without pager offsets.
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(bottom = reserve)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .onGloballyPositioned { gridBounds = it.boundsInRoot() }
        )

        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val k = 1f + 0.08f * launchP.value - 0.05f * lockP.value
                scaleX = k
                scaleY = k
                alpha = 1f - 0.9f * launchP.value.coerceIn(0f, 1f)
            }
        ) {
            HorizontalPager(
                state = pager, modifier = Modifier.fillMaxSize(), userScrollEnabled = !drag.active, beyondViewportPageCount = 1,
            ) { page ->
                if (page < pagesCount) {
                    HomePage(layout.pages[page], page, env, reserve)
                } else {
                    AppLibraryUi(apps, s, onLaunch = { e, r, b -> startLaunch(e, r, b) })
                }
            }

            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 126.dp).graphicsLayer { alpha = 1f - libraryProgress },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(pagesCount + 1) { i ->
                    val on = i == pager.currentPage
                    Box(Modifier.size(7.dp).background(Color.White.copy(alpha = if (on) 0.95f else 0.38f), CircleShape))
                }
            }

            BoxWithConstraints(
                Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bottomInset + 14.dp)
                    .fillMaxWidth().height(94.dp).graphicsLayer { alpha = 1f - libraryProgress; translationY = libraryProgress * 160f }
                    .liquidGlass(RoundedCornerShape(34.dp))
                    .onGloballyPositioned { dockBounds = it.boundsInRoot() }
            ) {
                val slotW = maxWidth / 4
                layout.dock.forEachIndexed { i, item ->
                    Box(Modifier.offset(x = slotW * i).size(slotW, 94.dp)) {
                        HomeIcon(item, Slot(true, 0, i), env, showLabel = false)
                    }
                }
            }

            if (editing) {
                Box(
                    Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.statusBars).padding(12.dp)
                        .clip(CircleShape).background(Color.White.copy(alpha = 0.25f)).clickable { editing = false }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) { Text("Done", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        // Drop target highlight and the dragged icon ghost.
        if (drag.active) {
            val t = computeTarget()
            if (t != null) {
                val r = t.rect
                Box(
                    Modifier.offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }
                        .size(with(density) { r.width.toDp() }, with(density) { r.height.toDp() })
                        .background(Color.White.copy(alpha = if (t.merge) 0.28f else 0.12f), RoundedCornerShape(if (t.merge) 28.dp else 20.dp))
                )
            }
            val item = drag.item
            if (item != null) {
                val sizePx = with(density) { s.iconSizeDp.dp.toPx() }
                Box(
                    Modifier.offset { IntOffset((drag.pos.x - sizePx / 2).roundToInt(), (drag.pos.y - sizePx / 2).roundToInt()) }
                        .size(s.iconSizeDp.dp).graphicsLayer { scaleX = 1.15f; scaleY = 1.15f; alpha = 0.95f }
                ) { ItemImage(item, env, s.iconSizeDp.dp) }
            }
        }

        val folder = openFolderId?.let { findFolder(it) }
        if (folder != null) {
            FolderOverlay(
                folder, appMap, s,
                onClose = { openFolderId = null },
                onLaunch = { e, r, b -> openFolderId = null; startLaunch(e, r, b) },
                onRename = { renaming = folder },
                onRemoveKey = { key -> LauncherModel.removeFromFolder(folder.fid, key) },
            )
        }

        menu?.let { m ->
            val actions = menuActions(
                m, appMap, ctx,
                onEdit = { editing = true },
                onRename = { f -> renaming = f },
            )
            QuickMenu(m.anchor, actions, onDismiss = { menu = null })
        }

        launchInfo?.let { li ->
            val p = launchP.value
            val sw = rootSize.width.toFloat()
            val sh = rootSize.height.toFloat()
            val l = lerp(li.rect.left, 0f, p)
            val t = lerp(li.rect.top, 0f, p)
            val w = lerp(li.rect.width, sw, p)
            val h = lerp(li.rect.height, sh, p)
            Box(
                Modifier.offset { IntOffset(l.roundToInt(), t.roundToInt()) }
                    .size(with(density) { w.toDp() }, with(density) { h.toDp() })
                    .clip(RoundedCornerShape(lerp(14f, 0f, p.coerceIn(0f, 1f)).dp))
                    .background(Color.Black)
            ) {
                Image(
                    li.bmp, null,
                    Modifier.fillMaxSize().graphicsLayer { alpha = 1f - p.coerceIn(0f, 1f) * 0.75f },
                    contentScale = ContentScale.Crop,
                )
            }
        }

        if (lockP.value > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = lockP.value * 0.92f }.background(Color.Black))
        }
    }

    val ren = renaming
    if (ren != null) {
        var text by remember(ren.fid) { mutableStateOf(ren.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename Folder") },
            text = { TextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    LauncherModel.renameFolder(ren.fid, text)
                    renaming = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
}

private fun menuActions(
    m: MenuState,
    appMap: Map<String, AppEntry>,
    ctx: android.content.Context,
    onEdit: () -> Unit,
    onRename: (FolderItem) -> Unit,
): List<MenuAction> = when (val item = m.item) {
    is AppItem -> {
        val e = appMap[item.key]
        listOfNotNull(
            MenuAction("Edit Home Screen", run = onEdit),
            e?.let { MenuAction("App Info") { AppRepository.openAppInfo(ctx, it) } },
            MenuAction("Remove from Home Screen", true) { LauncherModel.removeFromHome(m.slot) },
            e?.let { MenuAction("Uninstall App", true) { AppRepository.uninstall(ctx, it) } },
        )
    }
    is FolderItem -> listOf(
        MenuAction("Rename") { onRename(item) },
        MenuAction("Edit Home Screen", run = onEdit),
        MenuAction("Remove Folder", true) { LauncherModel.removeFromHome(m.slot) },
    )
}

@Composable
private fun QuickMenu(anchor: Offset, actions: List<MenuAction>, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val w = with(density) { 232.dp.toPx() }
    val screenW = with(density) { cfg.screenWidthDp.dp.toPx() }
    val screenH = with(density) { cfg.screenHeightDp.dp.toPx() }
    val x = (anchor.x - w / 2).coerceIn(with(density) { 12.dp.toPx() }, screenW - w - with(density) { 12.dp.toPx() })
    val menuH = with(density) { (actions.size * 46 + 8).dp.toPx() }
    val y = (anchor.y + with(density) { 44.dp.toPx() }).coerceAtMost(screenH - menuH - with(density) { 24.dp.toPx() })
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)).pointerInput(Unit) { detectTapGestures { onDismiss() } }) {
        Column(
            Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }.width(232.dp)
                .liquidGlass(RoundedCornerShape(20.dp)).padding(vertical = 4.dp)
        ) {
            actions.forEach { a ->
                Box(
                    Modifier.fillMaxWidth().height(46.dp)
                        .clickable { Haptics.tick(); onDismiss(); a.run() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(a.label, color = if (a.destructive) Color(0xFFFF453A) else Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun HomePage(items: List<HomeItem>, pageIndex: Int, env: HomeEnv, reserve: Dp) {
    val s = env.s
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(bottom = reserve)) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            val cellW = maxWidth / s.gridCols
            val cellH = maxHeight / s.gridRows
            items.forEachIndexed { i, item ->
                val col = i % s.gridCols
                val row = i / s.gridCols
                if (row < s.gridRows) {
                    Box(Modifier.offset(x = cellW * col, y = cellH * row).size(cellW, cellH)) {
                        HomeIcon(item, Slot(false, pageIndex, i), env, showLabel = s.showLabels)
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemImage(item: HomeItem, env: HomeEnv, size: Dp) {
    val density = LocalDensity.current
    val px = with(density) { (size.value * 1.6f).dp.roundToPx() }
    when (item) {
        is AppItem -> {
            val e = env.appMap[item.key]
            if (e != null) {
                val bmp = remember(e.key, env.s.iconShape, env.s.tintedIcons, env.s.tintColor, px) { IconRenderer.forApp(e, env.s, px) }
                Image(bmp, null, Modifier.size(size))
            } else Box(Modifier.size(size))
        }
        is FolderItem -> FolderTile(item, env, size)
    }
}

@Composable
private fun FolderTile(folder: FolderItem, env: HomeEnv, size: Dp) {
    val inner = size * 0.26f
    Box(Modifier.size(size).liquidGlass(RoundedCornerShape(size * 0.24f)).padding(size * 0.08f)) {
        val density = LocalDensity.current
        val px = with(density) { (inner.value * 1.6f).dp.roundToPx() }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            folder.keys.take(9).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { k ->
                        val e = env.appMap[k]
                        if (e != null) {
                            val bmp = remember(e.key, env.s.iconShape, env.s.tintedIcons, env.s.tintColor, px) { IconRenderer.forApp(e, env.s, px) }
                            Image(bmp, null, Modifier.size(inner))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeIcon(item: HomeItem, slot: Slot, env: HomeEnv, showLabel: Boolean) {
    val s = env.s
    val density = LocalDensity.current
    val dragging = env.drag.item?.id == item.id
    var rootPos by remember { mutableStateOf(Offset.Zero) }
    var iconRect by remember { mutableStateOf(Rect.Zero) }
    val label = when (item) {
        is AppItem -> env.appMap[item.key]?.label.orEmpty()
        is FolderItem -> item.name
    }
    val sign = if (item.id.hashCode() % 2 == 0) 1f else -1f
    val sizeDp = s.iconSizeDp.dp
    val px = with(density) { (sizeDp.value * 1.6f).dp.roundToPx() }
    Column(
        Modifier.fillMaxSize()
            .onGloballyPositioned { rootPos = it.positionInRoot() }
            .graphicsLayer {
                alpha = if (dragging) 0.25f else 1f
                rotationZ = if (env.editing) env.jiggle.value * sign else 0f
            }
            .pointerInput(item.id, slot) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { off ->
                        Haptics.click()
                        env.drag.begin(item, slot, rootPos + off)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        env.drag.move(amount)
                    },
                    onDragEnd = { env.onDragEnd() },
                    onDragCancel = { env.drag.clear() },
                )
            }
            .pointerInput(item.id, env.editing) {
                detectTapGestures(onTap = {
                    val bmp = (item as? AppItem)?.let { a ->
                        env.appMap[a.key]?.let { e -> IconRenderer.forApp(e, s, px) }
                    }
                    env.onTap(item, iconRect, bmp)
                })
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(sizeDp).onGloballyPositioned { iconRect = it.boundsInRoot() }) {
            ItemImage(item, env, sizeDp)
            if (env.editing) {
                Box(
                    Modifier.align(Alignment.TopStart).offset((-6).dp, (-6).dp).size(22.dp)
                        .background(Color(0xFF8E8E93), CircleShape)
                        .clickable { env.onRemove(item, slot) },
                    contentAlignment = Alignment.Center,
                ) { Text("−", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
        if (showLabel) {
            Text(
                label, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = TextStyle(color = Color.White, fontSize = 11.sp, shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1f), 3f)),
                modifier = Modifier.padding(top = 5.dp).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FolderOverlay(
    folder: FolderItem,
    appMap: Map<String, AppEntry>,
    s: SuiteSettings,
    onClose: () -> Unit,
    onLaunch: (AppEntry, Rect, ImageBitmap) -> Unit,
    onRename: () -> Unit,
    onRemoveKey: (String) -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val sc by animateFloatAsState(if (shown) 1f else 0.6f, spring(0.72f, 380f), label = "folder")
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f * sc.coerceIn(0f, 1f)))
            .pointerInput(Unit) { detectTapGestures { onClose() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.graphicsLayer { scaleX = sc; scaleY = sc; alpha = sc.coerceIn(0f, 1f) }
                .padding(horizontal = 24.dp).fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures { } },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(folder.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onRename() })
                Text(if (edit) "Done" else "Edit", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, modifier = Modifier.clickable { edit = !edit })
            }
            Box(Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(36.dp)).padding(20.dp)) {
                LazyVerticalGrid(
                    GridCells.Fixed(3),
                    modifier = Modifier.height(((folder.keys.size + 2) / 3 * 104).coerceAtMost(330).dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(folder.keys, key = { it }) { key ->
                        val e = appMap[key]
                        if (e != null) {
                            Box {
                                LibraryIcon(e, s, 58f, true, onLaunch)
                                if (edit) {
                                    Box(
                                        Modifier.align(Alignment.TopStart).size(22.dp).background(Color(0xFF8E8E93), CircleShape)
                                            .clickable { onRemoveKey(key) },
                                        contentAlignment = Alignment.Center,
                                    ) { Text("−", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
