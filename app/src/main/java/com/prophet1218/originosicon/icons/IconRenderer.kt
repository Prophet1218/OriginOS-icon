package com.prophet1218.originosicon.icons

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.palette.graphics.Palette
import kotlin.math.roundToInt

/**
 * Draws one app icon in one of the [IconStyle]s. Everything is plain Canvas drawing so the
 * result can be used for shortcuts, widgets and exported themes alike.
 */
object IconRenderer {

    const val DEFAULT_SIZE = 192

    fun render(
        context: Context,
        source: Drawable,
        style: IconStyle,
        scalePercent: Int,
        size: Int = DEFAULT_SIZE,
        sourceIsPackIcon: Boolean = false,
    ): Bitmap {
        val scale = scalePercent / 100f
        return when (style) {
            IconStyle.MATERIAL_YOU -> materialYou(context, source, scale, size)
            IconStyle.DOT_MATRIX -> dotMatrix(source, scale, size)
            IconStyle.FULL_COLOR -> fullColor(source, scale, size, sourceIsPackIcon)
            IconStyle.GLASS -> glass(source, scale, size)
            IconStyle.AMOLED -> amoled(source, scale, size)
            IconStyle.COLOR_CUSHION -> cushion(source, scale, size)
        }
    }

    // ---------------------------------------------------------------- shapes

