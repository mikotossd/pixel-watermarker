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
 * identical on a 12 MP landscape shot and a 50 MP portrait shot.
 */
class WatermarkRenderer(context: Context) {

    private val regularTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_regular) ?: Typeface.SANS_SERIF
    private val mediumTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_medium) ?: Typeface.SANS_SERIF
    private val boldTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.google_sans_bold) ?: Typeface.DEFAULT_BOLD

    fun render(source: Bitmap, spec: WatermarkSpec): Bitmap {
        val barHeight = if (spec.style == WatermarkStyle.FOOTER) {
            val nominal = footerBarHeight(source.width)
            val needed = footerContentHeight(source.width, nominal, spec)
            maxOf(nominal, needed)
        } else {
            0f
        }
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
        // A real margin on tall portraits too: 5.2% of the width, never less than 4.5%
        // of the height, capped so landscape shots do not drift up the frame.
        val bottomInset = maxOf(w * 0.052f, height * 0.045f)
            .coerceAtMost(minOf(height * 0.10f, w * 0.10f))
        val shadowRadius = (w * 0.006f).coerceIn(2f, 28f)

        val textColor = spec.textColor
        val model = fitCentred(
            text = spec.model.trim(),
            maxWidth = w * 0.84f,
            baseSize = modelSize,
            typeface = mediumTypeface,
            color = textColor,
            letterSpacing = 0.012f,
        )
        val signature = fitCentred(
            text = spec.signature.trim(),
            maxWidth = w * 0.72f,
            baseSize = signatureSize,
            typeface = regularTypeface,
            color = textColor,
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
            tint = textColor,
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

    /** Layout numbers shared by measuring and drawing, so the bar can grow to fit wrapped text. */
    private class FooterLayout(
        val padX: Float,
        val logoSize: Float,
        val groupLeft: Float,
        val dividerX: Float,
        val dividerWidth: Float,
        val leftWidth: Float,
        val rightWidth: Float,
        val rightStart: Float,
        val titleSize: Float,
        val subtitleSize: Float,
        val leftTitleLines: List<String>,
        val rightTitleLines: List<String>,
        val leftSubtitle: String,
        val rightSubtitle: String,
        val titleHeight: Float,
        val subtitleHeight: Float,
        val rowGap: Float,
        val blockHeight: Float,
    )

    private fun footerLayout(w: Float, nominalBar: Float, spec: WatermarkSpec): FooterLayout {
        val padX = w * 0.042f
        val titleBase = (w * 0.0305f).coerceIn(11f, 190f)
        val subtitleBase = titleBase * 0.66f
        val rowGap = titleBase * 0.22f

        val logoSize = (nominalBar * 0.38f).coerceAtLeast(18f)
        val dividerWidth = (w * 0.0009f).coerceAtLeast(1.5f)
        val logoToDivider = logoSize * 0.34f
        val groupWidth = logoSize + logoToDivider + dividerWidth
        val groupLeft = (w - groupWidth) / 2f
        val dividerX = groupLeft + logoSize + logoToDivider

        val leftLimit = groupLeft - w * 0.026f
        val rightStart = dividerX + dividerWidth + w * 0.028f
        val leftWidth = (leftLimit - padX).coerceAtLeast(1f)
        val rightWidth = (w - padX - rightStart).coerceAtLeast(1f)

        val leftTitle = spec.leftTitle.trim()
        val rightTitle = spec.rightTitle.trim()

        // Prefer one line: shrink a little before letting the text wrap.
        var titleSize = titleBase
        val singleLineFloor = titleBase * 0.86f
        while (titleSize > singleLineFloor &&
            (!fitsOneLine(leftTitle, leftWidth, titleSize, boldTypeface) ||
                !fitsOneLine(rightTitle, rightWidth, titleSize, boldTypeface))
        ) {
            titleSize *= 0.97f
        }

        val titlePaint = textPaint(boldTypeface, titleSize, TITLE_COLOR, 0f)
        val leftTitleLines = wrapToLines(leftTitle, titlePaint, leftWidth, MAX_TITLE_LINES)
        val rightTitleLines = wrapToLines(rightTitle, titlePaint, rightWidth, MAX_TITLE_LINES)
        val titleMetrics = titlePaint.fontMetrics
        val titleHeight = titleMetrics.descent - titleMetrics.ascent

        val subtitlePaint = textPaint(regularTypeface, subtitleBase, SUBTITLE_COLOR, 0.01f)
        val leftSubtitle = ellipsize(spec.leftSubtitle.trim(), subtitlePaint, leftWidth)
        val rightSubtitle = ellipsize(spec.rightSubtitle.trim(), subtitlePaint, rightWidth)
        val subtitleMetrics = subtitlePaint.fontMetrics
        val subtitleHeight = subtitleMetrics.descent - subtitleMetrics.ascent

        val titleLines = maxOf(leftTitleLines.size, rightTitleLines.size, 1)
        val hasSubtitle = leftSubtitle.isNotEmpty() || rightSubtitle.isNotEmpty()
        val blockHeight = titleHeight * titleLines + if (hasSubtitle) rowGap + subtitleHeight else 0f

        return FooterLayout(
            padX = padX,
            logoSize = logoSize,
            groupLeft = groupLeft,
            dividerX = dividerX,
            dividerWidth = dividerWidth,
            leftWidth = leftWidth,
            rightWidth = rightWidth,
            rightStart = rightStart,
            titleSize = titleSize,
            subtitleSize = subtitleBase,
            leftTitleLines = leftTitleLines,
            rightTitleLines = rightTitleLines,
            leftSubtitle = leftSubtitle,
            rightSubtitle = rightSubtitle,
            titleHeight = titleHeight,
            subtitleHeight = subtitleHeight,
            rowGap = rowGap,
            blockHeight = blockHeight,
        )
    }

    private fun footerContentHeight(width: Int, nominalBar: Float, spec: WatermarkSpec): Float {
        val w = width.toFloat()
        val layout = footerLayout(w, nominalBar, spec)
        val padding = layout.titleSize * 0.7f
        return layout.blockHeight + padding * 2f
    }

    private fun drawFooter(canvas: Canvas, width: Int, sourceHeight: Int, barHeight: Float, spec: WatermarkSpec) {
        if (width <= 0) return
        val w = width.toFloat()
        val barTop = sourceHeight.toFloat()
        val layout = footerLayout(w, footerBarHeight(width), spec)

        canvas.drawRect(
            0f, barTop, w, barTop + barHeight,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE },
        )

        val titlePaint = textPaint(boldTypeface, layout.titleSize, TITLE_COLOR, 0f)
        val subtitlePaint = textPaint(regularTypeface, layout.subtitleSize, SUBTITLE_COLOR, 0.01f)
        titlePaint.textAlign = Paint.Align.LEFT
        subtitlePaint.textAlign = Paint.Align.LEFT
        val titleMetrics = titlePaint.fontMetrics
        val subtitleMetrics = subtitlePaint.fontMetrics

        val blockTop = barTop + (barHeight - layout.blockHeight) / 2f
        val titleLines = maxOf(layout.leftTitleLines.size, layout.rightTitleLines.size, 1)

        layout.leftTitleLines.forEachIndexed { index, line ->
            canvas.drawText(
                line,
                layout.padX,
                blockTop + index * layout.titleHeight - titleMetrics.ascent,
                titlePaint,
            )
        }
        layout.rightTitleLines.forEachIndexed { index, line ->
            canvas.drawText(
                line,
                layout.rightStart,
                blockTop + index * layout.titleHeight - titleMetrics.ascent,
                titlePaint,
            )
        }

        val subtitleBaseline = blockTop + titleLines * layout.titleHeight +
            layout.rowGap - subtitleMetrics.ascent
        if (layout.leftSubtitle.isNotEmpty()) {
            canvas.drawText(layout.leftSubtitle, layout.padX, subtitleBaseline, subtitlePaint)
        }
        if (layout.rightSubtitle.isNotEmpty()) {
            canvas.drawText(layout.rightSubtitle, layout.rightStart, subtitleBaseline, subtitlePaint)
        }

        GoogleLogo.draw(
            canvas = canvas,
            left = layout.groupLeft,
            top = barTop + (barHeight - layout.logoSize) / 2f,
            size = layout.logoSize,
            variant = spec.logo,
            tint = GoogleLogo.solidColorForLightBackground(),
        )

        val dividerHeight = barHeight * 0.46f
        val dividerTop = barTop + (barHeight - dividerHeight) / 2f
        canvas.drawRoundRect(
            RectF(layout.dividerX, dividerTop, layout.dividerX + layout.dividerWidth, dividerTop + dividerHeight),
            layout.dividerWidth / 2f,
            layout.dividerWidth / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIVIDER_COLOR },
        )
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
        if (text.isEmpty()) {
            return FittedText("", paint, paint.fontMetrics, 0f, 0f)
        }
        var size = baseSize
        while (paint.measureText(text) > maxWidth && size > baseSize * MIN_SCALE) {
            size *= 0.95f
            paint.textSize = size
        }
        val metrics = paint.fontMetrics
        return FittedText(
            text = text,
            paint = paint,
            metrics = metrics,
            height = metrics.descent - metrics.ascent,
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

    private fun fitsOneLine(text: String, maxWidth: Float, size: Float, typeface: Typeface): Boolean {
        if (text.isEmpty()) return true
        return textPaint(typeface, size, Color.BLACK, 0f).measureText(text) <= maxWidth
    }

    /**
     * Greedy wrap that keeps whole words (and, for CJK, characters) together. The last
     * line is ellipsized if it still overflows, so text is never clipped mid-glyph.
     */
    private fun wrapToLines(text: String, paint: TextPaint, maxWidth: Float, maxLines: Int): List<String> {
        if (text.isEmpty()) return emptyList()
        if (paint.measureText(text) <= maxWidth) return listOf(text)

        val usesSpaces = text.contains(' ')
        val tokens = if (usesSpaces) text.split(' ') else text.map { it.toString() }
        val joiner = if (usesSpaces) " " else ""
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        var index = 0

        while (index < tokens.size) {
            val token = tokens[index]
            val candidate = if (current.isEmpty()) token else current.toString() + joiner + token
            when {
                current.isEmpty() || paint.measureText(candidate) <= maxWidth -> {
                    current = StringBuilder(candidate)
                    index++
                }
                lines.size == maxLines - 1 -> {
                    // Last permitted line: keep appending, the ellipsis below trims it.
                    current = StringBuilder(candidate)
                    index++
                }
                else -> {
                    lines += current.toString()
                    current = StringBuilder()
                }
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        if (lines.isEmpty()) return listOf(ellipsize(text, paint, maxWidth))
        lines[lines.size - 1] = ellipsize(lines.last(), paint, maxWidth)
        return lines
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private companion object {
        const val MIN_SCALE = 0.55f
        const val MAX_TITLE_LINES = 2
        val TITLE_COLOR = Color.rgb(0x20, 0x21, 0x24)
        val SUBTITLE_COLOR = Color.rgb(0x5F, 0x63, 0x68)
        val DIVIDER_COLOR = Color.rgb(0xDA, 0xDC, 0xE0)
    }
}