package com.vishnu.campalette.color

import kotlin.math.atan2
import kotlin.math.hypot

/** Everyday words for a color, so people can search for "blue" or "dark green". */
internal class ColorWords(color: Int) {
    private val lightness: Float
    private val chroma: Float
    private val hue: Float

    init {
        val lab = Oklab.of(color)
        lightness = lab[0]
        chroma = hypot(lab[1], lab[2])
        hue = (Math.toDegrees(atan2(lab[2], lab[1]).toDouble()).toFloat() + 360f) % 360f
    }

    private fun hueIn(from: Float, to: Float) = if (from <= to) hue in from..to else hue >= from || hue <= to

    private fun isFamily(family: String): Boolean = when (family) {
        "black" -> lightness < 0.27f && chroma < 0.04f
        "white" -> lightness > 0.93f && chroma < 0.025f
        "gray" -> lightness in 0.25f..0.94f && chroma < 0.028f
        "beige" -> lightness > 0.72f && chroma in 0.01f..0.085f && hueIn(45f, 112f)
        "brown" -> lightness in 0.2f..0.66f && chroma in 0.018f..0.13f && hueIn(28f, 95f)
        "red" -> chroma >= 0.08f && lightness < 0.72f && hueIn(350f, 38f)
        "pink" -> lightness > 0.62f && chroma >= 0.035f && hueIn(328f, 28f)
        "orange" -> lightness > 0.58f && chroma >= 0.095f && hueIn(38f, 78f)
        "gold" -> lightness in 0.55f..0.9f && chroma >= 0.09f && hueIn(68f, 105f)
        "yellow" -> lightness > 0.7f && chroma >= 0.07f && hueIn(82f, 120f)
        "olive" -> lightness in 0.25f..0.68f && chroma in 0.03f..0.15f && hueIn(95f, 130f)
        "green" -> chroma >= 0.03f && hueIn(118f, 174f)
        "teal" -> chroma >= 0.03f && hueIn(168f, 222f)
        "blue" -> chroma >= 0.028f && hueIn(215f, 289f)
        "purple" -> chroma >= 0.03f && (hueIn(285f, 322f) || lightness < 0.6f && hueIn(322f, 338f))
        "magenta" -> chroma >= 0.14f && hueIn(320f, 358f)
        else -> false
    }

    private fun hasTone(tone: String): Boolean = when (tone) {
        "dark" -> lightness < 0.46f
        "light" -> lightness > 0.75f
        "pastel" -> lightness > 0.76f && chroma in 0.025f..0.13f
        "vivid" -> chroma > 0.15f
        "muted" -> chroma < 0.08f
        else -> false
    }

    /** One thing the searcher asked for, such as "dark blue". */
    private class Wish(val family: String?, val tones: List<String>)

    companion object {
        private val families = listOf(
            "black", "white", "gray", "beige", "brown", "red", "pink", "orange", "gold", "yellow",
            "olive", "green", "teal", "blue", "purple", "magenta"
        ).associateWith { it } + mapOf(
            "grey" to "gray", "silver" to "gray", "cream" to "beige", "tan" to "beige",
            "ivory" to "beige", "violet" to "purple", "lilac" to "purple", "lavender" to "purple",
            "cyan" to "teal", "turquoise" to "teal", "aqua" to "teal", "fuchsia" to "magenta",
            "rose" to "pink"
        )
        private val tones = mapOf(
            "dark" to "dark", "deep" to "dark", "light" to "light", "pale" to "light",
            "pastel" to "pastel", "bright" to "vivid", "vivid" to "vivid", "muted" to "muted",
            "dull" to "muted", "soft" to "muted"
        )
        private val shades = mapOf(
            "navy" to Wish("blue", listOf("dark")),
            "maroon" to Wish("red", listOf("dark")),
            "burgundy" to Wish("red", listOf("dark"))
        )

        private fun List<String>.wishes(): List<Wish>? {
            val wishes = mutableListOf<Wish>()
            var pending = mutableListOf<String>()
            for (word in this) {
                // Plurals: "blues" means the same as "blue".
                val key = if (word in families || word in tones || word in shades) word else word.removeSuffix("s")
                val tone = tones[key]
                val shade = shades[key]
                val family = families[key]
                when {
                    tone != null -> pending.add(tone)
                    shade != null -> wishes.add(Wish(shade.family, shade.tones + pending)).also { pending = mutableListOf() }
                    family != null -> wishes.add(Wish(family, pending)).also { pending = mutableListOf() }
                    else -> return null
                }
            }
            if (pending.isNotEmpty()) wishes.add(Wish(null, pending))
            return wishes.takeIf { it.isNotEmpty() }
        }

        /**
         * Whether [colors] has every color that [query] describes. False when the query is not made
         * of color words, so it can be combined with a search by name.
         */
        fun match(query: String, colors: List<ColorWords>): Boolean {
            val wishes = query.lowercase().split(' ', ',', '-').filter { it.isNotEmpty() && it != "and" }.wishes()
                ?: return false
            return wishes.all { wish ->
                colors.any { color ->
                    (wish.family == null || color.isFamily(wish.family)) && wish.tones.all(color::hasTone)
                }
            }
        }
    }
}
