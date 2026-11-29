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

/** Resolves which artwork an app should use and renders it in the current style. */
class IconEngine(private val context: Context, private val prefs: Prefs) {

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun key(app: AppEntry, style: IconStyle, scale: Int, pack: String?, size: Int) =
        "${app.packageName}|$style|$scale|$pack|${prefs.overrideVersion}|$size"

    /** Source drawable + whether it came from an icon pack. */
    fun source(app: AppEntry, pack: String? = prefs.iconPack): Pair<Drawable, Boolean> {
        prefs.override(app.packageName)?.let { ov ->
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
        style: IconStyle = prefs.iconStyle,
        scale: Int = prefs.iconScale,
        pack: String? = prefs.iconPack,
        size: Int = IconRenderer.DEFAULT_SIZE,
    ): Bitmap {
        val k = key(app, style, scale, pack, size)
        cache.get(k)?.let { return it }
        val (src, fromPack) = source(app, pack)
        val bmp = IconRenderer.render(context, src, style, scale, size, fromPack)
        cache.put(k, bmp)
        return bmp
    }

    fun clearCache() = cache.evictAll()

    /** Saves a user-picked image as this app's custom icon. */
    fun saveCustomImage(pkg: String, bitmap: Bitmap) {
        val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
        val f = File(dir, "$pkg.png")
        f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs.setOverride(pkg, "file:${f.absolutePath}")
    }

    // ---------------------------------------------------------------- home screen

    fun canPinShortcuts(): Boolean =
        context.getSystemService(ShortcutManager::class.java)?.isRequestPinShortcutSupported == true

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
