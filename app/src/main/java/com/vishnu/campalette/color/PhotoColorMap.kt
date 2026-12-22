package com.vishnu.campalette.color

import kotlin.math.hypot
import kotlin.math.roundToInt

/** A place in a photo, as a share of its width and height, so it holds at any size. */
data class PhotoSpot(val x: Float, val y: Float)

/** Where one color lives in a photo. [strength] has one value per pixel, from 0 to 1. */
internal class ColorArea(
    val width: Int,
    val height: Int,
    val strength: FloatArray,
    /** Share of the photo that has this color, from 0 to 1. */
    val coverage: Float
)

/** Knows which parts of a small copy of a photo have which color. */
internal class PhotoColorMap(
    private val pixels: IntArray,
    private val width: Int,
    private val height: Int
) {
    private val labs = FloatArray(pixels.size * 3).also { target ->
        pixels.forEachIndexed { index, color -> Oklab.write(color, target, index * 3) }
    }

    /**
     * Moves a roughly right [color] to the middle of the colors the photo really has around it.
     * Quantizing for a palette rounds every channel to steps of eight, and this undoes that.
     */
    fun refine(color: Int): Int {
        var current = color
        repeat(REFINE_STEPS) {
            val center = Oklab.of(current)
            val mean = LinearMean()
            for (index in pixels.indices) {
                val weight = belonging(Oklab.distance(labs, index * 3, center, 0), REFINE_REACH)
                if (weight > 0f) mean.add(pixels[index], weight)
            }
            current = mean.color() ?: return color
        }
        return current
    }

    /** The parts of the photo that have color [index], shared out between all [colors]. */
    fun area(colors: List<Int>, index: Int): ColorArea {
        val exact = strengths(colors, index)
        return ColorArea(
            width = width,
            height = height,
            strength = exact.blurred().blurred(),
            coverage = exact.sum() / exact.size.coerceAtLeast(1)
        )
    }

    /**
     * Finds one good spot for each color: inside the largest clean patch of it, away from the edges
     * of the photo, and not on top of another color's spot.
     */
    fun locate(colors: List<Int>): List<PhotoSpot> {
        if (pixels.isEmpty()) return emptyList()
        val shortSide = minOf(width, height)
        val window = (shortSide * WINDOW_SHARE).roundToInt().coerceAtLeast(1)
        val patches = colors.indices.map { index ->
            val patch = strengths(colors, index).averagedOver(window)
            // A color that owns no part of the photo still gets the place that comes closest to it.
            if (patch.max() > MIN_PATCH) patch else closest(colors[index]).averagedOver(window)
        }
        val spots = arrayOfNulls<PhotoSpot>(colors.size)

        // Rare colors have the fewest places to go, so they choose first.
        patches.indices.sortedBy { index -> patches[index].sum() }.forEach { index ->
            val patch = patches[index]
            var best = 0
            var bestScore = Float.NEGATIVE_INFINITY
            for (pixel in patch.indices) {
                if (patch[pixel] <= 0f) continue
                val x = (pixel % width + 0.5f)
                val y = (pixel / width + 0.5f)
                val toEdge = minOf(minOf(x, width - x) / width, minOf(y, height - y) / height)
                val toSpot = spots.filterNotNull().minOfOrNull { spot ->
                    hypot(spot.x * width - x, spot.y * height - y) / shortSide
                } ?: Float.MAX_VALUE
                val score = patch[pixel] -
                    0.35f * shortfall(toEdge, EDGE_MARGIN) -
                    1.2f * shortfall(toSpot, SPOT_GAP)
                if (score > bestScore) {
                    bestScore = score
                    best = pixel
                }
            }
            spots[index] = PhotoSpot((best % width + 0.5f) / width, (best / width + 0.5f) / height)
        }
        return spots.map { checkNotNull(it) }
    }

    /** How much each pixel has color [index]. Pixels closer to another color belong to that one. */
    private fun strengths(colors: List<Int>, index: Int): FloatArray {
        val own = Oklab.of(colors[index])
        val others = colors.filterIndexed { other, color -> other != index && color != colors[index] }
            .map(Oklab::of)
        return FloatArray(pixels.size) { pixel ->
            val distance = Oklab.distance(labs, pixel * 3, own, 0)
            if (distance >= FAR) return@FloatArray 0f
            var nearestOther = Float.MAX_VALUE
            for (other in others) {
                nearestOther = minOf(nearestOther, Oklab.distance(labs, pixel * 3, other, 0))
            }
            (1f - ramp(NEAR, FAR, distance)) * ramp(-SHARED, SHARED, nearestOther - distance)
        }
    }

    private fun closest(color: Int): FloatArray {
        val lab = Oklab.of(color)
        val distances = FloatArray(pixels.size) { Oklab.distance(labs, it * 3, lab, 0) }
        val limit = distances.min() + CLOSEST_REACH
        return FloatArray(pixels.size) { if (distances[it] <= limit) 1f else 0f }
    }

    private fun FloatArray.blurred(): FloatArray = averagedOver(1)

    /** Mean of the square of pixels around each one, by way of running totals. */
    private fun FloatArray.averagedOver(reach: Int): FloatArray {
        val stride = width + 1
        val totals = DoubleArray(stride * (height + 1))
        for (y in 0 until height) {
            var row = 0.0
            for (x in 0 until width) {
                row += this[y * width + x]
                totals[(y + 1) * stride + x + 1] = totals[y * stride + x + 1] + row
            }
        }
        return FloatArray(size) { pixel ->
            val x = pixel % width
            val y = pixel / width
            val left = (x - reach).coerceAtLeast(0)
            val right = (x + reach + 1).coerceAtMost(width)
            val top = (y - reach).coerceAtLeast(0)
            val bottom = (y + reach + 1).coerceAtMost(height)
            val sum = totals[bottom * stride + right] - totals[top * stride + right] -
                totals[bottom * stride + left] + totals[top * stride + left]
            (sum / ((right - left) * (bottom - top))).toFloat()
        }
    }

    private companion object {
        const val REFINE_STEPS = 2
        const val REFINE_REACH = 0.05f
        const val NEAR = 0.08f
        const val FAR = 0.16f
        const val SHARED = 0.025f
        const val CLOSEST_REACH = 0.01f
        const val MIN_PATCH = 0.1f
        const val WINDOW_SHARE = 0.03f
        const val EDGE_MARGIN = 0.1f
        const val SPOT_GAP = 0.16f

        fun ramp(from: Float, to: Float, value: Float): Float {
            val share = ((value - from) / (to - from)).coerceIn(0f, 1f)
            return share * share * (3f - 2f * share)
        }

        fun shortfall(value: Float, wanted: Float): Float = (1f - value / wanted).coerceAtLeast(0f)
    }
}
