package com.pixelwatermarker.app.model

/** The two watermark layouts the app ships with. */
enum class WatermarkStyle {
    /** White logo, model name and signature floating over the bottom of the photo. */
    FLOATING,

    /** A white information bar appended below the photo. */
    FOOTER,
}

/** How the Google "G" mark is painted. */
enum class LogoVariant {
    /** A single flat colour (white on the photo, near-black on the white bar). */
    SOLID,

    /** Google's official four colour mark. */
    COLOR,
}

/**
 * Everything the renderer needs to draw a watermark. Text is pre-formatted by the
 * ViewModel so the renderer stays a pure function of bitmap + spec.
 */
data class WatermarkSpec(
    val style: WatermarkStyle = WatermarkStyle.FLOATING,
    val logo: LogoVariant = LogoVariant.COLOR,
    /** Layer 2 of the floating style / device name used by the footer. */
    val model: String = "",
    /** Layer 3 of the floating style. Empty means "hide this layer". */
    val signature: String = "",
    /** Footer left column, first line: lens + shooting mode. */
    val leftTitle: String = "",
    /** Footer left column, second line: capture time. */
    val leftSubtitle: String = "",
    /** Footer right column, first line: camera parameters. */
    val rightTitle: String = "",
    /** Footer right column, second line: GPS coordinates. */
    val rightSubtitle: String = "",
    /** Floating style text colour (also used for the mono G mark). ARGB. */
    val textColor: Int = 0xFFFFFFFF.toInt(),
)
