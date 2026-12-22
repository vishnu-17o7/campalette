package com.vishnu.campalette.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val AtelierColorScheme = lightColorScheme(
    primary = AtelierPrimary,
    onPrimary = AtelierOnPrimary,
    primaryContainer = AtelierPrimaryContainer,
    onPrimaryContainer = AtelierOnPrimaryContainer,
    secondary = AtelierSecondary,
    onSecondary = Color.White,
    secondaryContainer = AtelierSecondaryContainer,
    onSecondaryContainer = AtelierOnSecondaryContainer,
    tertiary = AtelierTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AtelierTertiaryContainer,
    onTertiaryContainer = AtelierOnTertiaryContainer,
    background = AtelierBackground,
    onBackground = AtelierOnSurface,
    surface = AtelierBackground,
    onSurface = AtelierOnSurface,
    surfaceVariant = AtelierSurfaceVariant,
    onSurfaceVariant = AtelierOnSurfaceVariant,
    outline = AtelierOutline,
    outlineVariant = AtelierOutlineVariant,
    inversePrimary = AtelierInversePrimary,
    inverseSurface = AtelierInverseSurface,
    inverseOnSurface = AtelierInverseOnSurface,
    error = AtelierError,
    onError = Color.White,
    errorContainer = AtelierErrorContainer,
    onErrorContainer = AtelierOnErrorContainer,
    surfaceTint = AtelierPrimary,
    scrim = Color.Black
)

private val AtelierDarkColorScheme = darkColorScheme(
    primary = AtelierDarkPrimary,
    onPrimary = AtelierDarkOnPrimary,
    primaryContainer = AtelierDarkPrimaryContainer,
    onPrimaryContainer = AtelierDarkOnPrimaryContainer,
    secondary = AtelierDarkSecondary,
    onSecondary = Color.Black,
    secondaryContainer = AtelierDarkSecondaryContainer,
    onSecondaryContainer = AtelierDarkOnSecondaryContainer,
    tertiary = AtelierDarkTertiary,
    onTertiary = Color.Black,
    tertiaryContainer = AtelierDarkTertiaryContainer,
    onTertiaryContainer = AtelierDarkOnTertiaryContainer,
    background = AtelierDarkBackground,
    onBackground = AtelierDarkOnSurface,
    surface = AtelierDarkBackground,
    onSurface = AtelierDarkOnSurface,
    surfaceVariant = AtelierDarkSurfaceVariant,
    onSurfaceVariant = AtelierDarkOnSurfaceVariant,
    outline = AtelierDarkOutline,
    outlineVariant = AtelierDarkOutlineVariant,
    inversePrimary = AtelierDarkInversePrimary,
    inverseSurface = AtelierDarkInverseSurface,
    inverseOnSurface = AtelierDarkInverseOnSurface,
    error = AtelierDarkError,
    onError = AtelierDarkOnError,
    errorContainer = AtelierDarkErrorContainer,
    onErrorContainer = AtelierDarkOnErrorContainer,
    surfaceTint = AtelierDarkPrimary,
    scrim = Color.Black
)

/** Semantic colors that Material's scheme has no slot for. */
@Immutable
data class AtelierColors(
    val isDark: Boolean = false,
    /** Background of filled buttons. White labels on it always reach 4.5:1. */
    val accentFill: Color = AtelierPrimary,
    val card: Color = Color.White,
    val sheet: Color = AtelierBackground,
    val sheetCard: Color = Color.White,
    /** Translucent, so it reads the same on the page, on cards, and on sheets. */
    val controlFill: Color = Color(0xFF767680).copy(alpha = 0.14f),
    val buttonFill: Color = Color(0xFF767680).copy(alpha = 0.18f),
    val segmentSelected: Color = Color.White,
    val separator: Color = Color(0xFF3C3C43).copy(alpha = 0.20f),
    val toggleOn: Color = Color(0xFF34C759),
    val toggleOff: Color = Color(0xFF787880).copy(alpha = 0.24f),
    val destructiveFill: Color = Color(0xFFE0202B),
    val toast: Color = Color(0xFF2C2C2E)
)

private val DarkAtelierColors = AtelierColors(
    isDark = true,
    accentFill = Color(0xFF0070E0),
    card = Color(0xFF1C1C1E),
    sheet = Color(0xFF1C1C1E),
    sheetCard = Color(0xFF2C2C2E),
    controlFill = Color(0xFF767680).copy(alpha = 0.26f),
    buttonFill = Color(0xFF787880).copy(alpha = 0.36f),
    segmentSelected = Color(0xFF636366),
    separator = Color(0xFFEBEBF5).copy(alpha = 0.15f),
    toggleOn = Color(0xFF30D158),
    toggleOff = Color(0xFF787880).copy(alpha = 0.40f),
    destructiveFill = Color(0xFFD92D2A),
    toast = Color(0xFF3A3A3C)
)

val LocalAtelierColors = staticCompositionLocalOf { AtelierColors() }
val LocalReducedMotion = staticCompositionLocalOf { false }

object AtelierTheme {
    val colors: AtelierColors
        @Composable
        get() = LocalAtelierColors.current
}

@Composable
fun CampaletteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAtelierColors provides if (darkTheme) DarkAtelierColors else AtelierColors()
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) AtelierDarkColorScheme else AtelierColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
