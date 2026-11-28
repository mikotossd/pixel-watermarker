package com.pixelwatermarker.app.data

import java.util.Locale
import kotlin.math.abs

/** Formats a WGS-84 pair the way the footer watermark shows it. */
object CoordinateFormatter {

    fun format(latitude: Double, longitude: Double): String {
        val latHemisphere = if (latitude >= 0) "N" else "S"
        val lonHemisphere = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f°%s  %.5f°%s",
            abs(latitude), latHemisphere,
            abs(longitude), lonHemisphere,
        )
    }
}
