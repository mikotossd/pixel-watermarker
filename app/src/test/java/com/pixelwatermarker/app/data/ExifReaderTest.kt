package com.pixelwatermarker.app.data

import android.net.Uri
import java.io.File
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
 * GPS is covered by [CoordinateFormatterTest] plus the on-device check, because
 * synthetic GPS IFDs are not read the same way as camera-written ones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExifReaderTest {

    private fun sampleUri(): Uri {
        val file = File.createTempFile("exif-sample", ".jpg")
        javaClass.classLoader!!.getResourceAsStream("photos/exif-sample.jpg")!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return Uri.fromFile(file)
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
