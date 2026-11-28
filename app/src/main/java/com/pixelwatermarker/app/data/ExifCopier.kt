package com.pixelwatermarker.app.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface

/**
 * Copies the shooting metadata of the source photo onto the watermarked JPEG.
 *
 * Without this the exported file would lose capture date, camera and location, and
 * Google Photos would show the watermark copies as "today, no location" — which is
 * a noticeable regression for a tool built around EXIF.
 */
object ExifCopier {

    private val TAGS = listOf(
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_ISO_SPEED_RATINGS,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_EXPOSURE_PROGRAM,
        ExifInterface.TAG_SCENE_CAPTURE_TYPE,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
    )

    /** Returns true when metadata was written to [target]. Never throws. */
    fun copyFrom(
        context: Context,
        source: Uri,
        target: Uri,
        width: Int,
        height: Int,
    ): Boolean {
        val sourceExif = try {
            context.contentResolver.openInputStream(source)?.use { ExifInterface(it) }
        } catch (e: Exception) {
            Log.w("ExifCopier", "cannot read source EXIF: ${e.message}")
            null
        } ?: return false
        return write(context, sourceExif, target, width, height)
    }

    private fun write(
        context: Context,
        sourceExif: ExifInterface,
        target: Uri,
        width: Int,
        height: Int,
    ): Boolean {
        // MediaStore targets are rewritten through a read/write descriptor; plain files
        // (and unit tests) go through the File API.
        if (target.scheme == "file") {
            val path = target.path ?: return false
            return applyAndSave(sourceExif, ExifInterface(path), width, height)
        }
        return try {
            val descriptor = context.contentResolver.openFileDescriptor(target, "rw") ?: return false
            descriptor.use { pfd -> applyAndSave(sourceExif, ExifInterface(pfd.fileDescriptor), width, height) }
        } catch (e: Exception) {
            Log.w("ExifCopier", "cannot write target EXIF: ${e.message}")
            false
        }
    }

    private fun applyAndSave(
        sourceExif: ExifInterface,
        targetExif: ExifInterface,
        width: Int,
        height: Int,
    ): Boolean = try {
        for (tag in TAGS) {
            val value = sourceExif.getAttribute(tag)
            if (!value.isNullOrEmpty()) targetExif.setAttribute(tag, value)
        }
        // The watermarked copy is already upright and taller than the original.
        targetExif.setAttribute(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL.toString(),
        )
        targetExif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
        targetExif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
        targetExif.saveAttributes()
        true
    } catch (e: Exception) {
        Log.w("ExifCopier", "could not save EXIF: ${e.message}")
        false
    }
}
