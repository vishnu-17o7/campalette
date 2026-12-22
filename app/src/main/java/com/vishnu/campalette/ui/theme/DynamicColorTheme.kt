package com.vishnu.campalette.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val ExpressiveSpatialSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 400f)
val ExpressiveEffectsSpring = spring<Float>(dampingRatio = 1.0f, stiffness = 400f)
val ExpressiveEffectsColorSpring = spring<Color>(dampingRatio = 1.0f, stiffness = 400f)

/** An accent taken from the user's palette, already adjusted so text and labels stay readable. */
@Immutable
data class PaletteAccent(
    /** For text and icons on the page, cards, and sheets. */
    val text: Color,
    /** For filled buttons with white labels. */
    val fill: Color,
    /** A quiet wash for selected rows. */
    val container: Color
)

private const val MIN_CONTRAST = 4.5
private const val NEUTRAL_CHROMA = 18.0
private const val MIN_ACCENT_CHROMA = 38.0
private const val MAX_ACCENT_CHROMA = 88.0

/** Hues this close to the error red, about 20 degrees, make buttons look destructive. */
private const val MIN_ERROR_HUE_DISTANCE = 0.35

/**
 * Picks the leading color of [palette], then its most vivid ones. Greys are skipped, and so are
 * reds that would make every control look like a delete button. Returns null when nothing is left,
 * which keeps the standard accent.
 */
fun paletteAccent(palette: List<Int>, darkTheme: Boolean): PaletteAccent? {
    val colors = palette.map(::toLch)
    val error = toLch((if (darkTheme) AtelierDarkError else AtelierError).toArgb())
    return (colors.take(1) + colors.drop(1).sortedByDescending { it.chroma })
        .filter { it.chroma >= NEUTRAL_CHROMA }
        .map { accentFrom(it, darkTheme) }
        .firstOrNull { toLch(it.text.toArgb()).hueDistance(error) >= MIN_ERROR_HUE_DISTANCE }
}

private fun accentFrom(seed: Lch, darkTheme: Boolean): PaletteAccent {
    val chroma = seed.chroma.coerceIn(MIN_ACCENT_CHROMA, MAX_ACCENT_CHROMA)
    val white = android.graphics.Color.WHITE

    val fill = readable(seed.copy(chroma = chroma, lightness = seed.lightness.coerceIn(36.0, 60.0)), -1.0) {
        ColorUtils.calculateContrast(white, it) >= MIN_CONTRAST
    }
    // The hardest surface to read on: the page in light mode, a card on a sheet in dark mode.
    val surface = if (darkTheme) 0xFF2C2C2E.toInt() else AtelierBackground.toArgb()
    val text = readable(
        seed.copy(chroma = chroma, lightness = seed.lightness.coerceIn(36.0, 76.0)),
        step = if (darkTheme) 1.0 else -1.0
    ) { ColorUtils.calculateContrast(it, surface) >= MIN_CONTRAST }

    val base = if (darkTheme) Color(0xFF1C1C1E) else Color.White
    return PaletteAccent(
        text = Color(text),
        fill = Color(fill),
        container = Color(text).copy(alpha = if (darkTheme) 0.22f else 0.11f).compositeOver(base)
    )
}

private data class Lch(val lightness: Double, val chroma: Double, val hue: Double) {
    fun toColor(): Int =
        ColorUtils.LABToColor(lightness, chroma * cos(hue), chroma * sin(hue))

    fun hueDistance(other: Lch): Double {
        val difference = abs(hue - other.hue)
        return minOf(difference, 2 * PI - difference)
    }
}

private fun toLch(color: Int): Lch {
    val lab = DoubleArray(3)
    ColorUtils.colorToLAB(color or 0xFF000000.toInt(), lab)
    return Lch(lab[0], hypot(lab[1], lab[2]), atan2(lab[2], lab[1]))
}

/** Moves lightness by [step] until [isReadable] accepts the color. Hue stays untouched. */
private inline fun readable(start: Lch, step: Double, isReadable: (Int) -> Boolean): Int {
    var candidate = start
    while (true) {
        val color = candidate.toColor()
        val next = candidate.lightness + step
        if (isReadable(color) || next !in 0.0..100.0) return color
        candidate = candidate.copy(lightness = next)
    }
}

/** Tints controls with the active palette. An empty [palette] keeps the standard accent. */
@Composable
fun DynamicThemeProvider(
    palette: List<Int>,
    content: @Composable () -> Unit
) {
    val colors = AtelierTheme.colors
    val scheme = MaterialTheme.colorScheme
    val accent = remember(palette, colors.isDark) { paletteAccent(palette, colors.isDark) }
    val accentColors = remember(accent, colors) {
        if (accent == null) colors else colors.copy(accentFill = accent.fill)
    }
    val accentScheme = remember(accent, scheme) {
        if (accent == null) {
            scheme
        } else {
            scheme.copy(
                primary = accent.text,
                primaryContainer = accent.container,
                surfaceTint = accent.text
            )
        }
    }
    // Keep one call site for content: a branch would rebuild the screens and restart the camera
    // whenever the palette turns neutral.
    CompositionLocalProvider(LocalAtelierColors provides accentColors) {
        MaterialTheme(
            colorScheme = accentScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content
        )
    }
}
