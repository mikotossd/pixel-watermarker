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

    /**
     * Google Photos only shows backed-up folders in its "Photos" timeline, and a factory
     * Pixel only has the camera roll in that scope - every other folder (including any
     * subfolder of DCIM or Pictures) has to be opted into backup by hand. Writing the
     * watermarked copy next to the camera shots is therefore the only location that is
     * guaranteed to reach the Photos home screen on every Pixel. The PixelWatermark_ file
     * name keeps it distinguishable from real camera files.
     */
    const val ALBUM = "Camera"
    private val ALBUM_PATH = Environment.DIRECTORY_DCIM + "/" + ALBUM

    /** Everything the UI needs to tell the user where the file went. */
    data class Result(val uri: Uri, val fileName: String, val width: Int, val height: Int) {
        val sizeLabel: String get() = "${width}×$height"
    }

    fun save(
        context: Context,
        bitmap: Bitmap,
        source: Uri? = null,
        takenAtMillis: Long = 0L,
    ): Result? {
        // A clearly branded name: a watermark copy must never be mistaken for a camera original.
        val fileName = "PixelWatermark_" +
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, ALBUM_PATH)
            // Without DATE_TAKEN galleries (and the Photos timeline) cannot place the shot;
            // use the capture time so the copy sits next to its original.
            val shotAt = takenAtMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
            put(MediaStore.Images.Media.DATE_TAKEN, shotAt)
            put(MediaStore.Images.Media.DATE_ADDED, shotAt / 1000)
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