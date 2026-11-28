package com.pixelwatermarker.app.watermark

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkSpec
import com.pixelwatermarker.app.model.WatermarkStyle
import java.io.File
import org.junit.Assert.assertEquals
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

            val gold = renderer.render(
                source,
                WatermarkSpec(
                    style = WatermarkStyle.FLOATING,
                    logo = LogoVariant.SOLID,
                    model = "Pixel 9 Pro XL",
                    signature = "#TeamPixel",
                    textColor = 0xFFFFD54F.toInt(),
                ),
            )
            write(sample + "-floating-gold", gold)

            if (sample == "portrait") {
                val longFooter = renderer.render(
                    source,
                    WatermarkSpec(
                        style = WatermarkStyle.FOOTER,
                        logo = LogoVariant.COLOR,
                        model = "Pixel 9 Pro XL",
                        leftTitle = "Pixel 9 Pro XL · Ultra wide · 13mm · HDR+ · Night Sight",
                        leftSubtitle = "2026.11.28  18:47",
                        rightTitle = "f/1.7 · 1/8s · ISO 3200",
                        rightSubtitle = "22.31930°N  114.16940°E",
                    ),
                )
                write(sample + "-footer-long-text", longFooter)
            }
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

        val black = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        black.eraseColor(android.graphics.Color.BLACK)
        write(
            "black-floating-solid",
            renderer.render(
                black,
                WatermarkSpec(
                    style = WatermarkStyle.FLOATING,
                    logo = LogoVariant.SOLID,
                    model = "Pixel 9 Pro XL",
                    signature = "#TeamPixel",
                ),
            ),
        )
    }

    /**
     * Floating text must sit on the photo's centre line. The dark background makes the
     * white glyphs easy to isolate, and a couple of pixels of tolerance covers antialiasing.
     */
    @Test
    fun floatingContentIsHorizontallyCentred() {
        val renderer = WatermarkRenderer(RuntimeEnvironment.getApplication())
        val canvas = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888)
        canvas.eraseColor(android.graphics.Color.BLACK)
        val rendered = renderer.render(
            canvas,
            WatermarkSpec(
                style = WatermarkStyle.FLOATING,
                logo = LogoVariant.SOLID,
                model = "Pixel 9 Pro XL",
                signature = "#TeamPixel",
            ),
        )
        val bounds = whitePixelBounds(rendered, fromY = (rendered.height * 0.7f).toInt())
        val centre = (bounds.first + bounds.second) / 2f
        assertEquals(rendered.width / 2f, centre, 2.5f)
    }

    private fun whitePixelBounds(bitmap: Bitmap, fromY: Int): Pair<Int, Int> {
        var minX = bitmap.width
        var maxX = 0
        val row = IntArray(bitmap.width)
        for (y in fromY until bitmap.height) {
            bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
            for (x in row.indices) {
                val pixel = row[x]
                val alpha = (pixel ushr 24) and 0xFF
                val luminance = (android.graphics.Color.red(pixel) + android.graphics.Color.green(pixel) +
                    android.graphics.Color.blue(pixel)) / 3
                if (alpha > 32 && luminance > 200) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
        }
        return minX to maxX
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
