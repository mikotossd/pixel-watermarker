package com.pixelwatermarker.app.data

import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Verifies the EXIF plumbing against a Pixel-shaped JPEG (written with piexif, so
 * FNumber / ExposureTime are real RATIONAL entries like camera firmware produces).
 * GPS is covered by [readsGpsCoordinates], which uses a genuine camera file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExifReaderTest {

    private fun sampleUri(): Uri {
        val file = File.createTempFile("exif-sample", ".jpg")
        javaClass.classLoader!!.getResourceAsStream("photos/exif-sample.jpg")!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return Uri.fromFile(file)
    }

    private fun sampleUri(resource: String): Uri {
        val file = File.createTempFile("sample", ".jpg")
        javaClass.classLoader!!.getResourceAsStream("photos/$resource")!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return Uri.fromFile(file)
    }

    /** A real camera file (Nikon P6000) that carries a GPS IFD. */
    @Test
    fun readsGpsCoordinates() {
        val metadata = ExifReader(RuntimeEnvironment.getApplication()).read(sampleUri("gps-sample.jpg"))
        assertEquals("43.46745°N  11.88513°E", metadata.coordinates)
        assertEquals("COOLPIX P6000", metadata.model)
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun localisesLensLabel() {
        val metadata = ExifReader(RuntimeEnvironment.getApplication()).read(sampleUri("exif-sample.jpg"))
        assertEquals("Wide · 24mm", metadata.lens)
        assertEquals("Pixel 9 Pro XL · Wide · 24mm", metadata.leftTitleLine)
    }

    /** A camera that records OffsetTimeOriginal must be shown in the device timezone. */
    @Test
    fun convertsCaptureTimeToDeviceTimezone() {
        val file = File.createTempFile("tz-sample", ".jpg")
        javaClass.classLoader!!.getResourceAsStream("photos/exif-sample.jpg")!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        val exif = ExifInterface(file.path)
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:11:28 19:21:05")
        exif.setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, "+08:00")
        exif.saveAttributes()

        val originalZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val metadata = ExifReader(RuntimeEnvironment.getApplication()).read(Uri.fromFile(file))
            assertEquals("2026.11.28  11:21", metadata.takenAt)
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun readsPixelMetadata() {
        val metadata = ExifReader(RuntimeEnvironment.getApplication()).read(sampleUri())
        assertEquals("Pixel 9 Pro XL", metadata.model)
        assertEquals("广角 · 24mm", metadata.lens)
        assertEquals("f/1.7 · 1/120s · ISO 320", metadata.exposure)
        assertEquals("2026.11.28  18:47", metadata.takenAt)
        assertEquals("Pixel 9 Pro XL · 广角 · 24mm", metadata.leftTitleLine)
    }
}