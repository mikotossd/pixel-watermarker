package com.pixelwatermarker.app.data

import android.content.Context
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkStyle

/**
 * Remembers the two choices a returning user should never have to touch again:
 * the watermark style, the G mark variant and the personal signature.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("watermark_settings", Context.MODE_PRIVATE)

    var style: WatermarkStyle
        get() = runCatching {
            WatermarkStyle.valueOf(prefs.getString(KEY_STYLE, null) ?: WatermarkStyle.FLOATING.name)
        }.getOrDefault(WatermarkStyle.FLOATING)
        set(value) = prefs.edit().putString(KEY_STYLE, value.name).apply()

    var logo: LogoVariant
        get() = runCatching {
            LogoVariant.valueOf(prefs.getString(KEY_LOGO, null) ?: LogoVariant.COLOR.name)
        }.getOrDefault(LogoVariant.COLOR)
        set(value) = prefs.edit().putString(KEY_LOGO, value.name).apply()

    var signature: String
        get() = prefs.getString(KEY_SIGNATURE, DEFAULT_SIGNATURE) ?: DEFAULT_SIGNATURE
        set(value) = prefs.edit().putString(KEY_SIGNATURE, value).apply()

    /** Floating watermark text colour, stored as `#RRGGBB`. */
    var textColorHex: String
        get() = prefs.getString(KEY_TEXT_COLOR, DEFAULT_TEXT_COLOR) ?: DEFAULT_TEXT_COLOR
        set(value) = prefs.edit().putString(KEY_TEXT_COLOR, value).apply()

    private companion object {
        const val KEY_STYLE = "style"
        const val KEY_LOGO = "logo"
        const val KEY_SIGNATURE = "signature"
        const val DEFAULT_SIGNATURE = "#TeamPixel"
        const val KEY_TEXT_COLOR = "text_color"
        const val DEFAULT_TEXT_COLOR = "#FFFFFF"
    }
}
