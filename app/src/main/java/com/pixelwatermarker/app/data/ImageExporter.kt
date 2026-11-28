package com.pixelwatermarker.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Writes the finished bitmap into Pictures/PixelWatermarker without any storage permission. */
object ImageExporter {

    const val ALBUM = "PixelWatermarker"

    /** Everything the UI needs to tell the user where the file went. */
    data class Result(val uri: Uri, val fileName: String, val width: Int, val height: Int) {
        val sizeLabel: String get() = "${width}×$height"
    }

    fun save(context: Context, bitmap: Bitmap, source: Uri? = null): Result? {
        // A clearly branded name: a watermark copy must never be mistaken for a camera original.
        val fileName = "PixelWatermark_" +
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + ALBUM)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val uri = try {
            resolver.insert(collection, values)
        } catch (e: Exception) {
            null
        } ?: return null

        return try {
            val stream = resolver.openOutputStream(uri) ?: return null
            stream.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            if (source != null) {
                ExifCopier.copyFrom(context, source, uri, bitmap.width, bitmap.height)
            }
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                resolver.update(uri, done, null)
            } else {
                @Suppress("DEPRECATION")
                resolver.update(uri, done, null, null)
            }
            Result(uri, fileName, bitmap.width, bitmap.height)
        } catch (e: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (ignored: Exception) {
                // nothing else we can do
            }
            null
        }
    }
}
