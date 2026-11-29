package com.prophet1218.originosicon.icons

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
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
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws one app icon from an [IconConfig]: shape → background → glyph → effects.
 * Plain Canvas drawing, so the same bitmap works for shortcuts, widgets and themes.
 */
object IconRenderer {

    const val DEFAULT_SIZE = 192

    // ================================================================ shapes

    fun shapePath(size: Float, inset: Float = 0f, shape: IconShape = IconShape.SQUIRCLE, corner: Int = 45): Path {
        val l = inset
        val r = size - inset
        val d = r - l
        val half = d / 2f
        val c = size / 2f
        val p = Path()
        when (shape) {
            IconShape.SQUIRCLE -> superellipse(p, c, half, 4.2)
            IconShape.PEBBLE -> superellipse(p, c, half, 2.8)
            IconShape.CIRCLE -> p.addCircle(c, c, half, Path.Direction.CW)
            IconShape.SQUARE -> p.addRoundRect(RectF(l, l, r, r), d * 0.04f, d * 0.04f, Path.Direction.CW)
            IconShape.ROUNDED -> {
                val rad = half * corner.coerceIn(0, 100) / 100f
                p.addRoundRect(RectF(l, l, r, r), rad, rad, Path.Direction.CW)
            }
            IconShape.TEARDROP -> {
                val rad = half
                val small = d * 0.12f
                p.addRoundRect(
                    RectF(l, l, r, r),
                    floatArrayOf(rad, rad, rad, rad, small, small, rad, rad),
                    Path.Direction.CW,
                )
            }
            IconShape.HEXAGON -> {
                for (i in 0 until 6) {
                    val a = Math.toRadians(60.0 * i - 90.0)
                    val x = c + half * cos(a).toFloat()
                    val y = c + half * sin(a).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
        }
        return p
    }

    private fun superellipse(p: Path, c: Float, r: Float, n: Double) {
        val steps = 160
        for (i in 0..steps) {
            val t = 2.0 * Math.PI * i / steps
            val ct = cos(t)
            val st = sin(t)
            val x = c + r * (Math.signum(ct) * Math.pow(abs(ct), 2.0 / n)).toFloat()
            val y = c + r * (Math.signum(st) * Math.pow(abs(st), 2.0 / n)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    fun shapePath(size: Float, inset: Float, cfg: IconConfig) = shapePath(size, inset, cfg.shape, cfg.corner)

    // ================================================================ entry point

    fun render(
        context: Context,
        source: Drawable,
        cfg: IconConfig,
        size: Int = DEFAULT_SIZE,
        sourceIsPackIcon: Boolean = false,
    ): Bitmap {
        val f = size.toFloat()
        val shape = shapePath(f, 0f, cfg)
        val scale = cfg.glyphScale.coerceIn(50, 150) / 100f
        val out = createBitmap(size, size)
        val c = Canvas(out)

        // Pack icons drawn untouched when nothing is supposed to change them.
        if (sourceIsPackIcon && cfg.bg == BgMode.ORIGINAL && cfg.glyph == GlyphMode.ORIGINAL) {
            val s = f * scale.coerceAtMost(1f)
            val o = (f - s) / 2f
            source.setBounds(o.roundToInt(), o.roundToInt(), (o + s).roundToInt(), (o + s).roundToInt())
            source.draw(c)
            return out
        }

        val full = fullSquare(source, size)
        val iconColor = dominantColor(full)

        // ---------- background (clipped to shape)
        c.save()
        c.clipPath(shape)
        drawBackground(context, c, f, cfg, full, iconColor, scale)
        c.restore()

        // ---------- glyph
        if (cfg.bg != BgMode.ORIGINAL || cfg.glyph != GlyphMode.ORIGINAL) {
            val glyph = glyphBitmap(source, size, scale, cfg, sourceIsPackIcon)
            val clip = cfg.bg != BgMode.NONE
            if (clip) { c.save(); c.clipPath(shape) }
            drawGlyph(context, c, f, glyph, cfg, iconColor)
            if (clip) c.restore()
        }

        // ---------- effects on the shape
        if (cfg.bg != BgMode.NONE) drawShapeEffects(c, f, shape, cfg)
        return out
    }

    // ================================================================ colours

    private fun isDark(context: Context) =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun monetBg(context: Context) =
        context.getColor(if (isDark(context)) android.R.color.system_accent2_800 else android.R.color.system_accent1_100)

    private fun monetFg(context: Context) =
        context.getColor(if (isDark(context)) android.R.color.system_accent1_100 else android.R.color.system_accent1_700)

    private fun dominantColor(bitmap: Bitmap): Int {
        val p = Palette.from(bitmap).maximumColorCount(12).generate()
        return p.vibrantSwatch?.rgb ?: p.dominantSwatch?.rgb ?: Color.rgb(110, 130, 170)
    }

    private fun bgBase(context: Context, cfg: IconConfig, iconColor: Int): Int = when (cfg.bgSource) {
        ColorSource.CUSTOM -> cfg.bgColor
        ColorSource.ICON -> iconColor
        ColorSource.MONET -> monetBg(context)
    }

    private fun glyphTint(context: Context, cfg: IconConfig, iconColor: Int): Int = when (cfg.glyphSource) {
        ColorSource.CUSTOM -> cfg.glyphColor
        ColorSource.ICON -> iconColor
        ColorSource.MONET -> monetFg(context)
    }

    private fun alpha(color: Int, opacity: Float) =
        ColorUtils.setAlphaComponent(color, (Color.alpha(color) * opacity).roundToInt().coerceIn(0, 255))

    // ================================================================ background

    private fun drawBackground(context: Context, c: Canvas, f: Float, cfg: IconConfig, full: Bitmap, iconColor: Int, scale: Float) {
        val op = cfg.bgOpacity.coerceIn(0, 100) / 100f
        val base = bgBase(context, cfg, iconColor)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (cfg.bg) {
            BgMode.NONE -> Unit
            BgMode.ORIGINAL -> {
                // The full artwork, a little zoomed with the size slider.
                val s = f * (0.85f + (scale - 0.85f) * 0.6f).coerceAtLeast(1f)
                val o = (f - s) / 2f
                paint.alpha = (255 * op).roundToInt().coerceAtLeast(if (cfg.glyph == GlyphMode.ORIGINAL) 255 else 0)
                c.drawBitmap(full, null, RectF(o, o, o + s, o + s), paint)
            }
            BgMode.SOLID -> {
                val col = if (cfg.bgSource == ColorSource.ICON) ColorUtils.blendARGB(base, Color.WHITE, 0.70f) else base
                c.drawColor(alpha(col, op))
            }
            BgMode.GRADIENT -> {
                val (a, b) = when (cfg.bgSource) {
                    ColorSource.CUSTOM -> cfg.bgColor to cfg.bgColor2
                    ColorSource.ICON -> ColorUtils.blendARGB(base, Color.WHITE, 0.78f) to ColorUtils.blendARGB(base, Color.WHITE, 0.45f)
                    ColorSource.MONET -> context.getColor(android.R.color.system_accent1_100) to context.getColor(android.R.color.system_accent2_300)
                }
                paint.shader = LinearGradient(0f, 0f, f, f, alpha(a, op), alpha(b, op), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, f, f, paint)
            }
            BgMode.GLASS -> drawLiquidGlass(c, f, base, op, cfg)
        }
    }

    /** Translucent tinted body + top sheen + bottom caustic glow. Rim/highlight come later. */
    private fun drawLiquidGlass(c: Canvas, f: Float, tint: Int, op: Float, cfg: IconConfig) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val light = ColorUtils.blendARGB(tint, Color.WHITE, 0.45f)
        p.shader = LinearGradient(
            0f, 0f, 0f, f,
            alpha(light, (op * 1.05f).coerceAtMost(1f)),
            alpha(tint, op * 0.75f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, f, f, p)
        // Bottom caustic: light gathering at the lower edge like real glass.
        p.shader = RadialGradient(f * 0.5f, f * 1.05f, f * 0.55f, alpha(Color.WHITE, 0.35f * (0.4f + op)), 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, f, f, p)
    }

    // ================================================================ glyph extraction

    /** The app's glyph on a transparent square, plate removed when asked. */
    private fun glyphBitmap(source: Drawable, size: Int, scale: Float, cfg: IconConfig, isPack: Boolean): Bitmap {
        if (cfg.glyph == GlyphMode.MONO) monochrome(source, size, scale)?.let { return it }

        if (source is AdaptiveIconDrawable && source.foreground != null && !isPack) {
            val bmp = createBitmap(size, size)
            val layer = size * 1.5f * scale
            val o = (size - layer) / 2f
            source.foreground!!.setBounds(o.roundToInt(), o.roundToInt(), (o + layer).roundToInt(), (o + layer).roundToInt())
            source.foreground!!.draw(Canvas(bmp))
            val coverage = opaqueFraction(bmp)
            // Some apps keep everything in the background layer: fall back to the whole icon.
            if (coverage in 0.02f..0.80f) return bmp
        }

        // Legacy / pack icon: draw it, then cut away its own plate.
        val s = size * 0.78f * scale
        val o = (size - s) / 2f
        val bmp = createBitmap(size, size)
        val c = Canvas(bmp)
        if (source is AdaptiveIconDrawable) {
            val inset = s / 4f
            val b = Rect((o - inset).roundToInt(), (o - inset).roundToInt(), (o + s + inset).roundToInt(), (o + s + inset).roundToInt())
            source.background?.let { it.bounds = b; it.draw(c) }
            source.foreground?.let { it.bounds = b; it.draw(c) }
        } else {
            source.setBounds(o.roundToInt(), o.roundToInt(), (o + s).roundToInt(), (o + s).roundToInt())
            source.draw(c)
        }
        return if (cfg.stripPlate && cfg.bg != BgMode.ORIGINAL) stripPlate(bmp) else bmp
    }

    private fun monochrome(source: Drawable, size: Int, scale: Float): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val mono = (source as? AdaptiveIconDrawable)?.monochrome ?: return null
        val bmp = createBitmap(size, size)
        val layer = size * 1.5f * scale
        val o = ((size - layer) / 2f).roundToInt()
        mono.setBounds(o, o, o + layer.roundToInt(), o + layer.roundToInt())
        mono.draw(Canvas(bmp))
        return bmp
    }

    private fun opaqueFraction(b: Bitmap): Float {
        val w = b.width
        val px = IntArray(w * b.height)
        b.getPixels(px, 0, w, 0, 0, w, b.height)
        return px.count { Color.alpha(it) > 40 }.toFloat() / px.size
    }

    /**
     * Removes an icon's own background plate: flood fill from the outside through pixels that
     * are transparent or close to the plate colour (the most common colour of the outer ring).
     */
    fun stripPlate(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        // Find the plate colour: most common opaque colour just inside the visible edge.
        val counts = HashMap<Int, Int>()
        for (y in 0 until h step 2) {
            var x = 0
            while (x < w && Color.alpha(px[y * w + x]) < 200) x++
            if (x < w - 6) { val q = quant(px[y * w + x + 4]); counts[q] = (counts[q] ?: 0) + 1 }
            x = w - 1
            while (x >= 0 && Color.alpha(px[y * w + x]) < 200) x--
            if (x > 6) { val q = quant(px[y * w + x - 4]); counts[q] = (counts[q] ?: 0) + 1 }
        }
        val plate = counts.maxByOrNull { it.value }?.key ?: return src
        val total = counts.values.sum()
        // No clear plate (artwork reaches the edges in many colours): leave it alone.
        if ((counts[plate] ?: 0) < total * 0.45f) return src

        val visited = BooleanArray(w * h)
        val q = ArrayDeque<Int>()
        fun push(i: Int) { if (!visited[i]) { visited[i] = true; q.add(i) } }
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        var removed = 0
        while (q.isNotEmpty()) {
            val i = q.poll()!!
            val p = px[i]
            val transparent = Color.alpha(p) < 40
            if (!transparent && colorDist(p, plate) > 0.16f) continue
            if (!transparent) removed++
            px[i] = 0
            val x = i % w
            val y = i / w
            if (x > 0) push(i - 1)
            if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w)
            if (y < h - 1) push(i + w)
        }
        // If almost everything vanished, the "plate" was the glyph itself — keep the original.
        val left = px.count { Color.alpha(it) > 40 }
        if (left < w * h * 0.015f) return src
        val out = createBitmap(w, h)
        out.setPixels(px, 0, w, 0, 0, w, h)
        // Soften the cut edge a little.
        return feather(out)
    }

    private fun feather(b: Bitmap): Bitmap {
        val out = createBitmap(b.width, b.height)
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(0.8f, BlurMaskFilter.Blur.NORMAL) }
        c.drawBitmap(b.extractAlpha(), 0f, 0f, p)
        c.drawBitmap(b, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) })
        return out
    }

