package com.vishnu.campalette.color

import java.util.Random
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorSamplerTest {
    private val size = 60
    private val clay = rgb(150, 96, 70)
    private val navy = rgb(30, 44, 88)

    @Test
    fun aFlatSurfaceGivesItsExactColor() {
        val photo = photo { _, _ -> clay }
        assertEquals(hex(clay), hex(sample(photo, 30f, 30f)))
        assertEquals(hex(clay), hex(sample(photo, 0f, 0f)))
        assertEquals(hex(clay), hex(sample(photo, size.toFloat(), size.toFloat())))
    }

    @Test
    fun aNoisyWallGivesTheSameColorWhereverItIsTapped() {
        val photo = photo { _, _ -> clay }.noisy(12.0)
        val taps = (10..50 step 4).flatMap { x -> (10..50 step 4).map { y -> x to y } }

        val sampled = taps.maxOf { (x, y) -> apart(sample(photo, x + 0.5f, y + 0.5f), clay) }
        val onePixel = taps.maxOf { (x, y) -> apart(photo[y * size + x], clay) }

        assertTrue("sampled is off by $sampled", sampled <= 6)
        assertTrue("a single pixel is off by $onePixel", onePixel >= 25)
    }

    @Test
    fun colorsAcrossAnEdgeAreNotMixedIn() {
        // Two pixels inside the clay side of a hard edge, with a third of the circle over navy.
        val photo = photo { x, _ -> if (x < 32) clay else navy }.noisy(6.0)
        assertTrue(apart(sample(photo, 29.5f, 30f), clay) <= 5)
        assertTrue(apart(sample(photo, 34.5f, 30f), navy) <= 5)
    }

    @Test
    fun aGlintOrDeadPixelUnderTheFingerIsIgnored() {
        listOf(rgb(255, 255, 255), rgb(0, 0, 0)).forEach { speck ->
            val photo = photo { x, y -> if (x == 30 && y == 30) speck else clay }
            assertTrue(apart(sample(photo, 30.5f, 30.5f), clay) <= 1)
        }
    }

    @Test
    fun aNarrowStripeUnderTheFingerIsStillFound() {
        val photo = photo { x, _ -> if (x in 28..32) navy else clay }
        assertTrue(apart(sample(photo, 30.5f, 30f), navy) <= 2)
    }

    @Test
    fun tinyImagesWork() {
        assertEquals(hex(navy), hex(ColorSampler.sample(intArrayOf(navy), 1, 1, 0.5f, 0.5f, 8f)))
        assertNull(ColorSampler.sample(IntArray(0), 0, 0, 0f, 0f, 8f))
    }

    private fun sample(photo: IntArray, x: Float, y: Float) = ColorSampler.sample(photo, size, size, x, y, 7f)

    private fun photo(color: (x: Int, y: Int) -> Int) = IntArray(size * size) { color(it % size, it / size) }

    private fun IntArray.noisy(amount: Double): IntArray {
        val random = Random(4)
        fun Int.shaken() = (this + random.nextGaussian() * amount).roundToInt().coerceIn(0, 255)
        return IntArray(this.size) { index ->
            val color = this[index]
            rgb((color shr 16 and 0xFF).shaken(), (color shr 8 and 0xFF).shaken(), (color and 0xFF).shaken())
        }
    }
}

internal fun rgb(red: Int, green: Int, blue: Int): Int = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue

internal fun hex(color: Int?): String = if (color == null) "none" else String.format("#%08X", color)

/** The largest difference in any one channel. */
internal fun apart(a: Int?, b: Int): Int =
    if (a == null) 255 else listOf(16, 8, 0).maxOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) }
