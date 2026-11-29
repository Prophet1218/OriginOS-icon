package com.prophet1218.originosicon.themes

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import android.os.Parcelable
import android.provider.Settings
import androidx.core.graphics.createBitmap
import com.prophet1218.originosicon.icons.BgMode
import com.prophet1218.originosicon.icons.IconConfig
import com.prophet1218.originosicon.icons.IconRenderer
import java.io.File
import java.io.Serializable
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hands a freshly built icon set to the vivo Themes app the way OriginOS 7 expects it:
 *
 * 1. The icons are written as an unpacked theme folder in the Themes app's own storage area
 *    (/sdcard/.dwd/c/o/m/b/b/k/t/h/e/m/e/T/<folder>) — this needs "All files access".
 * 2. A ThemeItem object is created from the Themes app's own classes (via reflection), describing
 *    the folder as a free, local, already-downloaded theme part.
 * 3. The Themes app's preview screen (ResPreview) is opened with that item. The user taps
 *    "Apply" there, and the system applies the icons like any other icon style.
 */
object VivoThemeInstaller {

    private const val THEMES = "com.bbk.theme"
    private const val THEME_ROOT = ".dwd/c/o/m/b/b/k/t/h/e/m/e/T"
    private const val FOLDER_PREFIX = "OriginOSIcon_"
    private const val AUTHOR = "OriginOS Icon"

    /** Theme part type the preview applies; 2 = launcher icons only. */
    private const val PART_ICONS = 2

    /**
     * OriginOS 7 theme icons are 240×240 canvases with the visible icon (148 px) centred in them;
     * the launcher scales the whole canvas into its icon slot, so the padding matters.
     */
    const val CANVAS = 240
    const val ICON = 148

    /** Plates the launcher puts behind un-themed apps: the icon shape in black. */
    private val BG_LAUNCHER = listOf(
        "icon_bg_one", "icon_bg_two", "icon_bg_three", "icon_bg_four", "icon_bg_five", "icon_bg_six", "icon_bg_seven",
        "icon_bg_4x7_1x1", "icon_bg_4x7_1x2", "icon_bg_4x7_2x1", "icon_bg_4x7_2x2",
        "icon_bg_5x9_1x1", "icon_bg_5x9_1x2", "icon_bg_5x9_2x1", "icon_bg_5x9_2x2",
    )
    private val TRANSPARENT_LAUNCHER = listOf("icon_cover", "icon_mix")
    private val MASK_LAUNCHER = buildList {
        add("icon_mask"); add("icon_mask_two"); add("icon_google_mask")
        for (grid in listOf("4x7", "5x9")) for (size in listOf("big", "small")) for (span in listOf("1x1", "1x2", "2x1", "2x2")) {
            add("icon_mask_${grid}_rectangle_${size}_$span")
        }
    }

    private const val ICON_SIZE_XML =
        """<?xml version="1.0" encoding="UTF-8"?><ICONSIZE><width>52</width><height>52</height><leftoffset>0</leftoffset><topoffset>0</topoffset><foldericonwidth>46</foldericonwidth><foldericonheight>46</foldericonheight><folderpreviewcolumn>3</folderpreviewcolumn><folderpreviewrow>3</folderpreviewrow><folderpreviewpadding>0</folderpreviewpadding><version>1</version></ICONSIZE>"""

    // ---------------------------------------------------------------- permission

    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    fun requestAllFilesAccess(context: Context) {
        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(i)
        } catch (e: Exception) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // ---------------------------------------------------------------- staging

    class Staged(val id: String, val title: String, val folder: File, val preview: File)

