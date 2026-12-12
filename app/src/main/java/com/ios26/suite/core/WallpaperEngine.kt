package com.ios26.suite.core

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.ThumbnailUtils
import android.net.Uri
import android.view.WindowManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

class Backdrop(val sharp: ImageBitmap, val blurred: ImageBitmap, val width: Int, val height: Int)

object BackdropProvider {
    val backdrop = MutableStateFlow<Backdrop?>(null)

    fun start(app: Application) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            SuiteStore.settings
                .map { Triple(it.wallpaperIndex, it.wallpaperVersion, (it.glassBlur * 20f).roundToInt()) }
                .distinctUntilChanged()
                .collectLatest { (idx, _, blurStep) ->
                    try {
                        backdrop.value = WallpaperEngine.build(app, idx, blurStep)
                    } catch (_: Throwable) {
                    }
                }
        }
    }
}

object WallpaperEngine {
    val builtinNames = listOf("Aurora", "Sunset", "Ocean", "Lavender", "Forest", "Graphite")

    private val palettes = listOf(
        intArrayOf(0xFF0B1B4D.toInt(), 0xFF1B6CFF.toInt(), 0xFF7A3CFF.toInt(), 0xFF22D3EE.toInt(), 0xFFFF5EA8.toInt()),
        intArrayOf(0xFF2B0B3F.toInt(), 0xFFFF6A3D.toInt(), 0xFFFFB347.toInt(), 0xFFFF3D81.toInt(), 0xFF7A2CFF.toInt()),
        intArrayOf(0xFF021B3A.toInt(), 0xFF0077B6.toInt(), 0xFF00B4D8.toInt(), 0xFF90E0EF.toInt(), 0xFF2A9D8F.toInt()),
        intArrayOf(0xFF1E1147.toInt(), 0xFF8E6BFF.toInt(), 0xFFD6A5FF.toInt(), 0xFFFF9ECF.toInt(), 0xFF5CE1E6.toInt()),
        intArrayOf(0xFF04200F.toInt(), 0xFF1E8449.toInt(), 0xFF58D68D.toInt(), 0xFFB7E34D.toInt(), 0xFF0E6655.toInt()),
        intArrayOf(0xFF0A0A0C.toInt(), 0xFF2C2C34.toInt(), 0xFF55556A.toInt(), 0xFF8E8EA0.toInt(), 0xFF1A1A22.toInt()),
    )

    fun renderBuiltin(index: Int, w: Int, h: Int): Bitmap {
        val p = palettes[index.coerceIn(0, palettes.lastIndex)]
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), p[0], p[1], Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        fun blob(cx: Float, cy: Float, r: Float, color: Int) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG)
            bp.shader = RadialGradient(
                cx, cy, r, intArrayOf(color and 0x00FFFFFF or (0xCC shl 24), color and 0x00FFFFFF),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, bp)
        }
        blob(w * 0.15f, h * 0.18f, max(w, h) * 0.55f, p[2])
        blob(w * 0.95f, h * 0.42f, max(w, h) * 0.50f, p[3])
        blob(w * 0.30f, h * 0.88f, max(w, h) * 0.60f, p[4])
        return bmp
    }

    private fun customFile(ctx: Context) = File(ctx.filesDir, "wallpaper.jpg")

    fun saveCustom(ctx: Context, uri: Uri): Boolean = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (max(opts.outWidth, opts.outHeight) / sample > 3200) sample *= 2
        val decode = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decode) }
        if (bmp == null) false else {
            val longEdge = max(bmp.width, bmp.height)
            val scale = if (longEdge > 1600) 1600f / longEdge else 1f
            val out = if (scale < 1f) {
                Bitmap.createScaledBitmap(bmp, (bmp.width * scale).roundToInt(), (bmp.height * scale).roundToInt(), true)
            } else bmp
            customFile(ctx).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            true
        }
    } catch (_: Exception) {
        false
    }

    private fun loadCustom(ctx: Context, w: Int, h: Int): Bitmap? {
        val f = customFile(ctx)
        if (!f.exists()) return null
        val bmp = BitmapFactory.decodeFile(f.absolutePath) ?: return null
        return ThumbnailUtils.extractThumbnail(bmp, w, h)
    }

    fun build(ctx: Context, index: Int, blurStep: Int): Backdrop {
        val wm = ctx.getSystemService(WindowManager::class.java)
        val b = wm.maximumWindowMetrics.bounds
        val w = (b.width() / 2).coerceAtLeast(360)
        val h = (b.height() / 2).coerceAtLeast(640)
        val sharp = (if (index < 0) loadCustom(ctx, w, h) else null) ?: renderBuiltin(index.coerceAtLeast(0), w, h)
        val blurred = blur(sharp, 3 + (blurStep * 0.45f).roundToInt())
        return Backdrop(sharp.asImageBitmap(), blurred.asImageBitmap(), b.width(), b.height())
    }

    private fun blur(src: Bitmap, radius: Int): Bitmap {
        val sw = (src.width / 4).coerceAtLeast(16)
        val sh = (src.height / 4).coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        var a = IntArray(sw * sh)
        small.getPixels(a, 0, sw, 0, 0, sw, sh)
        var bb = IntArray(sw * sh)
        repeat(3) {
            for (y in 0 until sh) blurLine(a, bb, y * sw, 1, sw, radius)
            for (x in 0 until sw) blurLine(bb, a, x, sw, sh, radius)
        }
        small.setPixels(a, 0, sw, 0, 0, sw, sh)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private fun blurLine(src: IntArray, dst: IntArray, start: Int, stride: Int, n: Int, r: Int) {
        val div = 2 * r + 1
        var sa = 0
        var sr = 0
        var sg = 0
        var sb = 0
        for (i in -r..r) {
            val p = src[start + i.coerceIn(0, n - 1) * stride]
            sa += p ushr 24
            sr += (p shr 16) and 0xFF
            sg += (p shr 8) and 0xFF
            sb += p and 0xFF
        }
        for (i in 0 until n) {
            dst[start + i * stride] =
                ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
            val add = src[start + (i + r + 1).coerceAtMost(n - 1) * stride]
            val sub = src[start + (i - r).coerceAtLeast(0) * stride]
            sa += (add ushr 24) - (sub ushr 24)
            sr += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
            sg += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
            sb += (add and 0xFF) - (sub and 0xFF)
        }
    }
}
