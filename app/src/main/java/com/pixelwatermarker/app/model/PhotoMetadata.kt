package com.pixelwatermarker.app.model

/**
 * EXIF facts read from the selected photo. Every field is already human readable,
 * so the UI can drop it straight into an editable text field.
 */
data class PhotoMetadata(
    val width: Int = 0,
    val height: Int = 0,
    val model: String = "",
    val lens: String = "",
    val exposure: String = "",
    val takenAt: String = "",
    /** Capture time in epoch millis (0 when unknown); used for the MediaStore row. */
    val takenAtMillis: Long = 0L,
    val coordinates: String = "",
) {
    /** Floating style: second layer text. */
    val modelLine: String get() = model

    /** Footer left column, first line: lens and mode. */
    val leftTitleLine: String
        get() = listOf(model, lens).filter { it.isNotBlank() }.distinct().joinToString(" · ")

    /** Footer right column, first line. */
    val rightTitleLine: String get() = exposure

    companion object {
        val EMPTY = PhotoMetadata()
    }
}