    /**
     * Writes the unpacked icon theme. [icons] maps theme file names (without .png) to finished
     * 240 px canvases (see [onCanvas]).
     */
    fun stageIcons(title: String, icons: Map<String, Bitmap>, cfg: IconConfig, preview: Bitmap, log: StringBuilder): Staged {
        val root = File(Environment.getExternalStorageDirectory(), THEME_ROOT)
        if (!root.exists() && !root.mkdirs()) error("Cannot create $root")
        // Only keep our latest folder around.
        root.listFiles()?.filter { it.isDirectory && it.name.startsWith(FOLDER_PREFIX) }?.forEach { it.deleteRecursively() }

        val id = newNumericId()
        val folder = File(root, FOLDER_PREFIX + id)
        listOf("icons", "launcher", "content", "preview", "thumb").forEach { File(folder, it).mkdirs() }

        File(folder, "description.xml").writeText(descriptionXml(id, title), Charsets.UTF_8)

        icons.forEach { (name, bmp) -> File(folder, "icons/${name.replace('/', '_')}.png").writeBytes(bmp.png()) }
        val count = icons.size

        File(folder, "launcher/iconsize.xml").writeText(ICON_SIZE_XML)
        val transparent = createBitmap(CANVAS, CANVAS).png()
        val mask = (if (cfg.bg == BgMode.NONE) fullMask() else shapeBitmap(Color.WHITE, cfg)).png()
        val plate = shapeBitmap(Color.BLACK, cfg).png()
        TRANSPARENT_LAUNCHER.forEach { File(folder, "launcher/$it.png").writeBytes(transparent) }
        MASK_LAUNCHER.forEach { File(folder, "launcher/$it.png").writeBytes(mask) }
        BG_LAUNCHER.forEach { File(folder, "launcher/$it.png").writeBytes(plate) }

        val previewFile = File(folder, "preview/preview_icons_0.png")
        val previewBytes = preview.png()
        previewFile.writeBytes(previewBytes)
        File(folder, "preview/preview_icons_1.png").writeBytes(previewBytes)
        File(folder, "thumb/thumb_0.png").writeBytes(previewBytes)

        log.appendLine("staged $count apps into ${folder.absolutePath}")
        return Staged(id, title, folder, previewFile)
    }

