package com.vishnu.campalette.ui.theme

import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaletteAccentTest {
    @Test
    fun everyAccentIsReadableInBothThemes() {
        val hues = 0 until 360 step 15
        val seeds = hues.flatMap { hue ->
            listOf(0.15f, 0.5f, 0.85f).map { Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.8f, it)) }
        }
        listOf(false, true).forEach { dark ->
            val surfaces = if (dark) {
                listOf(Color.BLACK, 0xFF1C1C1E.toInt(), 0xFF2C2C2E.toInt())
            } else {
                listOf(Color.WHITE, 0xFFF2F2F7.toInt())
            }
            val accents = seeds.mapNotNull { paletteAccent(listOf(it), dark) }
            assertTrue("most hues give an accent", accents.size > seeds.size / 2)
            accents.forEach { accent ->
                val fill = accent.fill.toArgb()
                val text = accent.text.toArgb()
                assertTrue(ColorUtils.calculateContrast(Color.WHITE, fill) >= 4.5)
                surfaces.forEach { assertTrue(ColorUtils.calculateContrast(text, it) >= 4.5) }
            }
        }
    }

    @Test
    fun neutralAndEmptyPalettesKeepTheStandardAccent() {
        assertNull(paletteAccent(emptyList(), darkTheme = false))
        assertNull(paletteAccent(listOf(Color.WHITE, Color.GRAY, 0xFF483830.toInt()), darkTheme = true))
    }

    @Test
    fun redsAreSkippedBecauseTheyLookLikeDeleteButtons() {
        val scarlet = 0xFFC01008.toInt()
        val maroon = 0xFF701008.toInt()
        val blue = 0xFF2F6FB0.toInt()
        listOf(false, true).forEach { dark ->
            assertNull(paletteAccent(listOf(scarlet, maroon), dark))
            val accent = paletteAccent(listOf(scarlet, blue), dark)
            assertNotNull(accent)
            assertEquals(paletteAccent(listOf(blue), dark), accent)
        }
    }
}
