package com.prophet1218.originosicon.icons

import androidx.annotation.StringRes
import com.prophet1218.originosicon.R
import org.json.JSONObject

enum class IconShape(@StringRes val title: Int) {
    SQUIRCLE(R.string.shape_squircle),
    CIRCLE(R.string.shape_circle),
    ROUNDED(R.string.shape_rounded),
    SQUARE(R.string.shape_square),
    PEBBLE(R.string.shape_pebble),
    TEARDROP(R.string.shape_teardrop),
    HEXAGON(R.string.shape_hexagon),
}

enum class BgMode(@StringRes val title: Int) {
    NONE(R.string.bg_none),
    ORIGINAL(R.string.bg_original),
    SOLID(R.string.bg_solid),
    GRADIENT(R.string.bg_gradient),
    GLASS(R.string.bg_glass),
}

enum class GlyphMode(@StringRes val title: Int) {
    ORIGINAL(R.string.glyph_original),
    MONO(R.string.glyph_mono),
    GLASS(R.string.glyph_glass),
    DOT_MATRIX(R.string.glyph_dots),
}

/** Where a colour comes from. */
enum class ColorSource(@StringRes val title: Int) {
    CUSTOM(R.string.color_custom),
    ICON(R.string.color_icon),
    MONET(R.string.color_monet),
}

