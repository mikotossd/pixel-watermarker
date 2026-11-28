package com.pixelwatermarker.app.ui

/** Parses `#RRGGBB` (the `#` is optional) into an opaque ARGB colour. */
fun parseHexColor(input: String): Int? {
    val cleaned = input.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    if (!cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return (0xFF000000L or cleaned.toLong(16)).toInt()
}

/** Formats an ARGB colour as `#RRGGBB`. */
fun formatHexColor(color: Int): String = String.format("#%06X", color and 0xFFFFFF)

/** Keeps the field readable while typing: strips junk, upper-cases, re-adds the `#`. */
fun normalizeHexInput(input: String): String {
    val body = input.removePrefix("#").filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
    return "#" + body.uppercase().take(6)
}
