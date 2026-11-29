package com.prophet1218.originosicon.icons

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class IconPackInfo(val packageName: String, val label: String)

/** Finds installed ADW/Nova-compatible icon packs and reads their appfilter.xml. */
object IconPackRepository {
    private val ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
    )

    fun installedPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        return ACTIONS.flatMap { action ->
            pm.queryIntentActivities(Intent(action), PackageManager.ResolveInfoFlags.of(0))
        }
            .distinctBy { it.activityInfo.packageName }
            .map { IconPackInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    private val cache = HashMap<String, LoadedIconPack>()

    @Synchronized
    fun load(context: Context, pkg: String): LoadedIconPack? {
        cache[pkg]?.let { return it }
        return try {
            LoadedIconPack.load(context, pkg).also { cache[pkg] = it }
        } catch (e: Exception) {
            null
        }
    }
}

class LoadedIconPack private constructor(
    val packageName: String,
    private val res: Resources,
    /** "pkg/cls" -> drawable name */
    private val mapping: Map<String, String>,
) {
    /** Unique drawable names from the pack, for manual icon picking. */
    val allIcons: List<String> by lazy { mapping.values.distinct().sorted() }

    fun drawableNameFor(component: ComponentName): String? =
        mapping["${component.packageName}/${component.className}"]
            ?: mapping.entries.firstOrNull { it.key.startsWith(component.packageName + "/") }?.value

    @SuppressLint("DiscouragedApi")
    fun drawable(name: String): Drawable? {
        val id = res.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return try {
            res.getDrawable(id, null)
        } catch (e: Exception) {
            null
        }
    }

    fun iconFor(component: ComponentName): Drawable? = drawableNameFor(component)?.let { drawable(it) }

    companion object {
        private val COMPONENT_RE = Regex("""ComponentInfo\{([^/]+)/([^}]+)\}""")

        @SuppressLint("DiscouragedApi")
        fun load(context: Context, pkg: String): LoadedIconPack {
            val res = context.packageManager.getResourcesForApplication(pkg)
            val mapping = HashMap<String, String>()

            val parser: XmlPullParser? = run {
                val xmlId = res.getIdentifier("appfilter", "xml", pkg)
                if (xmlId != 0) {
                    res.getXml(xmlId)
                } else {
                    try {
                        val stream = res.assets.open("appfilter.xml")
                        XmlPullParserFactory.newInstance().newPullParser().apply {
                            setInput(stream, "UTF-8")
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            if (parser != null) {
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val comp = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (comp != null && drawable != null) {
                            COMPONENT_RE.find(comp)?.let { m ->
                                var cls = m.groupValues[2]
                                val p = m.groupValues[1]
                                if (cls.startsWith(".")) cls = p + cls
                                mapping.putIfAbsent("$p/$cls", drawable)
                            }
                        }
                    }
                    event = parser.next()
                }
            }
            return LoadedIconPack(pkg, res, mapping)
        }
    }
}
