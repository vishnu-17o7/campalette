package com.vishnu.campalette.color

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorWordsTest {
    @Test
    fun wellKnownColorsMatchTheirOwnWord() {
        mapOf(
            "red" to listOf(0xFF0000, 0xC01008, 0x8B0000), "blue" to listOf(0x0000FF, 0x2F6FB0, 0x60809C, 0xADD8E6),
            "green" to listOf(0x00FF00, 0x3C9048, 0x2E8B57, 0x18481A), "yellow" to listOf(0xFFFF00, 0xF7DC6F),
            "orange" to listOf(0xFFA500, 0xFF8000), "purple" to listOf(0x800080, 0x8A2BE2, 0x663399),
            "pink" to listOf(0xFFC0CB, 0xFF69B4), "brown" to listOf(0x604838, 0x8B4513, 0x9C7C60),
            "teal" to listOf(0x008080, 0x40E0D0, 0x2A6864), "beige" to listOf(0xF5F5DC, 0xE0D8C8, 0xD2B48C),
            "gray" to listOf(0x808080, 0xC0C0C0, 0x444444), "white" to listOf(0xFFFFFF, 0xFAFAFA),
            "black" to listOf(0x000000, 0x101010), "gold" to listOf(0xFFD700, 0xDAA520),
            "magenta" to listOf(0xFF00FF), "olive" to listOf(0x808000, 0x556B2F),
            "navy" to listOf(0x000080), "maroon" to listOf(0x800000), "lavender" to listOf(0xB57EDC)
        ).forEach { (word, colors) ->
            colors.forEach { assertTrue("$word ${hex(it)}", matches(word, it)) }
        }
    }

    @Test
    fun wordsDoNotMatchOtherColors() {
        listOf(
            "blue" to 0x808080, "blue" to 0x604838, "blue" to 0x3C9048, "green" to 0x2F6FB0, "red" to 0x604838,
            "brown" to 0x808080, "brown" to 0xFF8000, "gray" to 0x60809C, "white" to 0xE0D8C8, "pink" to 0xC01008,
            "yellow" to 0x3C9048, "purple" to 0x2F6FB0, "orange" to 0xFF0000
        ).forEach { (word, color) -> assertFalse("$word ${hex(color)}", matches(word, color)) }
    }

    @Test
    fun tonesNarrowTheSearchDown() {
        assertTrue(matches("dark blue", 0x1E2C58))
        assertFalse(matches("dark blue", 0xADD8E6))
        assertTrue(matches("Light Blue", 0xADD8E6))
        assertFalse(matches("navy", 0xADD8E6))
        assertTrue(matches("pastel", 0xFFC0CB))
        assertTrue(matches("blues", 0x0000FF))
        // The tone and the color have to be the same swatch.
        assertFalse(matches("dark blue", 0xADD8E6, 0x101010))
    }

    @Test
    fun severalColorsMustAllBeThere() {
        assertTrue(matches("red and blue", 0xFF0000, 0x0000FF))
        assertFalse(matches("red blue", 0xFF0000, 0x00FF00))
    }

    @Test
    fun otherWordsAreLeftToTheNameSearch() {
        listOf("", "  ", "kitchen", "blue kitchen", "s", "#0000FF").forEach { assertFalse(it, matches(it, 0x0000FF)) }
    }

    private fun matches(query: String, vararg colors: Int) =
        ColorWords.match(query, colors.map { ColorWords(it or (0xFF shl 24)) })
}
