package com.prophet1218.originosicon.icons

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.util.LruCache
import com.prophet1218.originosicon.Prefs
import java.io.File

/** Resolves which artwork an app should use and renders it with the current look. */
class IconEngine(private val context: Context, private val prefs: Prefs) {

    private val cache = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** Overrides are keyed by launcher entry id, with the package name as fallback. */
    private fun overrideFor(app: AppEntry) = prefs.override(app.id) ?: prefs.override(app.packageName)

    /** Source drawable + whether it came from an icon pack / custom image. */
    fun source(app: AppEntry, pack: String? = prefs.iconPack): Pair<Drawable, Boolean> {
        overrideFor(app)?.let { ov ->
            when {
                ov.startsWith("pack:") -> {
                    val rest = ov.removePrefix("pack:")
                    val packPkg = rest.substringBefore(':')
                    val name = rest.substringAfter(':')
                    IconPackRepository.load(context, packPkg)?.drawable(name)?.let { return it to true }
                }
                ov.startsWith("file:") -> {
                    BitmapFactory.decodeFile(ov.removePrefix("file:"))?.let {
                        return BitmapDrawable(context.resources, it) to true
                    }
                }
            }
        }
        if (pack != null) {
            IconPackRepository.load(context, pack)?.iconFor(app.component)?.let { return it to true }
        }
        return app.loadIcon(context) to false
    }

    fun render(
        app: AppEntry,
        cfg: IconConfig = prefs.iconConfig,
        pack: String? = prefs.iconPack,
        size: Int = IconRenderer.DEFAULT_SIZE,
    ): Bitmap {
        val k = "${app.id}|${cfg.hashCode()}|$pack|${prefs.overrideVersion}|$size"
        cache.get(k)?.let { return it }
        val (src, fromPack) = source(app, pack)
        val bmp = IconRenderer.render(context, src, cfg, size, fromPack)
        cache.put(k, bmp)
        return bmp
    }

    fun clearCache() = cache.evictAll()

    /** Saves a user-picked image as this app's custom icon. */
    fun saveCustomImage(app: AppEntry, bitmap: Bitmap) {
        val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
        val f = File(dir, app.id.replace('/', '_') + ".png")
        f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs.setOverride(app.id, "file:${f.absolutePath}")
    }

    fun setPackOverride(app: AppEntry, packPkg: String, name: String) =
        prefs.setOverride(app.id, "pack:$packPkg:$name")

    fun hasOverride(app: AppEntry) = overrideFor(app) != null

    fun resetOverride(app: AppEntry) {
        prefs.setOverride(app.id, null)
        prefs.setOverride(app.packageName, null)
    }

    // ---------------------------------------------------------------- home screen

    /** Asks the launcher to add a home-screen shortcut with the styled icon. */
    fun pinShortcut(app: AppEntry): Boolean {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        if (!sm.isRequestPinShortcutSupported) return false
        val info = ShortcutInfo.Builder(context, "icon_${app.packageName}_${System.currentTimeMillis()}")
            .setShortLabel(app.label)
            .setIcon(Icon.createWithBitmap(render(app)))
            .setIntent(app.launchIntent())
            .build()
        return sm.requestPinShortcut(info, null)
    }
}
