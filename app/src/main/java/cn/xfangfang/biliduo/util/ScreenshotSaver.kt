package cn.xfangfang.biliduo.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Timestamped PNG name used for player screenshots. */
fun screenshotFileName(timeMs: Long = System.currentTimeMillis()): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timeMs))
    return "bili-duo_$stamp.png"
}

/**
 * Saves a player frame to the gallery on API 29+. Older devices fall back to
 * the app's external Pictures directory (no storage permission needed).
 */
fun saveScreenshot(context: Context, bitmap: Bitmap): Uri? {
    val name = screenshotFileName()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/Bili-Duo",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return try {
            val written = resolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } == true
            if (!written) {
                resolver.delete(uri, null, null)
                return null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (_: Throwable) {
            resolver.delete(uri, null, null)
            null
        }
    }

    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Bili-Duo")
    if (!dir.exists() && !dir.mkdirs()) return null
    val file = File(dir, name)
    return try {
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) return null
        }
        Uri.fromFile(file)
    } catch (_: Throwable) {
        file.delete()
        null
    }
}