    private fun quant(c: Int) = Color.rgb(Color.red(c) / 16 * 16, Color.green(c) / 16 * 16, Color.blue(c) / 16 * 16)

    private fun colorDist(a: Int, b: Int): Float {
        val dr = Color.red(a) - Color.red(b)
        val dg = Color.green(a) - Color.green(b)
        val db = Color.blue(a) - Color.blue(b)
        return (kotlin.math.sqrt((dr * dr + dg * dg + db * db).toFloat()) / 441f)
    }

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

    // ================================================================ glyph drawing

    private fun drawGlyph(context: Context, c: Canvas, f: Float, glyph: Bitmap, cfg: IconConfig, iconColor: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val shadowAmt = cfg.shadow.coerceIn(0, 100) / 100f
        if (shadowAmt > 0f && cfg.glyph != GlyphMode.DOT_MATRIX) {
            val sh = Paint(paint).apply {
                color = alpha(Color.BLACK, 0.55f * shadowAmt)
                maskFilter = BlurMaskFilter(f * 0.035f, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawBitmap(glyph.extractAlpha(), 0f, f * 0.025f, sh)
        }
        when (cfg.glyph) {
            GlyphMode.ORIGINAL -> c.drawBitmap(glyph, 0f, 0f, paint)
            GlyphMode.MONO -> c.drawBitmap(monoGlyph(glyph, glyphTint(context, cfg, iconColor)), 0f, 0f, paint)
            GlyphMode.GLASS -> drawGlassGlyph(c, f, glyph, cfg, iconColor)
            GlyphMode.DOT_MATRIX -> drawDots(c, f, glyph, cfg, glyphTint(context, cfg, iconColor))
        }
    }

    /** Tints the glyph with one colour but keeps inner detail through luminance shading. */
    private fun monoGlyph(glyph: Bitmap, tint: Int): Bitmap {
        val w = glyph.width
        val h = glyph.height
        val px = IntArray(w * h)
        glyph.getPixels(px, 0, w, 0, 0, w, h)
        // If the glyph is a single flat colour, keep it flat; otherwise shade by luminance.
        var minL = 1f; var maxL = 0f
        for (p in px) if (Color.alpha(p) > 120) {
            val l = ColorUtils.calculateLuminance(p or 0xFF000000.toInt()).toFloat()
            if (l < minL) minL = l; if (l > maxL) maxL = l
        }
        val range = (maxL - minL).coerceAtLeast(0.001f)
        val shade = range > 0.12f
        val dark = ColorUtils.blendARGB(tint, Color.BLACK, 0.45f)
        for (i in px.indices) {
            val p = px[i]
            val a = Color.alpha(p)
            if (a == 0) continue
            val col = if (shade) {
                val l = (ColorUtils.calculateLuminance(p or 0xFF000000.toInt()).toFloat() - minL) / range
                ColorUtils.blendARGB(dark, tint, 0.35f + 0.65f * l)
            } else tint
            px[i] = ColorUtils.setAlphaComponent(col, a * Color.alpha(tint) / 255)
        }
        val out = createBitmap(w, h)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    /** The glyph made of glass: faint colour, white body gradient, bright inner rim. */
    private fun drawGlassGlyph(c: Canvas, f: Float, glyph: Bitmap, cfg: IconConfig, iconColor: Int) {
        val size = glyph.width
        val layer = createBitmap(size, size)
        val lc = Canvas(layer)
        // 1) tinted body from the original colours
        lc.drawBitmap(glyph, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 120 })
        // 2) white frost, top to bottom
        val frost = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, f, 0xC8FFFFFF.toInt(), 0x50FFFFFF, Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        lc.drawRect(0f, 0f, f, f, frost)
        // 3) inner rim light
        val rimAmt = cfg.rim.coerceIn(0, 100) / 100f
        if (rimAmt > 0f) {
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = alpha(Color.WHITE, 0.9f * rimAmt)
                maskFilter = BlurMaskFilter(f * 0.03f, BlurMaskFilter.Blur.INNER)
            }
            lc.drawBitmap(glyph.extractAlpha(), 0f, 0f, rim)
        }
        // 4) a touch of the icon colour at the bottom edge (refraction)
        val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, f * 0.55f, 0f, f, 0x00000000, alpha(iconColor, 0.45f), Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        lc.drawRect(0f, 0f, f, f, tint)
        c.drawBitmap(layer, 0f, 0f, null)
    }

    /** LED matrix: dots lit where the glyph is, brightness from glyph alpha and luminance. */
    private fun drawDots(c: Canvas, f: Float, glyph: Bitmap, cfg: IconConfig, tint: Int) {
        val grid = cfg.dotGrid.coerceIn(14, 44)
        val small = Bitmap.createScaledBitmap(glyph, grid, grid, true)
        val cell = f / grid
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        var lit = 0
        for (y in 0 until grid) for (x in 0 until grid) {
            val p = small.getPixel(x, y)
            val a = Color.alpha(p) / 255f
            if (a < 0.30f) continue
            val lum = ColorUtils.calculateLuminance(p or 0xFF000000.toInt()).toFloat()
            val level = (0.55f + 0.45f * lum) * a
            dot.color = alpha(tint, level.coerceIn(0.35f, 1f))
            c.drawCircle((x + 0.5f) * cell, (y + 0.5f) * cell, cell * 0.38f, dot)
            lit++
        }
        // Dim "off" LEDs give the matrix its texture.
        dot.color = alpha(tint, 0.07f)
        for (y in 0 until grid) for (x in 0 until grid) {
            if (Color.alpha(small.getPixel(x, y)) / 255f >= 0.30f) continue
            c.drawCircle((x + 0.5f) * cell, (y + 0.5f) * cell, cell * 0.30f, dot)
        }
        if (cfg.dotIndicator) {
            dot.color = Color.rgb(0xD7, 0x19, 0x21)
            c.drawCircle(f * 0.78f, f * 0.22f, cell * 1.1f, dot)
        }
    }

    // ================================================================ shape effects

    private fun drawShapeEffects(c: Canvas, f: Float, shape: Path, cfg: IconConfig) {
        val hl = cfg.highlight.coerceIn(0, 100) / 100f
        if (hl > 0f) {
            c.save(); c.clipPath(shape)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(f * 0.28f, f * 0.02f, f * 0.70f, alpha(Color.WHITE, 0.55f * hl), 0x00FFFFFF, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, f, f, p)
            c.restore()
        }
        val rim = cfg.rim.coerceIn(0, 100) / 100f
        if (rim > 0f) {
            // Inner rim: bright at the top-left, fading to the bottom-right.
            val mask = createBitmap(f.toInt(), f.toInt())
            Canvas(mask).drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = alpha(Color.WHITE, 0.85f * rim)
                maskFilter = BlurMaskFilter(f * 0.02f, BlurMaskFilter.Blur.INNER)
            }
            val layer = createBitmap(f.toInt(), f.toInt())
            val lc = Canvas(layer)
            lc.drawBitmap(mask.extractAlpha(), 0f, 0f, glow)
            lc.drawRect(0f, 0f, f, f, Paint().apply {
                shader = LinearGradient(0f, 0f, f, f, Color.WHITE, 0x55FFFFFF, Shader.TileMode.CLAMP)
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            })
            c.drawBitmap(layer, 0f, 0f, null)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = f * 0.012f
                shader = LinearGradient(0f, 0f, f, f, alpha(Color.WHITE, 0.9f * rim), alpha(Color.WHITE, 0.15f * rim), Shader.TileMode.CLAMP)
            }
            c.save(); c.clipPath(shape)
            c.drawPath(shape, stroke)
            c.restore()
        }
    }
}
