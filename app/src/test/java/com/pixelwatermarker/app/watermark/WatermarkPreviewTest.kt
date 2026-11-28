package com.pixelwatermarker.app.watermark

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkSpec
import com.pixelwatermarker.app.model.WatermarkStyle
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders real bitmaps with the production renderer so the layout can be reviewed
 * without a device. Output goes to the build/preview folder as PNG files.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatermarkPreviewTest {

    private val outputDir = File("build/preview").apply { mkdirs() }

    @Test
    fun renderAllVariants() {
        val renderer = WatermarkRenderer(RuntimeEnvironment.getApplication())
        val samples = listOf("portrait", "landscape", "bright")

        for (sample in samples) {
            val source = loadSample(sample) ?: error("missing sample $sample")
            val floating = renderer.render(
                source,
                WatermarkSpec(
                    style = WatermarkStyle.FLOATING,
                    logo = LogoVariant.COLOR,
                    model = "Pixel 9 Pro XL",
                    signature = "#TeamPixel",
                ),
            )
            write(sample + "-floating-color", floating)

            val floatingSolid = renderer.render(
                source,
                WatermarkSpec(
                    style = WatermarkStyle.FLOATING,
                    logo = LogoVariant.SOLID,
                    model = "Pixel 9 Pro XL",
                    signature = "#TeamPixel",
                ),
            )
            write(sample + "-floating-solid", floatingSolid)

            val footer = renderer.render(
                source,
                WatermarkSpec(
                    style = WatermarkStyle.FOOTER,
                    logo = LogoVariant.COLOR,
                    model = "Pixel 9 Pro XL",
                    signature = "#TeamPixel",
                    leftTitle = "Pixel 9 Pro XL · 广角 · 24mm",
                    leftSubtitle = "2026.11.28  18:47",
                    rightTitle = "f/1.68 · 1/120s · ISO 320",
                    rightSubtitle = "22.31930°N  114.16940°E",
                ),
            )
            write(sample + "-footer-color", footer)
        }
    }

    /** White text on a white photo is the worst case for legibility. */
    @Test
    fun renderOnWhiteBackground() {
        val renderer = WatermarkRenderer(RuntimeEnvironment.getApplication())
        val canvasBitmap = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        canvasBitmap.eraseColor(android.graphics.Color.WHITE)
        val floating = renderer.render(
            canvasBitmap,
            WatermarkSpec(
                style = WatermarkStyle.FLOATING,
                logo = LogoVariant.SOLID,
                model = "Pixel 9 Pro XL",
                signature = "#TeamPixel",
            ),
        )
        write("white-floating-solid", floating)
    }

    private fun loadSample(name: String): Bitmap? {
        val stream = javaClass.classLoader?.getResourceAsStream("photos/$name.jpg") ?: return null
        return stream.use { BitmapFactory.decodeStream(it) }
    }

    private fun write(name: String, bitmap: Bitmap) {
        val file = File(outputDir, "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("preview -> ${file.absolutePath} (${bitmap.width}x${bitmap.height})")
    }
}
