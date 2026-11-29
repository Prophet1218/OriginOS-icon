package com.prophet1218.originosicon.themes

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.prophet1218.originosicon.R
import java.io.OutputStream

/** Saving finished packages to Downloads and handing them to the vivo Themes app. */
object ThemeFiles {

    const val THEMES_PACKAGE = "com.bbk.theme"
    const val FOLDER = "OriginOS-icon"

    /** Creates Download/OriginOS-icon/<name> and lets [write] fill it. Returns the file's Uri. */
    fun saveToDownloads(context: Context, fileName: String, write: (OutputStream) -> Unit): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create $fileName")
        try {
            resolver.openOutputStream(uri)?.use(write) ?: error("Could not open $fileName")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    fun safeFileName(title: String, ext: String): String {
        val base = title.trim().ifEmpty { "theme" }.replace(Regex("""[\\/:*?"<>|]"""), "_")
        return "$base.$ext"
    }

    fun isThemesAppInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(THEMES_PACKAGE) != null

    /** Offers the file to the vivo Themes app; falls back to the system "Open with" chooser. */
    fun openInThemes(context: Context, uri: Uri) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/octet-stream")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(Intent(view).setPackage(THEMES_PACKAGE))
        } catch (e: ActivityNotFoundException) {
            context.startActivity(
                Intent.createChooser(view, context.getString(R.string.open_with))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun share(context: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Just launches the Themes app (e.g. to apply something from its local list). */
    fun launchThemesApp(context: Context): Boolean {
        val i = context.packageManager.getLaunchIntentForPackage(THEMES_PACKAGE) ?: return false
        context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    fun loadBitmap(context: Context, uri: Uri, maxSide: Int = 2400): Bitmap {
        val src = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longest = maxOf(w, h)
            if (longest > maxSide) {
                val f = maxSide.toFloat() / longest
                decoder.setTargetSize((w * f).toInt(), (h * f).toInt())
            }
        }
    }
}