    /** OriginOS squircle: a superellipse |x|^n + |y|^n = 1 with n = 4.2, like the system icons. */
    fun shapePath(size: Float, inset: Float = 0f): Path {
        val p = Path()
        val r = (size - 2 * inset) / 2f
        val c = size / 2f
        val n = 4.2
        val steps = 160
        for (i in 0..steps) {
            val t = 2.0 * Math.PI * i / steps
            val ct = kotlin.math.cos(t)
            val st = kotlin.math.sin(t)
            val x = c + r * (Math.signum(ct) * Math.pow(kotlin.math.abs(ct), 2.0 / n)).toFloat()
            val y = c + r * (Math.signum(st) * Math.pow(kotlin.math.abs(st), 2.0 / n)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
    }

    // ---------------------------------------------------------------- layers

    /** The icon as the app shows it, filling a size×size square (adaptive icons unclipped). */
    private fun fullSquare(source: Drawable, size: Int): Bitmap {
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        if (source is AdaptiveIconDrawable) {
            val inset = size / 4
            val bounds = Rect(-inset, -inset, size + inset, size + inset)
            source.background?.let { it.bounds = bounds; it.draw(c) }
            source.foreground?.let { it.bounds = bounds; it.draw(c) }
        } else {
            source.setBounds(0, 0, size, size)
            source.draw(c)
        }
        return bmp
    }

    /** Only the foreground glyph (transparent around it), centred in a size×size square. */
    private fun foreground(source: Drawable, size: Int, scale: Float): Bitmap {
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        if (source is AdaptiveIconDrawable && source.foreground != null) {
            val layer = size * 1.5f * scale
            val off = (size - layer) / 2f
            source.foreground!!.setBounds(off.roundToInt(), off.roundToInt(), (off + layer).roundToInt(), (off + layer).roundToInt())
            source.foreground!!.draw(c)
        } else {
            val s = size * 0.72f * scale
            val off = (size - s) / 2f
            source.setBounds(off.roundToInt(), off.roundToInt(), (off + s).roundToInt(), (off + s).roundToInt())
            source.draw(c)
        }
        return bmp
    }

    /** Android 13+ themed (monochrome) layer, if the app ships one. */
    private fun monochrome(source: Drawable, size: Int, scale: Float): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val mono = (source as? AdaptiveIconDrawable)?.monochrome ?: return null
        val bmp = createBitmap(size, size)
        val layer = size * 1.5f * scale
        val off = ((size - layer) / 2f).roundToInt()
        mono.setBounds(off, off, off + layer.roundToInt(), off + layer.roundToInt())
        mono.draw(Canvas(bmp))
        return bmp
    }

    private fun dominantColor(bitmap: Bitmap, fallback: Int): Int {
        val p = Palette.from(bitmap).maximumColorCount(12).generate()
        return p.vibrantSwatch?.rgb ?: p.dominantSwatch?.rgb ?: fallback
    }

    private fun clipped(size: Int, draw: (Canvas) -> Unit): Bitmap {
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        c.clipPath(shapePath(size.toFloat()))
        draw(c)
        return bmp
    }

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // ---------------------------------------------------------------- styles

    private fun isDark(context: Context) =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun materialYou(context: Context, source: Drawable, scale: Float, size: Int): Bitmap {
        val dark = isDark(context)
        val bg = context.getColor(if (dark) android.R.color.system_accent2_800 else android.R.color.system_accent1_100)
        val fg = context.getColor(if (dark) android.R.color.system_accent1_100 else android.R.color.system_accent1_700)

        val mono = monochrome(source, size, scale)
        return clipped(size) { c ->
            c.drawColor(bg)
            if (mono != null) {
                val p = Paint(bitmapPaint).apply { colorFilter = PorterDuffColorFilter(fg, PorterDuff.Mode.SRC_IN) }
                c.drawBitmap(mono, 0f, 0f, p)
            } else {
                // No themed layer: duotone the foreground between the two accent tones.
                val glyph = foreground(source, size, scale)
                c.drawBitmap(glyph, 0f, 0f, Paint(bitmapPaint).apply { colorFilter = duotone(fg, bg) })
            }
        }
    }

    /** Maps luminance: dark pixels -> [dark], light pixels -> [light]. */
    private fun duotone(dark: Int, light: Int): ColorMatrixColorFilter {
        val lr = 0.2126f; val lg = 0.7152f; val lb = 0.0722f
        fun row(d: Int, l: Int): FloatArray {
            val diff = (l - d).toFloat() / 255f
            return floatArrayOf(lr * diff, lg * diff, lb * diff, 0f, d.toFloat())
        }
        val r = row(Color.red(dark), Color.red(light))
        val g = row(Color.green(dark), Color.green(light))
        val b = row(Color.blue(dark), Color.blue(light))
        // Keep the glyph readable: push mid tones toward the dark (foreground) colour.
        val m = ColorMatrix(r + g + b + floatArrayOf(0f, 0f, 0f, 1f, 0f))
        val contrast = ColorMatrix(floatArrayOf(
            0.6f, 0f, 0f, 0f, 0f,
            0f, 0.6f, 0f, 0f, 0f,
            0f, 0f, 0.6f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ))
        contrast.postConcat(m)
        return ColorMatrixColorFilter(contrast)
    }

    /** Nothing-style 28×28 LED matrix with a red indicator dot. */
    private fun dotMatrix(source: Drawable, scale: Float, size: Int): Bitmap {
        val grid = 28
        val content = (grid * 0.86f * scale).roundToInt().coerceIn(12, grid)
        val small = createBitmap(grid, grid)
        val full = fullSquare(source, 96)
        Canvas(small).drawBitmap(
            full, null,
            RectF((grid - content) / 2f, (grid - content) / 2f, (grid + content) / 2f, (grid + content) / 2f),
            bitmapPaint,
        )
        val cell = size / grid.toFloat()
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        return clipped(size) { c ->
            c.drawColor(Color.rgb(13, 13, 13))
            // Pixels that are close to the icon's own background colour are treated as "off".
            val corner = small.getPixel(grid / 2, 1)
            for (y in 0 until grid) for (x in 0 until grid) {
                val px = small.getPixel(x, y)
                val a = Color.alpha(px) / 255f
                if (a < 0.25f) continue
                val lum = ColorUtils.calculateLuminance(px).toFloat()
                val dist = colorDistance(px, corner)
                val level = (0.25f + 0.75f * maxOf(lum, dist)) * a
                if (level < 0.32f) continue
                dot.color = Color.argb((level * 255).roundToInt().coerceIn(60, 255), 255, 255, 255)
                c.drawCircle((x + 0.5f) * cell, (y + 0.5f) * cell, cell * 0.36f, dot)
            }
            dot.color = Color.rgb(0xD7, 0x19, 0x21)
            c.drawCircle(size * 0.80f, size * 0.20f, cell * 1.1f, dot)
        }
    }

    private fun colorDistance(a: Int, b: Int): Float {
        val dr = Color.red(a) - Color.red(b)
        val dg = Color.green(a) - Color.green(b)
        val db = Color.blue(a) - Color.blue(b)
        return (kotlin.math.sqrt((dr * dr + dg * dg + db * db).toFloat()) / 441f).coerceIn(0f, 1f)
    }

    /** The original artwork, filling the whole squircle edge to edge. */
    private fun fullColor(source: Drawable, scale: Float, size: Int, isPackIcon: Boolean): Bitmap {
        if (isPackIcon) {
            // Pack icons already have their own shape: draw them as-is, just scaled.
            val bmp = createBitmap(size, size)
            val s = size * scale.coerceAtMost(1f)
            val off = ((size - s) / 2f).roundToInt()
            source.setBounds(off, off, off + s.roundToInt(), off + s.roundToInt())
            source.draw(Canvas(bmp))
            return bmp
        }
        val full = fullSquare(source, size)
        return clipped(size) { c ->
            val s = size * (0.85f + (scale - 0.85f) * 0.6f).coerceAtLeast(1f)
            val off = (size - s) / 2f
            c.drawBitmap(full, null, RectF(off, off, off + s, off + s), bitmapPaint)
        }
    }

    private fun glass(source: Drawable, scale: Float, size: Int): Bitmap {
        val full = fullSquare(source, 64)
        val tint = dominantColor(full, Color.rgb(120, 140, 170))
        val glyph = foreground(source, size, scale)
        val f = size.toFloat()
        return clipped(size) { c ->
            // Frosted body: tinted, semi-transparent.
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, f,
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(tint, Color.WHITE, 0.55f), 0xC8),
                    ColorUtils.setAlphaComponent(ColorUtils.blendARGB(tint, Color.WHITE, 0.15f), 0x96),
                    Shader.TileMode.CLAMP,
                )
            }
            c.drawRect(0f, 0f, f, f, body)
            // Specular highlight on top.
            val hl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(f * 0.3f, f * 0.05f, f * 0.75f, 0x88FFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, f, f, hl)
            // Glyph with a soft shadow.
            val shadow = Paint(bitmapPaint).apply {
                colorFilter = PorterDuffColorFilter(0x40000000, PorterDuff.Mode.SRC_IN)
                maskFilter = BlurMaskFilter(f * 0.03f, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawBitmap(glyph, 0f, f * 0.02f, shadow)
            c.drawBitmap(glyph, 0f, 0f, bitmapPaint)
            // Bright rim.
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = f * 0.025f
                shader = LinearGradient(0f, 0f, f, f, 0xCCFFFFFF.toInt(), 0x33FFFFFF, Shader.TileMode.CLAMP)
            }
            c.drawPath(shapePath(f), rim)
        }
    }

    private fun amoled(source: Drawable, scale: Float, size: Int): Bitmap {
        val glyph = foreground(source, size, scale)
        val f = size.toFloat()
        return clipped(size) { c ->
            c.drawColor(Color.BLACK)
            c.drawBitmap(glyph, 0f, 0f, bitmapPaint)
            // Gloss: diagonal sheen across the top half.
            val gloss = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, f * 0.55f, 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, f, f * 0.55f, gloss)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = f * 0.02f
                color = 0x40FFFFFF
            }
            c.drawPath(shapePath(f), rim)
        }
    }

    private fun cushion(source: Drawable, scale: Float, size: Int): Bitmap {
        val full = fullSquare(source, 64)
        val base = dominantColor(full, Color.rgb(90, 120, 200))
        val bg = ColorUtils.blendARGB(base, Color.WHITE, 0.72f)
        val glyph = foreground(source, size, scale * 0.92f)
        val f = size.toFloat()
        return clipped(size) { c ->
            c.drawColor(bg)
            // The "cushion": a soft raised pad under the glyph.
            val pad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.blendARGB(base, Color.WHITE, 0.88f)
                maskFilter = BlurMaskFilter(f * 0.05f, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawCircle(f / 2f, f / 2f + f * 0.02f, f * 0.33f, pad)
            val shadow = Paint(bitmapPaint).apply {
                colorFilter = PorterDuffColorFilter(ColorUtils.setAlphaComponent(base, 0x70), PorterDuff.Mode.SRC_IN)
                maskFilter = BlurMaskFilter(f * 0.04f, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawBitmap(glyph, 0f, f * 0.035f, shadow)
            c.drawBitmap(glyph, 0f, 0f, bitmapPaint)
        }
    }
}
