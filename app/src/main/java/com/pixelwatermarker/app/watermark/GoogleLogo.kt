package com.pixelwatermarker.app.watermark

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.PathParser
import com.pixelwatermarker.app.model.LogoVariant

/**
 * Draws the Google "G" mark on a Canvas. The geometry comes from the official
 * four colour SVG (see tools/build_logo_assets.py), so the mark stays crisp at
 * any output resolution and matches the in-app vector drawables.
 */
object GoogleLogo {

    private const val GRID = 24f

    private val pathCache = HashMap<String, Path>()

    fun draw(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        variant: LogoVariant,
        tint: Int,
        paint: Paint? = null,
    ) {
        if (size <= 0f) return
        val scale = size / GRID
        val fillPaint = paint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val previousColor = fillPaint.color
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        for ((packed, data) in GOOGLE_G_LAYERS) {
            fillPaint.color = if (variant == LogoVariant.COLOR) packed.toInt() else tint
            canvas.drawPath(pathFor(data), fillPaint)
        }
        canvas.restore()
        fillPaint.color = previousColor
    }

    /** Convenience: draw the mark centred horizontally in [width]. */
    fun drawCentered(
        canvas: Canvas,
        width: Int,
        top: Float,
        size: Float,
        variant: LogoVariant,
        tint: Int,
    ) {
        draw(canvas, (width - size) / 2f, top, size, variant, tint)
    }

    fun solidColorForLightBackground(): Int = Color.rgb(0x20, 0x21, 0x24)

    private fun pathFor(data: String): Path = pathCache.getOrPut(data) {
        PathParser.createPathFromPathData(data)
    }
}
