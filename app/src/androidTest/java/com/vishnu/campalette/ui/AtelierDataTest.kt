package com.vishnu.campalette.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vishnu.campalette.PaletteColor
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AtelierDataTest {
    @Test
    fun mutedOrangesSurviveExtraction() {
        val leather = 0xFF9C7C60.toInt()
        val palette = extract(stripes(leather, 0xFF2F6FB0.toInt()))

        assertTrue("$palette", palette.any { it.isCloseTo(leather) })
    }

    @Test
    fun extractedColorsAreExactAndMarkedWhereTheyAre() {
        val colors = listOf(0xFF9C7C5F, 0xFF2F6FB1, 0xFF3D9147, 0xFFC1120B).map { it.toInt() }
        val photo = stripes(*colors.toIntArray())
        val palette = extract(photo)

        assertEquals(colors.toSet(), palette.map { it.color }.toSet())
        palette.forEach { color ->
            val spot = requireNotNull(color.spot)
            assertEquals(color.color, photo.getPixel((spot.x * photo.width).toInt(), (spot.y * photo.height).toInt()))
        }
    }

    @Test
    fun aSampleReadsTheSurfaceUnderTheFingerInACroppedPhoto() {
        val left = 0xFF9C7C5F.toInt()
        val right = 0xFF2F6FB1.toInt()
        val photo = stripes(left, right)
        // Twice as tall as wide, so only the middle half of the photo's width is on screen.
        val screen = IntSize(400, 800)

        val sample = requireNotNull(AtelierData.sampleColor(photo, Offset(190f, 400f), screen, radius = 14f))
        assertEquals(left, sample.color)
        assertEquals(0.4875f, sample.spot.x, 0.001f)
        assertEquals(0.5f, sample.spot.y, 0.001f)
        assertEquals(right, AtelierData.sampleColor(photo, Offset(210f, 400f), screen, radius = 14f)?.color)
        assertNull(AtelierData.sampleColor(photo, Offset(200f, 900f), screen, radius = 14f))
    }

    @Test
    fun plainWhiteAndPlainBlackPhotosStillGiveAColor() {
        assertTrue(extract(stripes(Color.WHITE)).single().isCloseTo(Color.WHITE))
        assertTrue(extract(stripes(Color.BLACK)).single().isCloseTo(Color.BLACK))
    }

    @Test
    fun highlightsComeAfterRealColors() {
        val blue = 0xFF2F6FB0.toInt()
        // Mostly white, but the first color should still be the blue subject.
        val palette = extract(stripes(Color.WHITE, Color.WHITE, Color.WHITE, blue))

        assertTrue("$palette", palette.first().isCloseTo(blue))
    }

    @Test
    fun relatedColorsAreDistinctAndNeverRepeatTheSeed() {
        listOf(Color.WHITE, Color.BLACK, Color.GRAY, Color.RED, 0xFF2A6864.toInt()).forEach { seed ->
            val seedHex = AtelierData.paletteColor("Seed", seed).hexCode
            AtelierData.generateRelatedColors(seed).toList().forEach { group ->
                val hexes = group.map { it.hexCode }
                assertEquals("duplicates for $seedHex", hexes.distinct(), hexes)
                assertTrue("seed repeated for $seedHex", seedHex !in hexes)
            }
        }
    }

    @Test
    fun warmthMatchesTheVisibleHue() {
        assertEquals("Cool", warmthOf(0xFF1E4FD0.toInt(), 0xFF3C7DE0.toInt()))
        assertEquals("Warm", warmthOf(0xFFD0501E.toInt(), 0xFFE09A3C.toInt()))
        assertEquals("Cool", warmthOf(0xFF109808.toInt(), 0xFF6CBC67.toInt()))
        assertEquals("Neutral", warmthOf(0xFF333333.toInt(), 0xFF999999.toInt()))
        assertEquals("Mixed", warmthOf(Color.RED, Color.GREEN, Color.BLUE))
    }

    @Test
    fun namesMatchWhatPeopleSee() {
        mapOf(
            0xFF604838 to "Walnut",
            0xFF483830 to "Dark Brown",
            0xFFC01008 to "Scarlet",
            0xFFE0D8C8 to "Bone",
            0xFF101010 to "Ink",
            0xFFFFFFFF to "White",
            0xFF000000 to "Black"
        ).forEach { (color, name) ->
            assertEquals(name, AtelierData.guessColorName(color.toInt()))
        }
        // These browns used to be called green and grey.
        listOf(0xFF604838, 0xFF483830, 0xFF705848, 0xFF9C7C60).forEach {
            val name = AtelierData.guessColorName(it.toInt())
            assertFalse(name, listOf("Green", "Gray", "Olive").any(name::contains))
        }
    }

    @Test
    fun extractionPrefersDistinctColorsOverNearDuplicates() {
        val red = 0xFFC01008.toInt()
        val almostRed = 0xFFB81810.toInt()
        val palette = extract(stripes(red, almostRed, 0xFF2F6FB0.toInt(), 0xFF3C9048.toInt()), count = 3)

        assertEquals("$palette", 1, palette.count { it.isCloseTo(red) || it.isCloseTo(almostRed) })
    }

    @Test
    fun shareImageShowsEveryColor() {
        val colors = listOf(0xFFC01008, 0xFF2F6FB0, 0xFFE0D8C8).map { AtelierData.paletteColor("Color", it.toInt()) }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = AtelierData.generateShareBitmap(context, colors, "A name that is far too long to fit on one line")

        val pixels = IntArray(bitmap.height).also {
            // Down the middle, between the hex values and the names.
            bitmap.getPixels(it, 0, 1, bitmap.width / 2, 0, 1, bitmap.height)
        }.toSet()
        assertTrue(pixels.containsAll(colors.map { it.color }))
    }

    @Test
    fun colorVisionFlagsKnownLookalikesOnly() {
        val brown = 0xFF9C7C60.toInt()
        val blue = 0xFF60809C.toInt()
        AtelierData.ColorBlindnessType.entries.forEach { type ->
            assertFalse("$type", AtelierData.checkColorBlindnessConflict(brown, blue, type))
            assertFalse("$type", AtelierData.checkColorBlindnessConflict(Color.BLACK, Color.WHITE, type))
        }

        val leaf = 0xFF6B8E23.toInt()
        val bark = 0xFFA0762D.toInt()
        assertTrue(AtelierData.checkColorBlindnessConflict(leaf, bark, AtelierData.ColorBlindnessType.Deuteranopia))
        assertFalse(AtelierData.checkColorBlindnessConflict(leaf, bark, AtelierData.ColorBlindnessType.Tritanopia))
    }

    @Test
    fun colorVisionLeavesGreysUnchanged() {
        val grey = 0xFF808080.toInt()
        AtelierData.ColorBlindnessType.entries.forEach { type ->
            assertEquals("$type", grey, AtelierData.applyColorBlindness(grey, type))
        }
    }

    private fun warmthOf(vararg colors: Int): String =
        AtelierData.paletteStats(colors.map { AtelierData.paletteColor("Color", it) }).warmth

    private fun extract(
        bitmap: Bitmap,
        count: Int = AtelierData.DEFAULT_PALETTE_COLOR_COUNT
    ): List<PaletteColor> = runBlocking {
        AtelierData.extractColorPalette(ApplicationProvider.getApplicationContext<Context>(), bitmap, count)
    }

    private fun stripes(vararg colors: Int): Bitmap {
        val size = 200
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val stripe = size.toFloat() / colors.size
        colors.forEachIndexed { index, color ->
            canvas.drawRect(
                index * stripe, 0f, (index + 1) * stripe, size.toFloat(),
                Paint().apply { this.color = color }
            )
        }
        return bitmap
    }

    // Palette quantizes to 5 bits per channel, so extracted values are near, not equal.
    private fun PaletteColor.isCloseTo(other: Int): Boolean =
        abs(red - Color.red(other)) <= 8 &&
            abs(green - Color.green(other)) <= 8 &&
            abs(blue - Color.blue(other)) <= 8
}
