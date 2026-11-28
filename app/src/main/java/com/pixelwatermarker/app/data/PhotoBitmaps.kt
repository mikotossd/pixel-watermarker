package com.pixelwatermarker.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface

/**
 * Decodes photos with the right sampling for the job:
 * a small bitmap for the live preview, and the biggest bitmap that fits the
 * memory budget for the exported file.
 */
object PhotoBitmaps {

    private const val PREVIEW_MAX_DIMENSION = 1600

    fun decodePreview(context: Context, uri: Uri): Bitmap? =
        decode(context, uri, maxDimension = PREVIEW_MAX_DIMENSION, maxPixels = 0L)

    fun decodeForExport(context: Context, uri: Uri): Bitmap? {
        val budget = (Runtime.getRuntime().maxMemory() * 0.35).toLong()
        // Two bitmaps live at once (source + result), 4 bytes per pixel.
        val maxPixels = (budget / 8L).coerceAtLeast(2_000_000L)
        return decode(context, uri, maxDimension = 0, maxPixels = maxPixels)
    }

    fun decode(context: Context, uri: Uri, maxDimension: Int, maxPixels: Long): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
        } catch (e: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        if (maxDimension > 0) {
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }
        }
        if (maxPixels > 0) {
            while (bounds.outWidth.toLong() * bounds.outHeight / (sampleSize.toLong() * sampleSize) > maxPixels &&
                sampleSize < 16
            ) {
                sampleSize *= 2
            }
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (e: Exception) {
            null
        } ?: return null

        return applyOrientation(context, uri, decoded)
    }

    private fun applyOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        } catch (e: OutOfMemoryError) {
            bitmap
        }
    }
}
