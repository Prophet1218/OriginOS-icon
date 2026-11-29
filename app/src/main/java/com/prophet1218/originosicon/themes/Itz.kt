package com.prophet1218.originosicon.themes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Reads and writes vivo / OriginOS theme packages (.itz).
 *
 * An .itz is a zip: description.xml at the root, preview/ images, and one entry per component
 * ("icons" is itself a zip, wallpapers live in content/wallpaper/, fonts in fonts/).
 * The layout here follows what OriginOS 6/7 theme files contain; it is the part most likely to
 * need adjustment on new firmware, so it is kept in this single file.
 */
object Itz {

    enum class Kind { ICONS, FULL_THEME, FONT }

    // ---------------------------------------------------------------- writing

    class Content(
        val title: String,
        val author: String = "Prophet1218",
        val icons: Map<String, Bitmap> = emptyMap(),
        val wallpaper: Bitmap? = null,
        val lockWallpaper: Bitmap? = null,
        val fontFile: File? = null,
        val preview: Bitmap? = null,
    )

    fun write(kind: Kind, content: Content, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            zip.putBytes("description.xml", descriptionXml(kind, content).toByteArray(Charsets.UTF_8))

            content.preview?.let { p ->
                val name = when (kind) {
                    Kind.ICONS -> "preview/preview_icons_0.png"
                    Kind.FONT -> "preview/preview_fonts_0.png"
                    Kind.FULL_THEME -> "preview/preview_0.png"
                }
                zip.putBytes(name, p.png())
                zip.putBytes("preview/cover.jpg", p.jpg())
            }

            if (content.icons.isNotEmpty()) {
                zip.putBytes("icons", iconsZip(content.icons))
            }
            content.wallpaper?.let {
                zip.putBytes("content/wallpaper/default_wallpaper.png", it.png())
                zip.putBytes("content/wallpaper/default_lock_wallpaper.png", (content.lockWallpaper ?: it).png())
            }
            content.fontFile?.let { f ->
                zip.putBytes("fonts/${f.name}", f.readBytes())
            }
        }
    }

    /** Inner "icons" archive: one PNG per package name plus the launcher mask. */
    private fun iconsZip(icons: Map<String, Bitmap>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            icons.forEach { (pkg, bmp) -> zip.putBytes("$pkg.png", bmp.png()) }
            zip.putBytes("launcher/iconsize.xml", ICON_SIZE_XML.toByteArray())
        }
        return bos.toByteArray()
    }

    private fun descriptionXml(kind: Kind, c: Content): String {
        val id = System.currentTimeMillis().toString()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val t = c.title.cdata()
        val a = c.author.cdata()
        val type = when (kind) {
            Kind.ICONS -> "icons"
            Kind.FONT -> "font"
            Kind.FULL_THEME -> "theme"
        }
        return """
            |<?xml version="1.0" encoding="UTF-8"?>
            |<theme>
            |  <id>$id</id>
            |  <uid>$id</uid>
            |  <type>$type</type>
            |  <version>14.0</version>
            |  <edition>1</edition>
            |  <price>-1</price>
            |  <screen>FHD</screen>
            |  <osversion>6.0</osversion>
            |  <time>$time</time>
            |  <authors>
            |    <author locale="zh_CN">$a</author>
            |    <author locale="en_US">$a</author>
            |    <author locale="hu_HU">$a</author>
            |  </authors>
            |  <designers>
            |    <designer locale="zh_CN">$a</designer>
            |    <designer locale="en_US">$a</designer>
            |    <designer locale="hu_HU">$a</designer>
            |  </designers>
            |  <titles>
            |    <title locale="zh_CN">$t</title>
            |    <title locale="en_US">$t</title>
            |    <title locale="hu_HU">$t</title>
            |  </titles>
            |  <descriptions>
            |    <description locale="zh_CN">$t</description>
            |    <description locale="en_US">$t</description>
            |    <description locale="hu_HU">$t</description>
            |  </descriptions>
            |</theme>
            |""".trimMargin()
    }

    private const val ICON_SIZE_XML = """<?xml version="1.0" encoding="utf-8"?>
<ICONSIZE>
    <version>1</version>
</ICONSIZE>
"""

    private fun String.cdata() = "<![CDATA[" + replace("]]>", "]]]]><![CDATA[>") + "]]>"

    private fun ZipOutputStream.putBytes(name: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(bytes)
        closeEntry()
    }

    private fun Bitmap.png(): ByteArray =
        ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    private fun Bitmap.jpg(): ByteArray =
        ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()

    // ---------------------------------------------------------------- reading

    data class Info(
        val title: String?,
        val author: String?,
        val entryCount: Int,
        val iconCount: Int,
        val hasWallpaper: Boolean,
        val hasLockscreen: Boolean,
        val fonts: List<String>,
        val components: List<String>,
        val preview: Bitmap?,
    )

    fun inspect(context: Context, uri: Uri): Info {
        var description: String? = null
        var preview: Bitmap? = null
        var count = 0
        var iconCount = 0
        var wallpaper = false
        var lockscreen = false
        val fonts = mutableListOf<String>()
        val top = sortedSetOf<String>()

        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    count++
                    val name = e.name
                    top += name.substringBefore('/')
                    when {
                        name == "description.xml" -> description = zip.readBytes().toString(Charsets.UTF_8)
                        name == "icons" -> iconCount = countZipEntries(zip.readBytes()) { it.endsWith(".png") && !it.startsWith("launcher/") }
                        name.startsWith("icons/") && name.endsWith(".png") -> iconCount++
                        name.startsWith("content/wallpaper/") || name.startsWith("wallpaper") -> wallpaper = true
                        name.startsWith("lockscreen") -> lockscreen = true
                        name.startsWith("fonts/") && !e.isDirectory -> fonts += name.substringAfterLast('/')
                        preview == null && name.startsWith("preview/") && (name.endsWith(".png") || name.endsWith(".jpg")) -> {
                            val bytes = zip.readBytes()
                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                            preview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        }
                    }
                }
            }
        }

        return Info(
            title = description?.let { firstTag(it, "title") },
            author = description?.let { firstTag(it, "author") },
            entryCount = count,
            iconCount = iconCount,
            hasWallpaper = wallpaper,
            hasLockscreen = lockscreen,
            fonts = fonts,
            components = top.filter { it.isNotBlank() },
            preview = preview,
        )
    }

    private fun countZipEntries(bytes: ByteArray, filter: (String) -> Boolean): Int {
        var n = 0
        try {
            ZipInputStream(bytes.inputStream()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    if (filter(e.name)) n++
                }
            }
        } catch (_: Exception) {
        }
        return n
    }

    /** Prefers the en_US / hu_HU value, falls back to the first one found. */
    private fun firstTag(xml: String, tag: String): String? {
        val re = Regex("""<$tag(?:\s+locale="([^"]*)")?\s*>(.*?)</$tag>""", RegexOption.DOT_MATCHES_ALL)
        val all = re.findAll(xml).map { it.groupValues[1] to clean(it.groupValues[2]) }.toList()
        val lang = Locale.getDefault().language
        return all.firstOrNull { it.first.startsWith(lang) }?.second
            ?: all.firstOrNull { it.first == "en_US" }?.second
            ?: all.firstOrNull()?.second
    }

    private fun clean(s: String) = s.trim().removePrefix("<![CDATA[").removeSuffix("]]>").trim()
}
