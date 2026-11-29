package com.prophet1218.originosicon

import android.content.Context
import androidx.core.content.edit
import com.prophet1218.originosicon.icons.IconStyle
import com.prophet1218.originosicon.widgets.WidgetStyle

/** Small SharedPreferences wrapper for every persisted setting of the app. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var iconStyle: IconStyle
        get() = IconStyle.entries.firstOrNull { it.name == sp.getString(KEY_STYLE, null) } ?: IconStyle.MATERIAL_YOU
        set(value) = sp.edit { putString(KEY_STYLE, value.name) }

    /** Glyph scale inside the icon shape, 85..130 (%). */
    var iconScale: Int
        get() = sp.getInt(KEY_SCALE, 100).coerceIn(MIN_SCALE, MAX_SCALE)
        set(value) = sp.edit { putInt(KEY_SCALE, value.coerceIn(MIN_SCALE, MAX_SCALE)) }

    /** Package name of the selected third-party icon pack, or null for the apps' own icons. */
    var iconPack: String?
        get() = sp.getString(KEY_PACK, null)
        set(value) = sp.edit { putString(KEY_PACK, value) }

    var widgetStyle: WidgetStyle
        get() = WidgetStyle.entries.firstOrNull { it.name == sp.getString(KEY_WIDGET_STYLE, null) } ?: WidgetStyle.MATERIAL_YOU
        set(value) = sp.edit { putString(KEY_WIDGET_STYLE, value.name) }

    /**
     * Per-app icon replacement. Values:
     *  "pack:<iconPackPackage>:<drawableName>" or "file:<absolutePath>".
     */
    fun override(pkg: String): String? = sp.getString(KEY_OVERRIDE + pkg, null)

    fun setOverride(pkg: String, value: String?) = sp.edit {
        if (value == null) remove(KEY_OVERRIDE + pkg) else putString(KEY_OVERRIDE + pkg, value)
        putInt(KEY_OVERRIDE_VERSION, overrideVersion + 1)
    }

    /** Bumped on every override change, used as a cache key. */
    val overrideVersion: Int get() = sp.getInt(KEY_OVERRIDE_VERSION, 0)

    fun widgetApp(widgetId: Int): String? = sp.getString(KEY_WIDGET_APP + widgetId, null)
    fun setWidgetApp(widgetId: Int, pkg: String?) = sp.edit {
        if (pkg == null) remove(KEY_WIDGET_APP + widgetId) else putString(KEY_WIDGET_APP + widgetId, pkg)
    }

    companion object {
        const val MIN_SCALE = 85
        const val MAX_SCALE = 130
        private const val KEY_STYLE = "icon_style"
        private const val KEY_SCALE = "icon_scale"
        private const val KEY_PACK = "icon_pack"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_OVERRIDE = "override_"
        private const val KEY_OVERRIDE_VERSION = "override_version"
        private const val KEY_WIDGET_APP = "widget_app_"
    }
}
