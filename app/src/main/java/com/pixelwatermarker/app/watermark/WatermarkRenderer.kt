package com.pixelwatermarker.app.watermark

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.model.WatermarkSpec
import com.pixelwatermarker.app.model.WatermarkStyle
import kotlin.math.roundToInt

/**
 * The single source of truth for how a watermark looks: the live preview and the
 * exported JPEG both go through [render], so the preview is always WYSIWYG.
 *
 * All sizes are derived from the photo width, which keeps the mark visually
 * identical on a 12 MP shot and a 50 MP shot.
 */
class WatermarkRenderer(context: Context) {

    private val regularTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_regular) ?: Typeface.SANS_SERIF
    private val mediumTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_medium) ?: Typeface.SANS_SERIF
    private val boldTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_bold) ?: Typeface.DEFAULT_BOLD

    fun render(source: Bitmap, spec: WatermarkSpec): Bitmap {
        val barHeight = if (spec.style == WatermarkStyle.FOOTER) footerBarHeight(source.width) else 0f
        val output = Bitmap.createBitmap(
            source.width,
            source.height + barHeight.roundToInt(),
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(output)
        canvas.drawBitmap(source, 0f, 0f, null)
        when (spec.style) {
            WatermarkStyle.FLOATING -> drawFloating(canvas, source.width, source.height, spec)
            WatermarkStyle.FOOTER -> drawFooter(canvas, source.width, source.height, barHeight, spec)
        }
        return output
    }

    // ---------------------------------------------------------------- floating

    private fun drawFloating(canvas: Canvas, width: Int, height: Int, spec: WatermarkSpec) {
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val logoSize = (w * 0.074f).coerceIn(24f, 440f)
        val modelSize = (w * 0.0335f).coerceIn(12f, 210f)
        val signatureSize = modelSize * 0.66f
        val gapLogoToModel = logoSize * 0.18f
        val gapModelToSignature = modelSize * 0.26f
        val bottomInset = (w * 0.052f).coerceAtMost(height * 0.12f)
        val shadowRadius = (w * 0.0032f).coerceIn(1.5f, 16f)

        val model = fit(spec.model.trim(), w * 0.84f, modelSize, mediumTypeface, Color.WHITE, 0.012f, truncate = false)
        val signature = fit(spec.signature.trim(), w * 0.72f, signatureSize, regularTypeface, Color.WHITE, 0.055f, truncate = false)
        model.paint.setShadowLayer(shadowRadius, 0f, shadowRadius * 0.30f, Color.argb(110, 0, 0, 0))
        signature.paint.setShadowLayer(shadowRadius * 0.85f, 0f, shadowRadius * 0.26f, Color.argb(110, 0, 0, 0))

        val modelVisible = model.text.isNotEmpty()
        val signatureVisible = signature.text.isNotEmpty()
        val blockHeight = logoSize +
            (if (modelVisible) gapLogoToModel + model.height else 0f) +
            (if (signatureVisible) gapModelToSignature + signature.height else 0f)

        var top = height - bottomInset - blockHeight
        top = top.coerceAtLeast(height * 0.02f)

        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            setShadowLayer(shadowRadius, 0f, shadowRadius * 0.35f, Color.argb(100, 0, 0, 0))
        }
        GoogleLogo.draw(
            canvas = canvas,
            left = (width - logoSize) / 2f,
            top = top,
            size = logoSize,
            variant = spec.logo,
            tint = Color.WHITE,
            paint = logoPaint,
        )

        var cursor = top + logoSize
        if (modelVisible) {
            cursor += gapLogoToModel
            canvas.drawText(model.text, w / 2f, cursor - model.metrics.ascent, model.paint)
            cursor += model.height
        }
        if (signatureVisible) {
            cursor += gapModelToSignature
            canvas.drawText(signature.text, w / 2f, cursor - signature.metrics.ascent, signature.paint)
        }
    }

    // ------------------------------------------------------------------ footer

    private fun footerBarHeight(width: Int): Float = (width * 0.128f).coerceAtLeast(64f)

    private fun drawFooter(canvas: Canvas, width: Int, sourceHeight: Int, barHeight: Float, spec: WatermarkSpec) {
        if (width <= 0) return
        val w = width.toFloat()
        val barTop = sourceHeight.toFloat()

        canvas.drawRect(
            0f, barTop, w, barTop + barHeight,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE },
        )

        val padX = w * 0.045f
        val titleSize = (w * 0.0305f).coerceIn(11f, 190f)
        val subtitleSize = titleSize * 0.66f
        val rowGap = titleSize * 0.20f

        // Centre anchor: G mark + hairline divider.
        val logoSize = (barHeight * 0.40f).coerceAtLeast(18f)
        val dividerWidth = (w * 0.0009f).coerceAtLeast(1.5f)
        val logoToDivider = logoSize * 0.34f
        val groupWidth = logoSize + logoToDivider + dividerWidth
        val groupLeft = (w - groupWidth) / 2f
        val dividerX = groupLeft + logoSize + logoToDivider

        val leftLimit = groupLeft - w * 0.028f
        val leftWidth = (leftLimit - padX).coerceAtLeast(1f)
        val rightStart = dividerX + dividerWidth + w * 0.030f
        val rightWidth = (w - padX - rightStart).coerceAtLeast(1f)

        val leftTitle = fit(spec.leftTitle.trim(), leftWidth, titleSize, boldTypeface, TITLE_COLOR, 0f, truncate = true)
        val leftSubtitle = fit(spec.leftSubtitle.trim(), leftWidth, subtitleSize, regularTypeface, SUBTITLE_COLOR, 0.01f, truncate = true)
        val rightTitle = fit(spec.rightTitle.trim(), rightWidth, titleSize, boldTypeface, TITLE_COLOR, 0f, truncate = true)
        val rightSubtitle = fit(spec.rightSubtitle.trim(), rightWidth, subtitleSize, regularTypeface, SUBTITLE_COLOR, 0.01f, truncate = true)

        val twice = maxOf(
            leftTitle.height + if (leftSubtitle.text.isNotEmpty()) rowGap + leftSubtitle.height else 0f,
            rightTitle.height + if (rightSubtitle.text.isNotEmpty()) rowGap + rightSubtitle.height else 0f,
        )
        val blockTop = barTop + (barHeight - twice) / 2f

        GoogleLogo.draw(
            canvas = canvas,
            left = groupLeft,
            top = barTop + (barHeight - logoSize) / 2f,
            size = logoSize,
            variant = spec.logo,
            tint = GoogleLogo.solidColorForLightBackground(),
        )

        val dividerHeight = barHeight * 0.46f
        val dividerTop = barTop + (barHeight - dividerHeight) / 2f
        canvas.drawRoundRect(
            RectF(dividerX, dividerTop, dividerX + dividerWidth, dividerTop + dividerHeight),
            dividerWidth / 2f,
            dividerWidth / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIVIDER_COLOR },
        )

        drawColumn(canvas, leftTitle, leftSubtitle, padX, blockTop, rowGap)
        drawColumn(canvas, rightTitle, rightSubtitle, rightStart, blockTop, rowGap)
    }

    private fun drawColumn(
        canvas: Canvas,
        title: FittedText,
        subtitle: FittedText,
        x: Float,
        blockTop: Float,
        rowGap: Float,
    ) {
        if (title.text.isEmpty() && subtitle.text.isEmpty()) return
        if (title.text.isNotEmpty()) {
            canvas.drawText(title.text, x, blockTop - title.metrics.ascent, title.paint)
        }
        if (subtitle.text.isNotEmpty()) {
            canvas.drawText(
                subtitle.text,
                x,
                blockTop + title.height + rowGap - subtitle.metrics.ascent,
                subtitle.paint,
            )
        }
    }

    // ----------------------------------------------------------------- helpers

    private class FittedText(
        val text: String,
        val paint: TextPaint,
        val metrics: Paint.FontMetrics,
        val height: Float,
    )

    /**
     * Fits [text] inside [maxWidth] by shrinking the type down to 55% of the
     * requested size, then (optionally) ellipsizing. The returned paint carries the
     * final size, so baselines computed from its metrics are always correct.
     */
    private fun fit(
        text: String,
        maxWidth: Float,
        baseSize: Float,
        typeface: Typeface,
        color: Int,
        letterSpacing: Float,
        truncate: Boolean,
    ): FittedText {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseSize
            this.color = color
            this.letterSpacing = letterSpacing
        }
        val metrics = paint.fontMetrics
        if (text.isEmpty()) return FittedText("", paint, metrics, 0f)

        var size = baseSize
        while (paint.measureText(text) > maxWidth && size > baseSize * 0.55f) {
            size *= 0.95f
            paint.textSize = size
        }
        var fitted = text
        if (truncate && paint.measureText(fitted) > maxWidth) {
            fitted = TextUtils.ellipsize(fitted, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        }
        val finalMetrics = paint.fontMetrics
        return FittedText(fitted, paint, finalMetrics, finalMetrics.descent - finalMetrics.ascent)
    }

    private companion object {
        val TITLE_COLOR = Color.rgb(0x20, 0x21, 0x24)
        val SUBTITLE_COLOR = Color.rgb(0x5F, 0x63, 0x68)
        val DIVIDER_COLOR = Color.rgb(0xDA, 0xDC, 0xE0)
    }
}
