package com.pixelwatermarker.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.pixelwatermarker.app.R

/** Google Sans, bundled with the app (see tools/fetch_font.py). */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_bold, FontWeight.Bold),
)

private val Base = Typography()

/** Material 3 type scale with every role set in Google Sans. */
val GoogleSansTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = GoogleSans),
    displayMedium = Base.displayMedium.copy(fontFamily = GoogleSans),
    displaySmall = Base.displaySmall.copy(fontFamily = GoogleSans),
    headlineLarge = Base.headlineLarge.copy(fontFamily = GoogleSans),
    headlineMedium = Base.headlineMedium.copy(fontFamily = GoogleSans),
    headlineSmall = Base.headlineSmall.copy(fontFamily = GoogleSans),
    titleLarge = Base.titleLarge.copy(fontFamily = GoogleSans),
    titleMedium = Base.titleMedium.copy(fontFamily = GoogleSans),
    titleSmall = Base.titleSmall.copy(fontFamily = GoogleSans),
    bodyLarge = Base.bodyLarge.copy(fontFamily = GoogleSans),
    bodyMedium = Base.bodyMedium.copy(fontFamily = GoogleSans),
    bodySmall = Base.bodySmall.copy(fontFamily = GoogleSans),
    labelLarge = Base.labelLarge.copy(fontFamily = GoogleSans),
    labelMedium = Base.labelMedium.copy(fontFamily = GoogleSans),
    labelSmall = Base.labelSmall.copy(fontFamily = GoogleSans),
)
