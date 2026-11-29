package com.prophet1218.originosicon

import android.content.Context
import androidx.core.content.edit
import com.prophet1218.originosicon.icons.IconConfig
import com.prophet1218.originosicon.icons.IconPresets
import org.json.JSONArray
import org.json.JSONObject
import com.prophet1218.originosicon.widgets.WidgetStyle

/** Small SharedPreferences wrapper for every persisted setting of the app. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var iconConfig: IconConfig
        get() = IconConfig.fromJson(sp.getString(KEY_CONFIG, null)) ?: IconPresets.all.first().config
        set(value) = sp.edit { putString(KEY_CONFIG, value.toJson()) }

    /** User-saved looks: name -> config. */
    var savedLooks: List<Pair<String, IconConfig>>
        get() {
            val arr = try { JSONArray(sp.getString(KEY_SAVED, "[]")) } catch (e: Exception) { JSONArray() }
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cfg = IconConfig.fromJson(o.optString("config")) ?: return@mapNotNull null
                o.optString("name") to cfg
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { (n, c) -> arr.put(JSONObject().put("name", n).put("config", c.toJson())) }
            sp.edit { putString(KEY_SAVED, arr.toString()) }
        }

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
        private const val KEY_CONFIG = "icon_config"
        private const val KEY_SAVED = "saved_looks"
        private const val KEY_PACK = "icon_pack"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_OVERRIDE = "override_"
        private const val KEY_OVERRIDE_VERSION = "override_version"
        private const val KEY_WIDGET_APP = "widget_app_"
    }
}
