package com.ios26.suite.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.ios26.suite.core.SuiteSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import android.graphics.Path as APath

object IconRenderer {
    private val cache = LruCache<String, ImageBitmap>(400)

    fun invalidate() = cache.evictAll()

    fun forApp(e: AppEntry, s: SuiteSettings, sizePx: Int): ImageBitmap {
        val key = "${e.key}|${s.iconShape}|${s.tintedIcons}|${s.tintColor}|$sizePx"
        cache.get(key)?.let { return it }
        val bmp = render(e.info.getBadgedIcon(0), s.iconShape, s.tintedIcons, s.tintColor, sizePx).asImageBitmap()
        cache.put(key, bmp)
        return bmp
    }

    fun forPackage(ctx: Context, pkg: String, sizePx: Int = 128): ImageBitmap {
        val key = "pkg|$pkg|$sizePx"
        cache.get(key)?.let { return it }
        val d = try {
            ctx.packageManager.getApplicationIcon(pkg)
        } catch (_: Exception) {
            ctx.packageManager.defaultActivityIcon
        }
        val bmp = render(d, "squircle", false, 0, sizePx).asImageBitmap()
        cache.put(key, bmp)
        return bmp
    }

    private fun shapePath(shape: String, s: Float): APath {
        val p = APath()
        when (shape) {
            "circle" -> p.addCircle(s / 2, s / 2, s / 2, APath.Direction.CW)
            "rounded" -> p.addRoundRect(0f, 0f, s, s, s * 0.22f, s * 0.22f, APath.Direction.CW)
            else -> {
                val r = s / 2f
                val steps = 160
                val e = 2.0 / 5.0
                for (i in 0..steps) {
                    val t = 2.0 * PI * i / steps
                    val c = cos(t)
                    val sn = sin(t)
                    val x = r + r * sign(c).toFloat() * abs(c).pow(e).toFloat()
                    val y = r + r * sign(sn).toFloat() * abs(sn).pow(e).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
        }
        return p
    }

    fun render(d: Drawable, shape: String, tinted: Boolean, tint: Int, px: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.save()
        c.clipPath(shapePath(shape, px.toFloat()))
        val tintBg = blend(tint, 0xFF000000.toInt(), 0.62f)
        var usedMono = false
        if (d is AdaptiveIconDrawable) {
            val inset = (px * 0.25f).toInt()
            fun layer(l: Drawable?) {
                if (l == null) return
                l.setBounds(-inset, -inset, px + inset, px + inset)
                l.draw(c)
            }
            val mono = if (tinted && Build.VERSION.SDK_INT >= 33) d.monochrome else null
            if (mono != null) {
                usedMono = true
                c.drawColor(tintBg)
                mono.colorFilter = PorterDuffColorFilter(0xFFFFFFFF.toInt(), PorterDuff.Mode.SRC_IN)
                layer(mono)
            } else {
                layer(d.background)
                layer(d.foreground)
            }
        } else {
            c.drawColor(if (tinted) tintBg else 0xFFF2F2F7.toInt())
            val i = (px * 0.14f).toInt()
            d.setBounds(i, i, px - i, px - i)
            d.draw(c)
        }
        c.restore()
        if (tinted && !usedMono) {
            val gray = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            Canvas(gray).drawBitmap(out, 0f, 0f, p)
            Canvas(gray).drawColor((tint and 0x00FFFFFF) or (0x70 shl 24), PorterDuff.Mode.SRC_ATOP)
            return gray
        }
        return out
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = (((a shr shift) and 0xFF) * (1 - t) + ((b shr shift) and 0xFF) * t).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
