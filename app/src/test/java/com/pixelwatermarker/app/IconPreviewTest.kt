package com.pixelwatermarker.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the adaptive launcher icon exactly as Android would compose it, so the
 * artwork can be reviewed (and regression-checked) without a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconPreviewTest {

    private val outputDir = File("build/preview").apply { mkdirs() }

    @Test
    fun renderAdaptiveIcon() {
        val context = RuntimeEnvironment.getApplication()
        val background = context.getDrawable(R.drawable.ic_launcher_background)!!
        val foreground = context.getDrawable(R.drawable.ic_launcher_foreground)!!
        val monochrome = context.getDrawable(R.drawable.ic_launcher_monochrome)!!

        // Square composition (what launchers with a rounded-square mask show).
        val full = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val fullCanvas = Canvas(full)
        background.setBounds(0, 0, 512, 512)
        background.draw(fullCanvas)
        foreground.setBounds(0, 0, 512, 512)
        foreground.draw(fullCanvas)
        save("icon-512", full)

        // Circular mask, the most common Pixel shape.
        val circle = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val circleCanvas = Canvas(circle)
        val clip = Path().apply { addCircle(256f, 256f, 256f, Path.Direction.CW) }
        circleCanvas.clipPath(clip)
        background.setBounds(0, 0, 512, 512)
        background.draw(circleCanvas)
        foreground.setBounds(0, 0, 512, 512)
        foreground.draw(circleCanvas)
        save("icon-circle", circle)

        // How it looks at launcher size, scaled up so it is easier to judge.
        val small = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        val smallCanvas = Canvas(small)
        background.setBounds(0, 0, 48, 48)
        background.draw(smallCanvas)
        foreground.setBounds(0, 0, 48, 48)
        foreground.draw(smallCanvas)
        save("icon-48-upscaled", Bitmap.createScaledBitmap(small, 384, 384, false))

        // Themed icon: monochrome layer drawn in the system tint colour.
        val themed = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val themedCanvas = Canvas(themed).apply { drawColor(android.graphics.Color.WHITE) }
        val tint = Paint().apply { colorFilter = android.graphics.PorterDuffColorFilter(
            0xFF1A73E8.toInt(), android.graphics.PorterDuff.Mode.SRC_IN) }
        themedCanvas.saveLayer(null, tint)
        monochrome.setBounds(0, 0, 512, 512)
        monochrome.draw(themedCanvas)
        themedCanvas.restore()
        save("icon-monochrome", themed)
    }

    private fun save(name: String, bitmap: Bitmap) {
        val file = File(outputDir, "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("icon -> ${file.absolutePath}")
    }
}
