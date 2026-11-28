package com.pixelwatermarker.app.watermark

import android.graphics.Bitmap
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkSpec
import com.pixelwatermarker.app.model.WatermarkStyle
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Layout rules that are easy to regress: safe margins for tall portraits. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatermarkLayoutTest {

    private val renderer by lazy { WatermarkRenderer(RuntimeEnvironment.getApplication()) }

    @Test
    fun portraitWatermarkKeepsBottomMargin() {
        val width = 1080
        val height = 1920
        val canvas = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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
        val gap = rendered.height - lastLitRow(rendered)
        // 4.5% of the height for 9:16 portraits, i.e. at least 86 px here.
        assertTrue("bottom gap was $gap px", gap >= (height * 0.045f).toInt())
    }

    private fun lastLitRow(bitmap: Bitmap): Int {
        val row = IntArray(bitmap.width)
        for (y in bitmap.height - 1 downTo 0) {
            bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
            if (row.any { pixel -> ((pixel ushr 24) and 0xFF) > 32 && (pixel and 0xFFFFFF) != 0 }) return y
        }
        return 0
    }
}
