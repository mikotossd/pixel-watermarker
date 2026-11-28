package com.pixelwatermarker.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.model.PhotoMetadata
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reads the small set of EXIF facts the watermark shows. Anything missing simply
 * becomes an empty string so the renderer can skip the line instead of showing
 * placeholders the user did not ask for.
 */
class ExifReader(private val context: Context) {

    /** True when the app may read the un-redacted GPS tags of MediaStore photos. */
    fun canReadLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_MEDIA_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun read(uri: Uri): PhotoMetadata {
        val (width, height) = readDimensions(uri) ?: (0 to 0)

        // Android redacts the GPS block for apps without ACCESS_MEDIA_LOCATION, and some
        // providers behave differently for the "original" view, so read both and merge.
        val redacted = parse(uri, requireOriginal = false)
        val original = if (canReadLocation()) parse(uri, requireOriginal = true) else null

        val metadata = when {
            original == null && redacted == null -> null
            original == null -> metadataFrom(redacted!!, width, height)
            redacted == null -> metadataFrom(original, width, height)
            else -> merge(
                metadataFrom(original, width, height),
                metadataFrom(redacted, width, height),
            )
        } ?: PhotoMetadata(width = width, height = height, model = deviceModel())

        Log.d("ExifReader", "read: $metadata")
        return metadata
    }

    private fun parse(uri: Uri, requireOriginal: Boolean): ExifInterface? = try {
        val target = if (requireOriginal && canReadLocation()) {
            MediaStore.setRequireOriginal(toMediaUri(uri))
        } else {
            uri
        }
        context.contentResolver.openInputStream(target)?.use { ExifInterface(it) }
    } catch (e: Exception) {
        if (requireOriginal) Log.d("ExifReader", "original view unavailable: ${e.message}")
        null
    }

    /**
     * Photo Picker URIs wrap a MediaStore item and cannot be asked for their original
     * bytes directly; [MediaStore.getMediaUri] unwraps them. For anything else the URI
     * is already a media URI and is returned unchanged.
     */
    private fun toMediaUri(uri: Uri): Uri = try {
        MediaStore.getMediaUri(context, uri) ?: uri
    } catch (e: Exception) {
        uri
    }

    private fun metadataFrom(exif: ExifInterface, width: Int, height: Int): PhotoMetadata {
        val model = exif.getAttribute(ExifInterface.TAG_MODEL)
            ?.replace("\u0000", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: deviceModel()

        val focal35 = exif.getAttributeInt("FocalLengthIn35mmFilm", 0)
        val focalMm = rational(exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH))
        val lens = describeLens(focal35, focalMm)

        val aperture = rational(exif.getAttribute(ExifInterface.TAG_F_NUMBER))
        val shutter = rational(exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME))
        val iso = exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, 0)

        return PhotoMetadata(
            width = width,
            height = height,
            model = model,
            lens = lens,
            exposure = buildExposure(aperture, shutter, iso),
            takenAt = formatDate(exif),
            takenAtMillis = captureMillis(exif),
            coordinates = readCoordinates(exif).orEmpty(),
        )
    }

    /** Prefers [preferred] (the original view, which may carry GPS) and fills gaps from [fallback]. */
    private fun merge(preferred: PhotoMetadata, fallback: PhotoMetadata) = PhotoMetadata(
        width = preferred.width,
        height = preferred.height,
        model = preferred.model.ifBlank { fallback.model },
        lens = preferred.lens.ifBlank { fallback.lens },
        exposure = preferred.exposure.ifBlank { fallback.exposure },
        takenAt = preferred.takenAt.ifBlank { fallback.takenAt },
        takenAtMillis = preferred.takenAtMillis.takeIf { it > 0 } ?: fallback.takenAtMillis,
        coordinates = preferred.coordinates.ifBlank { fallback.coordinates },
    )

    private fun readDimensions(uri: Uri): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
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

    /**
     * Always a localised, generic description ("Wide · 24mm" / "广角 · 24mm") instead
     * of the raw LensModel string, so the watermark never mixes languages.
     */
    private fun describeLens(focal35: Int, focalMm: Double?): String {
        val labelRes = when {
            focal35 in 1..17 -> R.string.lens_ultra_wide
            focal35 in 18..35 -> R.string.lens_wide
            focal35 in 36..85 -> R.string.lens_telephoto
            focal35 > 85 -> R.string.lens_super_telephoto
            focalMm == null -> 0
            focalMm < 3.0 -> R.string.lens_ultra_wide
            focalMm < 6.0 -> R.string.lens_wide
            else -> R.string.lens_telephoto
        }
        val label = if (labelRes != 0) context.getString(labelRes) else ""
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
        return CoordinateFormatter.format(lat, lon)
    }

    /**
     * EXIF has no timezone of its own: [ExifInterface.TAG_DATETIME_ORIGINAL] is the local
     * wall clock of wherever the photo was taken. When the camera also wrote
     * [ExifInterface.TAG_OFFSET_TIME_ORIGINAL] we convert to the device's timezone, which is
     * what Google Photos shows - otherwise we print the wall clock unchanged.
     */
    private fun formatDate(exif: ExifInterface): String {
        val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return ""
        val shown = captureTime(exif) ?: return raw
        return shown.format(OUTPUT_DATE)
    }

    /** Capture instant in epoch millis, or 0 when the file has no usable date. */
    private fun captureMillis(exif: ExifInterface): Long = captureTime(exif)?.toInstant()?.toEpochMilli() ?: 0L

    private fun captureTime(exif: ExifInterface): java.time.ZonedDateTime? {
        val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val wallClock = parseWallClock(raw) ?: return null
        val offset = parseUtcOffset(exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL))
        return if (offset != null) {
            wallClock.atOffset(offset).atZoneSameInstant(ZoneId.systemDefault())
        } else {
            wallClock.atZone(ZoneId.systemDefault())
        }
    }

    private fun parseWallClock(raw: String): LocalDateTime? {
        for (pattern in DATE_PATTERNS) {
            try {
                return LocalDateTime.parse(raw, DateTimeFormatter.ofPattern(pattern, Locale.US))
            } catch (ignored: Exception) {
                // try the next pattern
            }
        }
        return null
    }

    /** Accepts "+08:00", "+0800" and "-05:30". */
    private fun parseUtcOffset(raw: String?): ZoneOffset? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val normalized = if (OFFSET_WITHOUT_COLON.matches(text)) {
            text.substring(0, 3) + ":" + text.substring(3)
        } else {
            text
        }
        return try {
            ZoneOffset.of(normalized)
        } catch (e: Exception) {
            null
        }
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

    private companion object {
        val DATE_PATTERNS = listOf("yyyy:MM:dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy:MM:dd HH:mm")
        val OUTPUT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd  HH:mm", Locale.US)
        val OFFSET_WITHOUT_COLON = Regex("^[+-]\\d{4}$")
    }
}