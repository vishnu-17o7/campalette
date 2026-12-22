package com.vishnu.campalette.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vishnu.campalette.R

// Manrope draws lighter than its weight numbers suggest, so each weight is nudged up slightly.
@OptIn(ExperimentalTextApi::class)
val Manrope = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            R.font.manrope_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(450))
        ),
        Font(
            R.font.manrope_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(530))
        ),
        Font(
            R.font.manrope_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(620))
        ),
        Font(
            R.font.manrope_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(720))
        )
    )
} else {
    FontFamily.SansSerif
}

private fun style(weight: FontWeight, size: Int, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

// Every slot is set. A missing one silently falls back to Roboto.
val Typography = Typography(
    displayLarge = style(FontWeight.Bold, 34, 41, -0.6),
    displayMedium = style(FontWeight.Bold, 30, 37, -0.5),
    displaySmall = style(FontWeight.Bold, 28, 34, -0.4),
    headlineLarge = style(FontWeight.Bold, 28, 34, -0.4),
    headlineMedium = style(FontWeight.Bold, 24, 30, -0.3),
    headlineSmall = style(FontWeight.SemiBold, 20, 25, -0.2),
    titleLarge = style(FontWeight.SemiBold, 20, 25, -0.2),
    titleMedium = style(FontWeight.SemiBold, 17, 22, -0.2),
    titleSmall = style(FontWeight.SemiBold, 15, 20, -0.1),
    bodyLarge = style(FontWeight.Normal, 17, 22, -0.2),
    bodyMedium = style(FontWeight.Normal, 15, 20, -0.1),
    bodySmall = style(FontWeight.Normal, 13, 18),
    labelLarge = style(FontWeight.SemiBold, 15, 20, -0.1),
    labelMedium = style(FontWeight.SemiBold, 13, 18),
    labelSmall = style(FontWeight.SemiBold, 11, 14, 0.1)
)

/** Digits of equal width, so hex codes line up from row to row. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