    /** The icon shape (148 px) centred on the 240 px canvas. */
    private fun shapeBitmap(color: Int, cfg: IconConfig): Bitmap {
        val bmp = createBitmap(CANVAS, CANVAS)
        val inset = (CANVAS - iconPx(cfg)) / 2f
        Canvas(bmp).drawPath(IconRenderer.shapePath(CANVAS.toFloat(), inset, cfg), Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        return bmp
    }

    /** With no background nothing should be clipped: a mask covering the whole canvas. */
    private fun fullMask(): Bitmap = createBitmap(CANVAS, CANVAS).apply { eraseColor(Color.WHITE) }

    /** Icon diameter on the 240 px canvas for this look (148 px at 100 %). */
    fun iconPx(cfg: IconConfig): Int = (ICON * cfg.themeSize.coerceIn(80, 115) / 100f).toInt().coerceAtMost(CANVAS)

    /** Places a rendered icon at [iconPx] in the middle of a transparent 240 px canvas. */
    fun onCanvas(icon: Bitmap, cfg: IconConfig): Bitmap {
        val bmp = createBitmap(CANVAS, CANVAS)
        val px = iconPx(cfg)
        val o = (CANVAS - px) / 2
        Canvas(bmp).drawBitmap(icon, null, android.graphics.Rect(o, o, o + px, o + px), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return bmp
    }

    private fun newNumericId(): String {
        val n = (System.currentTimeMillis() % 100_000_000L).toString().padStart(8, '0')
        return "4$n"
    }

    private fun descriptionXml(id: String, title: String): String {
        val t = "<![CDATA[" + title.replace("]]>", "") + "]]>"
        val a = "<![CDATA[$AUTHOR]]>"
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        return """<?xml version="1.0" encoding="utf-8"?>
<theme>
  <uid>$id</uid>
  <id3>$id</id3>
  <id>$id</id>
  <edition>1</edition>
  <price>-1</price>
  <time>$time</time>
  <toolversion><![CDATA[99v0.0.1]]></toolversion>
  <tool locale="zh_CN"><![CDATA[99]]></tool>
  <authors>
    <author locale="zh_CN">$a</author>
    <author locale="en_US">$a</author>
    <author locale="hu_HU">$a</author>
  </authors>
  <designers>
    <designer locale="zh_CN">$a</designer>
    <designer locale="en_US">$a</designer>
    <designer locale="hu_HU">$a</designer>
  </designers>
  <titles>
    <title locale="zh_CN">$t</title>
    <title locale="en_US">$t</title>
    <title locale="hu_HU">$t</title>
  </titles>
  <descriptions>
    <introduction locale="en_US">$t</introduction>
    <description locale="en_US">$t</description>
  </descriptions>
</theme>
"""
    }

    private fun Bitmap.png(): ByteArray =
        java.io.ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    // ---------------------------------------------------------------- preview

    /** Opens the Themes app preview for a staged icon folder. Throws with a readable message on failure. */
    fun openIconsPreview(context: Context, staged: Staged, log: StringBuilder) {
        val loader = themesClassLoader(context, log)
        val itemClass = loader.loadClass("com.bbk.theme.common.ThemeItem")
        val item = itemClass.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
        log.appendLine("ThemeItem from ${itemClass.classLoader}")

        val path = staged.folder.absolutePath + "/"
        val size = staged.folder.walkTopDown().filter { it.isFile }.sumOf { it.length() }.coerceAtLeast(1024L)
        val previewPath = staged.preview.absolutePath

        fun put(name: String, value: Any?) {
            val okSetter = callSetter(item, "set" + name.replaceFirstChar { it.uppercase() }, value)
            val okField = setField(item, name, value)
            if (!okSetter && !okField) log.appendLine("  (no $name)")
        }

        put("category", 1)
        setField(item, "comptype", 1)
        setField(item, "type", 1)
        setField(item, "listType", 15)
        put("packageId", staged.id)
        put("resId", staged.id)
        setField(item, "taskId", staged.id)
        put("lockId", "")
        put("cId", "")
        put("name", staged.title)
        setField(item, "layoutTitle", staged.title)
        setField(item, "groupTitle", staged.title)
        put("author", AUTHOR)
        put("description", staged.title)
        put("aigcStyle", 1)
        put("themeStyle", "part")
        setField(item, "style", "part")
        put("official", true)
        setField(item, "isOfficial", true)
        setField(item, "mIsOfficial", true)
        put("default", false)
        setField(item, "isDefault", false)
        put("path", path)
        put("filePath", path)
        put("realPathRender", path)
        setField(item, "fontpath", "")
        put("fileSize", size)
        setField(item, "totalSize", size)
        callSetter(item, "setFlagDownload", true)
        setField(item, "downloaded", true)
        setField(item, "downloading", false)
        setField(item, "downloadState", 2)
        callSetter(item, "setLocalItem", true)
        setField(item, "isLocalItem", true)
        callSetter(item, "setIsInnerRes", true)
        setField(item, "internalRes", true)
        setField(item, "mIsInnerRes", true)
        setField(item, "isInnerRes", true)
        setField(item, "isAiFont", false)
        callSetter(item, "setRight", "free")
        setField(item, "mRight", "free")
        put("price", "-1")
        put("prePrice", "-1")
        setField(item, "tryType", "0")
        setField(item, "mVerifyFlag", 1)
        put("edition", 10)
        put("thumbnail", previewPath)
        put("preview", previewPath)
        setField(item, "firstPreviewImagePath", previewPath)
        setField(item, "lockPreview", "")
        setField(item, "thumbPath", previewPath)
        val previews = arrayListOf(previewPath)
        callSetter(item, "setPreviewUrl", previews)
        setField(item, "previewList", ArrayList(previews))
        setField(item, "previewUrl", ArrayList(previews))
        setField(item, "previewUris", ArrayList(previews))
        // Apply only the launcher-icon part of this "theme".
        callSetter(item, "setDisassembleApply", true)
        setField(item, "isDisassembleApply", true)
        val parts = arrayListOf(PART_ICONS)
        callSetter(item, "setDisassembleApplyTypeArray", parts)
        setField(item, "disassembleApplyTypeArray", ArrayList(parts))
        fillNullStrings(item)

        val intent = Intent()
            .putExtra("resType", 1)
            .putExtra("type", 1)
            .putExtra("listType", 15)
            .putExtra("pfrom", 15)
            .putExtra("payed", false)
            .putExtra("pos", 0)
            .putExtra("taskId", staged.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        when (item) {
            is Parcelable -> intent.putExtra("themeItem", item)
            is Serializable -> intent.putExtra("themeItem", item)
            else -> error("ThemeItem is neither Parcelable nor Serializable")
        }

        val candidates = listOf("com.bbk.theme.ResPreview", "com.bbk.theme.ImmersionResPreviewActivity")
        var lastError: Exception? = null
        for (cls in candidates) {
            try {
                context.startActivity(Intent(intent).setComponent(ComponentName(THEMES, cls)))
                log.appendLine("started $cls")
                return
            } catch (e: Exception) {
                log.appendLine("$cls failed: ${e.javaClass.simpleName}: ${e.message}")
                lastError = e
            }
        }
        throw IllegalStateException("Themes preview could not be opened", lastError)
    }

    private fun themesClassLoader(context: Context, log: StringBuilder): ClassLoader {
        return try {
            context.createPackageContext(THEMES, Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY).classLoader
        } catch (e: Exception) {
            log.appendLine("createPackageContext failed: ${e.message}; using PathClassLoader")
            val ai = context.packageManager.getApplicationInfo(THEMES, 0)
            dalvik.system.PathClassLoader(ai.sourceDir, context.classLoader)
        }
    }

    // ---------------------------------------------------------------- reflection helpers

    private fun allFields(c: Class<*>): Sequence<Field> = generateSequence(c) { it.superclass }.flatMap { it.declaredFields.asSequence() }
    private fun allMethods(c: Class<*>): Sequence<Method> =
        generateSequence(c) { it.superclass }.flatMap { it.declaredMethods.asSequence() } + c.methods.asSequence()

    private fun coerce(value: Any?, type: Class<*>): Any? {
        if (value == null) return null
        return when (type) {
            Int::class.javaPrimitiveType, Int::class.javaObjectType -> when (value) {
                is Number -> value.toInt(); is Boolean -> if (value) 1 else 0; is String -> value.toIntOrNull() ?: return NO; else -> NO
            }
            Long::class.javaPrimitiveType, Long::class.javaObjectType -> when (value) {
                is Number -> value.toLong(); is String -> value.toLongOrNull() ?: return NO; else -> NO
            }
            Boolean::class.javaPrimitiveType, Boolean::class.javaObjectType -> when (value) {
                is Boolean -> value; is Number -> value.toInt() != 0; else -> NO
            }
            String::class.java -> value.toString()
            else -> if (type.isInstance(value)) value else NO
        }
    }

    private object NO

    private fun callSetter(obj: Any, name: String, value: Any?): Boolean {
        val m = allMethods(obj.javaClass).firstOrNull { it.name == name && it.parameterTypes.size == 1 } ?: return false
        val v = coerce(value, m.parameterTypes[0])
        if (v === NO) return false
        return try {
            m.isAccessible = true
            m.invoke(obj, v); true
        } catch (e: Exception) {
            false
        }
    }

    private fun setField(obj: Any, name: String, value: Any?): Boolean {
        val f = allFields(obj.javaClass).firstOrNull { it.name == name } ?: return false
        val v = coerce(value, f.type)
        if (v === NO) return false
        return try {
            f.isAccessible = true
            f.set(obj, v); true
        } catch (e: Exception) {
            false
        }
    }

    /** The Themes app crashes on null String/List fields, so give them empty values. */
    private fun fillNullStrings(obj: Any) {
        allFields(obj.javaClass).forEach { f ->
            if (java.lang.reflect.Modifier.isStatic(f.modifiers)) return@forEach
            try {
                f.isAccessible = true
                if (f.get(obj) != null) return@forEach
                when {
                    f.type == String::class.java -> f.set(obj, "")
                    f.type == ArrayList::class.java || f.type == List::class.java -> f.set(obj, ArrayList<Any>())
                }
            } catch (_: Exception) {
            }
        }
    }
}
