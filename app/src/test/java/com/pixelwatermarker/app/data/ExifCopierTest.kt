package com.pixelwatermarker.app.data

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The watermarked JPEG must keep the shooting data of its source photo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExifCopierTest {

    private fun writeResource(name: String): File {
        val file = File.createTempFile("exif-copy", ".jpg")
        javaClass.classLoader!!.getResourceAsStream("photos/$name")!!.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        return file
    }

    private fun writePlainJpeg(): File {
        val file = File.createTempFile("plain", ".jpg")
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.GRAY)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return file
    }

    @Test
    fun copiesShootingMetadata() {
        val context = RuntimeEnvironment.getApplication()
        val source = writeResource("exif-sample.jpg")
        val target = writePlainJpeg()

        val copied = ExifCopier.copyFrom(
            context = context,
            source = Uri.fromFile(source),
            target = Uri.fromFile(target),
            width = 800,
            height = 1067,
        )
        assertTrue("copy failed", copied)

        val exif = target.inputStream().use { ExifInterface(it) }
        assertEquals("Pixel 9 Pro XL", exif.getAttribute(ExifInterface.TAG_MODEL))
        assertEquals("2026:11:28 18:47:12", exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        assertEquals(
            ExifInterface.ORIENTATION_NORMAL.toString(),
            exif.getAttribute(ExifInterface.TAG_ORIENTATION),
        )
        assertEquals("1067", exif.getAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION))
    }
}
