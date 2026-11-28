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
        val shadowRadius = (w * 0.006f).coerceIn(2f, 28f)

        val model = fitCentred(
            text = spec.model.trim(),
            maxWidth = w * 0.84f,
            baseSize = modelSize,
            typeface = mediumTypeface,
            color = Color.WHITE,
            letterSpacing = 0.012f,
        )
        val signature = fitCentred(
            text = spec.signature.trim(),
            maxWidth = w * 0.72f,
            baseSize = signatureSize,
            typeface = regularTypeface,
            color = Color.WHITE,
            letterSpacing = 0.055f,
        )
        model.paint.setShadowLayer(shadowRadius, 0f, shadowRadius * 0.35f, Color.argb(200, 0, 0, 0))
        signature.paint.setShadowLayer(shadowRadius * 0.85f, 0f, shadowRadius * 0.30f, Color.argb(200, 0, 0, 0))

        val modelVisible = model.text.isNotEmpty()
        val signatureVisible = signature.text.isNotEmpty()
        val blockHeight = logoSize +
            (if (modelVisible) gapLogoToModel + model.height else 0f) +
            (if (signatureVisible) gapModelToSignature + signature.height else 0f)

        var top = height - bottomInset - blockHeight
        top = top.coerceAtLeast(height * 0.02f)

        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            setShadowLayer(shadowRadius, 0f, shadowRadius * 0.35f, Color.argb(190, 0, 0, 0))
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
            canvas.drawText(model.text, w / 2f + model.opticalShift, cursor - model.metrics.ascent, model.paint)
            cursor += model.height
        }
        if (signatureVisible) {
            cursor += gapModelToSignature
            canvas.drawText(
                signature.text,
                w / 2f + signature.opticalShift,
                cursor - signature.metrics.ascent,
                signature.paint,
            )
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
        val titleBase = (w * 0.0305f).coerceIn(11f, 190f)
        val subtitleBase = titleBase * 0.66f
        val rowGap = titleBase * 0.22f

        // Centre anchor: G mark + hairline divider.
        val logoSize = (barHeight * 0.38f).coerceAtLeast(18f)
        val dividerWidth = (w * 0.0009f).coerceAtLeast(1.5f)
        val logoToDivider = logoSize * 0.34f
        val groupWidth = logoSize + logoToDivider + dividerWidth
        val groupLeft = (w - groupWidth) / 2f
        val dividerX = groupLeft + logoSize + logoToDivider

        val leftLimit = groupLeft - w * 0.028f
        val rightStart = dividerX + dividerWidth + w * 0.030f
        val leftWidth = (leftLimit - padX).coerceAtLeast(1f)
        val rightWidth = (w - padX - rightStart).coerceAtLeast(1f)

        val leftTitle = spec.leftTitle.trim()
        val leftSubtitle = spec.leftSubtitle.trim()
        val rightTitle = spec.rightTitle.trim()
        val rightSubtitle = spec.rightSubtitle.trim()

        // Both columns share one type size, so their baselines sit on the same line.
        val titleScale = minOf(
            requiredScale(leftTitle, leftWidth, titleBase, boldTypeface),
            requiredScale(rightTitle, rightWidth, titleBase, boldTypeface),
        ).coerceIn(MIN_SCALE, 1f)
        val subtitleScale = minOf(
            requiredScale(leftSubtitle, leftWidth, subtitleBase, regularTypeface),
            requiredScale(rightSubtitle, rightWidth, subtitleBase, regularTypeface),
        ).coerceIn(MIN_SCALE, 1f)

        val titlePaint = textPaint(boldTypeface, titleBase * titleScale, TITLE_COLOR, 0f)
        val subtitlePaint = textPaint(regularTypeface, subtitleBase * subtitleScale, SUBTITLE_COLOR, 0.01f)
        titlePaint.textAlign = Paint.Align.LEFT
        subtitlePaint.textAlign = Paint.Align.LEFT

        val titleMetrics = titlePaint.fontMetrics
        val subtitleMetrics = subtitlePaint.fontMetrics
        val titleHeight = titleMetrics.descent - titleMetrics.ascent
        val subtitleHeight = subtitleMetrics.descent - subtitleMetrics.ascent
        val hasSubtitle = leftSubtitle.isNotEmpty() || rightSubtitle.isNotEmpty()

        val blockHeight = titleHeight + if (hasSubtitle) rowGap + subtitleHeight else 0f
        val blockTop = barTop + (barHeight - blockHeight) / 2f
        val titleBaseline = blockTop - titleMetrics.ascent
        val subtitleBaseline = titleBaseline + titleMetrics.descent + rowGap - subtitleMetrics.ascent

        drawColumnLeftAligned(
            canvas = canvas,
            title = ellipsize(leftTitle, titlePaint, leftWidth),
            subtitle = ellipsize(leftSubtitle, subtitlePaint, leftWidth),
            x = padX,
            titleBaseline = titleBaseline,
            subtitleBaseline = subtitleBaseline,
            titlePaint = titlePaint,
            subtitlePaint = subtitlePaint,
        )
        drawColumnLeftAligned(
            canvas = canvas,
            title = ellipsize(rightTitle, titlePaint, rightWidth),
            subtitle = ellipsize(rightSubtitle, subtitlePaint, rightWidth),
            x = rightStart,
            titleBaseline = titleBaseline,
            subtitleBaseline = subtitleBaseline,
            titlePaint = titlePaint,
            subtitlePaint = subtitlePaint,
        )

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
    }

    private fun drawColumnLeftAligned(
        canvas: Canvas,
        title: String,
        subtitle: String,
        x: Float,
        titleBaseline: Float,
        subtitleBaseline: Float,
        titlePaint: TextPaint,
        subtitlePaint: TextPaint,
    ) {
        when {
            title.isNotEmpty() && subtitle.isNotEmpty() -> {
                canvas.drawText(title, x, titleBaseline, titlePaint)
                canvas.drawText(subtitle, x, subtitleBaseline, subtitlePaint)
            }
            title.isNotEmpty() -> canvas.drawText(title, x, titleBaseline, titlePaint)
            subtitle.isNotEmpty() -> canvas.drawText(subtitle, x, titleBaseline, subtitlePaint)
        }
    }

    // ----------------------------------------------------------------- helpers

    private class FittedText(
        val text: String,
        val paint: TextPaint,
        val metrics: Paint.FontMetrics,
        val height: Float,
        val opticalShift: Float,
    )

    /**
     * Fits [text] inside [maxWidth] by shrinking the type down to [MIN_SCALE] of the
     * requested size. The returned paint carries the final size and is centre aligned,
     * so the caller only needs the optical shift caused by letter spacing.
     */
    private fun fitCentred(
        text: String,
        maxWidth: Float,
        baseSize: Float,
        typeface: Typeface,
        color: Int,
        letterSpacing: Float,
    ): FittedText {
        val paint = textPaint(typeface, baseSize, color, letterSpacing)
        paint.textAlign = Paint.Align.CENTER
        val metrics = paint.fontMetrics
        val shift = paint.textSize * letterSpacing / 2f
        if (text.isEmpty()) return FittedText("", paint, metrics, 0f, shift)

        var size = baseSize
        while (paint.measureText(text) > maxWidth && size > baseSize * MIN_SCALE) {
            size *= 0.95f
            paint.textSize = size
        }
        val finalMetrics = paint.fontMetrics
        return FittedText(
            text = text,
            paint = paint,
            metrics = finalMetrics,
            height = finalMetrics.descent - finalMetrics.ascent,
            opticalShift = paint.textSize * letterSpacing / 2f,
        )
    }

    private fun textPaint(
        typeface: Typeface,
        size: Float,
        color: Int,
        letterSpacing: Float,
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = size
        this.color = color
        this.letterSpacing = letterSpacing
    }

    /** How much the type has to shrink for [text] to fit, clamped to [MIN_SCALE]..1. */
    private fun requiredScale(text: String, maxWidth: Float, baseSize: Float, typeface: Typeface): Float {
        if (text.isEmpty()) return 1f
        val paint = textPaint(typeface, baseSize, Color.BLACK, 0f)
        val measured = paint.measureText(text)
        if (measured <= maxWidth || measured <= 0f) return 1f
        return (maxWidth / measured).coerceIn(MIN_SCALE, 1f)
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private companion object {
        const val MIN_SCALE = 0.55f
        val TITLE_COLOR = Color.rgb(0x20, 0x21, 0x24)
        val SUBTITLE_COLOR = Color.rgb(0x5F, 0x63, 0x68)
        val DIVIDER_COLOR = Color.rgb(0xDA, 0xDC, 0xE0)
    }
}
