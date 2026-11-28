package com.pixelwatermarker.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.pixelwatermarker.app.model.PhotoMetadata
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reads the small set of EXIF facts the watermark shows. Anything missing simply
 * becomes an empty string so the renderer can skip the line instead of showing
 * placeholders the user did not ask for.
 */
class ExifReader(private val context: Context) {

    fun read(uri: Uri): PhotoMetadata {
        val exif = try {
            context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) }
        } catch (e: Exception) {
            null
        }
        val (width, height) = readDimensions(uri) ?: (0 to 0)
        if (exif == null) {
            return PhotoMetadata(width = width, height = height, model = deviceModel())
        }

        val model = exif.getAttribute(ExifInterface.TAG_MODEL)
            ?.replace("\u0000", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: deviceModel()

        val focal35 = exif.getAttributeInt("FocalLengthIn35mmFilm", 0)
        val focalMm = rational(exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH))
        val lensModel = exif.getAttribute("LensModel")?.trim()?.takeIf { it.isNotEmpty() }
        val lens = describeLens(lensModel, focal35, focalMm)

        val aperture = rational(exif.getAttribute(ExifInterface.TAG_F_NUMBER))
        val shutter = rational(exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME))
        val iso = exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, 0)
        val exposure = buildExposure(aperture, shutter, iso)

        val takenAt = formatDate(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        val coordinates = readCoordinates(exif)

        return PhotoMetadata(
            width = width,
            height = height,
            model = model,
            lens = lens,
            exposure = exposure,
            takenAt = takenAt,
            coordinates = coordinates.orEmpty(),
        )
    }

    /** EXIF orientation of the file, 1 when unknown. */
    fun readOrientation(uri: Uri): Int = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (e: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun readDimensions(uri: Uri): Pair<Int, Int>? {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, options)
            }
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.outWidth to options.outHeight
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun deviceModel(): String {
        val raw = Build.MODEL?.trim().orEmpty()
        return when {
            raw.isEmpty() -> "Pixel"
            raw.startsWith("Pixel", ignoreCase = true) -> raw
            else -> raw.replace('_', ' ')
        }
    }

    private fun describeLens(lensModel: String?, focal35: Int, focalMm: Double?): String {
        if (!lensModel.isNullOrBlank() && lensModel.length <= 22) return lensModel
        val label = when {
            focal35 in 1..17 -> "超广角"
            focal35 in 18..35 -> "广角"
            focal35 in 36..85 -> "长焦"
            focal35 > 85 -> "超长焦"
            focalMm != null && focalMm < 3.0 -> "超广角"
            focalMm != null && focalMm < 6.0 -> "广角"
            focalMm != null -> "长焦"
            else -> ""
        }
        val mm = if (focal35 > 0) focal35 else focalMm?.roundToInt() ?: 0
        return when {
            label.isEmpty() && mm > 0 -> "${mm}mm"
            label.isEmpty() -> ""
            mm > 0 -> "$label · ${mm}mm"
            else -> label
        }
    }

    private fun buildExposure(aperture: Double?, shutter: Double?, iso: Int): String {
        val parts = mutableListOf<String>()
        if (aperture != null && aperture > 0) {
            parts += "f/" + trimZeros(String.format(Locale.US, "%.1f", aperture))
        }
        if (shutter != null && shutter > 0) {
            parts += if (shutter >= 1.0) {
                trimZeros(String.format(Locale.US, "%.1f", shutter)) + "s"
            } else {
                "1/" + (1.0 / shutter).roundToInt() + "s"
            }
        }
        if (iso > 0) parts += "ISO $iso"
        return parts.joinToString(" · ")
    }

    private fun readCoordinates(exif: ExifInterface): String? {
        val latLong = FloatArray(2)
        if (!exif.getLatLong(latLong)) return null
        val lat = latLong[0].toDouble()
        val lon = latLong[1].toDouble()
        if (lat == 0.0 && lon == 0.0) return null
        val latHemisphere = if (lat >= 0) "N" else "S"
        val lonHemisphere = if (lon >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f°%s  %.5f°%s",
            kotlin.math.abs(lat), latHemisphere,
            kotlin.math.abs(lon), lonHemisphere,
        )
    }

    private fun formatDate(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val patterns = listOf("yyyy:MM:dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy:MM:dd HH:mm")
        for (pattern in patterns) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.US).parse(raw)
                if (parsed != null) {
                    return SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(parsed)
                }
            } catch (ignored: Exception) {
                // try the next pattern
            }
        }
        return raw
    }

    private fun rational(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()
        return try {
            if (text.contains('/')) {
                val (numerator, denominator) = text.split('/', limit = 2)
                numerator.trim().toDouble() / denominator.trim().toDouble()
            } else {
                text.toDouble()
            }
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun trimZeros(value: String): String =
        if (value.contains('.')) value.trimEnd('0').trimEnd('.') else value

    private fun nowFallback(): String =
        SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date())
}