/** Every knob of the icon look. Immutable; also the render-cache key. */
data class IconConfig(
    val shape: IconShape = IconShape.SQUIRCLE,
    /** Corner radius for [IconShape.ROUNDED], % of half the size (0..100). */
    val corner: Int = 45,
    val bg: BgMode = BgMode.GLASS,
    val bgSource: ColorSource = ColorSource.ICON,
    val bgColor: Int = 0xFF6F8FD8.toInt(),
    val bgColor2: Int = 0xFF2B3A67.toInt(),
    /** Background opacity 0..100. */
    val bgOpacity: Int = 55,
    val glyph: GlyphMode = GlyphMode.ORIGINAL,
    val glyphSource: ColorSource = ColorSource.MONET,
    val glyphColor: Int = 0xFFFFFFFF.toInt(),
    /** Glyph size inside the shape, 50..150 %. */
    val glyphScale: Int = 100,
    /** Remove the app's own plate/background behind the glyph (for non-original backgrounds). */
    val stripPlate: Boolean = true,
    val shadow: Int = 30,
    val rim: Int = 60,
    val highlight: Int = 50,
    val dotGrid: Int = 28,
    val dotIndicator: Boolean = true,
    /** Overall icon size on the home screen for exported themes, 80..115 %. */
    val themeSize: Int = 100,
) {
    fun toJson(): String = JSONObject().apply {
        put("shape", shape.name); put("corner", corner)
        put("bg", bg.name); put("bgSource", bgSource.name); put("bgColor", bgColor); put("bgColor2", bgColor2)
        put("bgOpacity", bgOpacity)
        put("glyph", glyph.name); put("glyphSource", glyphSource.name); put("glyphColor", glyphColor)
        put("glyphScale", glyphScale); put("stripPlate", stripPlate)
        put("shadow", shadow); put("rim", rim); put("highlight", highlight)
        put("dotGrid", dotGrid); put("dotIndicator", dotIndicator); put("themeSize", themeSize)
    }.toString()

    companion object {
        private inline fun <reified E : Enum<E>> JSONObject.enum(key: String, def: E): E =
            enumValues<E>().firstOrNull { it.name == optString(key) } ?: def

        fun fromJson(s: String?): IconConfig? {
            if (s.isNullOrBlank()) return null
            return try {
                val o = JSONObject(s)
                val d = IconConfig()
                IconConfig(
                    shape = o.enum("shape", d.shape),
                    corner = o.optInt("corner", d.corner),
                    bg = o.enum("bg", d.bg),
                    bgSource = o.enum("bgSource", d.bgSource),
                    bgColor = o.optInt("bgColor", d.bgColor),
                    bgColor2 = o.optInt("bgColor2", d.bgColor2),
                    bgOpacity = o.optInt("bgOpacity", d.bgOpacity),
                    glyph = o.enum("glyph", d.glyph),
                    glyphSource = o.enum("glyphSource", d.glyphSource),
                    glyphColor = o.optInt("glyphColor", d.glyphColor),
                    glyphScale = o.optInt("glyphScale", d.glyphScale),
                    stripPlate = o.optBoolean("stripPlate", d.stripPlate),
                    shadow = o.optInt("shadow", d.shadow),
                    rim = o.optInt("rim", d.rim),
                    highlight = o.optInt("highlight", d.highlight),
                    dotGrid = o.optInt("dotGrid", d.dotGrid),
                    dotIndicator = o.optBoolean("dotIndicator", d.dotIndicator),
                    themeSize = o.optInt("themeSize", d.themeSize),
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

/** Built-in starting points. Each can be fine-tuned in the editor. */
data class IconPreset(@StringRes val title: Int, val config: IconConfig)

object IconPresets {
    val all = listOf(
        IconPreset(R.string.preset_liquid_glass, IconConfig()),
        IconPreset(
            R.string.preset_glass_glyph,
            IconConfig(bg = BgMode.GLASS, bgSource = ColorSource.CUSTOM, bgColor = 0xFFFFFFFF.toInt(), bgOpacity = 22, glyph = GlyphMode.GLASS, rim = 75, highlight = 60, shadow = 35),
        ),
        IconPreset(
            R.string.preset_clear_glass,
            IconConfig(bg = BgMode.GLASS, bgSource = ColorSource.CUSTOM, bgColor = 0xFFFFFFFF.toInt(), bgOpacity = 12, glyph = GlyphMode.MONO, glyphSource = ColorSource.CUSTOM, glyphColor = 0xFFFFFFFF.toInt(), rim = 70, highlight = 45),
        ),
        IconPreset(
            R.string.preset_material_you,
            IconConfig(bg = BgMode.SOLID, bgSource = ColorSource.MONET, bgOpacity = 100, glyph = GlyphMode.MONO, glyphSource = ColorSource.MONET, rim = 0, highlight = 0, shadow = 0),
        ),
        IconPreset(
            R.string.preset_pure_icon,
            IconConfig(bg = BgMode.NONE, glyph = GlyphMode.ORIGINAL, glyphScale = 130, rim = 0, highlight = 0, shadow = 25),
        ),
        IconPreset(
            R.string.preset_white_line,
            IconConfig(bg = BgMode.NONE, glyph = GlyphMode.MONO, glyphSource = ColorSource.CUSTOM, glyphColor = 0xFFFFFFFF.toInt(), glyphScale = 125, rim = 0, highlight = 0, shadow = 40),
        ),
        IconPreset(
            R.string.preset_glass_only,
            IconConfig(bg = BgMode.NONE, glyph = GlyphMode.GLASS, glyphScale = 130, rim = 80, highlight = 60, shadow = 40),
        ),
        IconPreset(
            R.string.preset_dot_matrix,
            IconConfig(bg = BgMode.SOLID, bgSource = ColorSource.CUSTOM, bgColor = 0xFF0D0D0D.toInt(), bgOpacity = 100, glyph = GlyphMode.DOT_MATRIX, glyphSource = ColorSource.CUSTOM, glyphColor = 0xFFFFFFFF.toInt(), rim = 15, highlight = 0, shadow = 0),
        ),
        IconPreset(
            R.string.preset_full_color,
            IconConfig(bg = BgMode.ORIGINAL, glyph = GlyphMode.ORIGINAL, stripPlate = false, rim = 0, highlight = 0, shadow = 0),
        ),
        IconPreset(
            R.string.preset_amoled,
            IconConfig(bg = BgMode.SOLID, bgSource = ColorSource.CUSTOM, bgColor = 0xFF000000.toInt(), bgOpacity = 100, glyph = GlyphMode.ORIGINAL, rim = 25, highlight = 35, shadow = 0),
        ),
        IconPreset(
            R.string.preset_pastel,
            IconConfig(bg = BgMode.GRADIENT, bgSource = ColorSource.ICON, bgOpacity = 100, glyph = GlyphMode.ORIGINAL, rim = 0, highlight = 20, shadow = 45),
        ),
        IconPreset(
            R.string.preset_dark_frost,
            IconConfig(bg = BgMode.GLASS, bgSource = ColorSource.CUSTOM, bgColor = 0xFF101418.toInt(), bgOpacity = 70, glyph = GlyphMode.ORIGINAL, rim = 45, highlight = 30),
        ),
    )
}
