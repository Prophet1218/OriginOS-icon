package com.prophet1218.originosicon.fonts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.graphics.createBitmap
import java.io.File

object FontTools {

    private val FONT_EXT = setOf("ttf", "otf", "ttc")

    /** Copies a picked font into app storage. Returns the file and its loaded typeface. */
    fun import(context: Context, uri: Uri): Pair<File, Typeface> {
        val name = displayName(context, uri) ?: "font.ttf"
        val ext = name.substringAfterLast('.', "ttf").lowercase()
        require(ext in FONT_EXT) { "Not a font file: $name" }
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val safe = name.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val out = File(dir, safe)
        context.contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { input.copyTo(it) }
        } ?: error("Cannot read $name")
        val tf = Typeface.Builder(out).build() ?: error("Unreadable font: $name")
        return out to tf
    }

    /** Fonts imported earlier. */
    fun imported(context: Context): List<File> =
        File(context.filesDir, "fonts").listFiles()?.filter { it.extension.lowercase() in FONT_EXT }?.sortedBy { it.name }
            ?: emptyList()

    fun typeface(file: File): Typeface? = try {
        Typeface.Builder(file).build()
    } catch (e: Exception) {
        null
    }

    private fun displayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    /** A preview card for the font package (shown in the Themes app list). */
    fun previewBitmap(typeface: Typeface, title: String, sample: String): Bitmap {
        val w = 1080
        val h = 1920
        val bmp = createBitmap(w, h)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(18, 18, 22))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.WHITE
        }
        p.textSize = 120f
        c.drawText(title, 80f, 300f, p)
        p.textSize = 220f
        c.drawText("Aa Áá", 80f, 640f, p)
        p.textSize = 64f
        p.color = Color.rgb(200, 200, 210)
        var y = 820f
        sample.split('\n').forEach { line ->
            c.drawText(line, 80f, y, p)
            y += 96f
        }
        p.textSize = 84f
        p.color = Color.WHITE
        c.drawText("0123456789", 80f, y + 80f, p)
        return bmp
    }
}
