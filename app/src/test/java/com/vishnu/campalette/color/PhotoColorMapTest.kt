package com.vishnu.campalette.color

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoColorMapTest {
    private val width = 120
    private val height = 90
    private val sky = rgb(120, 170, 220)
    private val grass = rgb(70, 130, 60)
    private val poppy = rgb(200, 40, 30)

    /** Sky over grass, with one small red poppy. */
    private val meadow = IntArray(width * height) {
        val x = it % width
        val y = it / width
        when {
            hypot(x - 85f, y - 65f) < 6f -> poppy
            y < 45 -> sky
            else -> grass
        }
    }
    private val map = PhotoColorMap(meadow, width, height)

    @Test
    fun everySpotIsOnItsOwnColor() {
        val colors = listOf(sky, grass, poppy)
        map.locate(colors).forEachIndexed { index, spot ->
            val pixel = meadow[(spot.y * height).toInt() * width + (spot.x * width).toInt()]
            assertEquals(hex(colors[index]), hex(pixel))
        }
    }

    @Test
    fun spotsKeepAwayFromEdgesAndEachOther() {
        val spots = map.locate(listOf(sky, grass, poppy, rgb(110, 165, 225), rgb(80, 135, 65)))
        spots.forEach { spot ->
            assertTrue("$spot", spot.x in 0.08f..0.92f && spot.y in 0.08f..0.92f)
        }
        spots.forEachIndexed { index, spot ->
            spots.drop(index + 1).forEach { other ->
                val apart = hypot((spot.x - other.x) * width, (spot.y - other.y) * height)
                assertTrue("$spot and $other", apart > 10f)
            }
        }
    }

    @Test
    fun aColorThatIsNotInThePhotoGoesToTheClosestMatch() {
        val spot = map.locate(listOf(rgb(255, 0, 200))).single()
        val pixel = meadow[(spot.y * height).toInt() * width + (spot.x * width).toInt()]
        assertEquals(hex(poppy), hex(pixel))
    }

    @Test
    fun areasCoverTheirOwnColorOnly() {
        val colors = listOf(sky, grass, poppy)
        val area = map.area(colors, 0)
        assertEquals(0.5f, area.coverage, 0.02f)
        assertTrue(area.strength[10 * width + 60] > 0.99f)
        assertTrue(area.strength[80 * width + 20] < 0.01f)
        assertEquals(0.01f, map.area(colors, 2).coverage, 0.005f)
    }

    @Test
    fun refiningUndoesTheRoundingOfAQuantizedColor() {
        val rounded = rgb(200 and 0xF8, 40 and 0xF8, 30 and 0xF8)
        assertTrue(hex(rounded) != hex(poppy))
        assertEquals(hex(poppy), hex(map.refine(rounded)))
        // Nothing in the photo is close to this one, so it is left alone.
        assertEquals(hex(rgb(255, 0, 200)), hex(map.refine(rgb(255, 0, 200))))
    }
}
