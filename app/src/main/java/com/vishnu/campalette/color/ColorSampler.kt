package com.vishnu.campalette.color

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Reads the color of the surface under a finger.
 *
 * A single pixel is mostly sensor noise, and a plain average mixes in whatever lies next to the
 * surface. This does neither:
 *
 * 1. It starts from the medoid of the pixels right under the finger: the one real pixel that is
 *    most like its neighbors. Noise, dust, and glints are never typical, so they cannot win.
 * 2. It measures how noisy the spot is, and from that how far a pixel may differ and still belong
 *    to the same surface.
 * 3. It moves to the center of that surface's colors (mean shift in OKLab), ignoring everything on
 *    the far side of an edge.
 * 4. It averages the pixels that belong, in linear light, which is how light itself adds up.
 */
internal object ColorSampler {
    private const val MIN_RADIUS = 1.5f
    private const val CORE_SHARE = 0.4f
    private const val NOISE_REACH = 3f
    private const val MIN_TOLERANCE = 0.04f
    private const val MAX_TOLERANCE = 0.10f
    private const val MAX_STEPS = 8
    private const val SETTLED = 0.0005f

    /**
     * Samples [pixels], stored row by row, in a circle of [radius] around ([x], [y]). Whole numbers
     * are pixel corners, so the middle of the first pixel is at 0.5. Returns null only when there is
     * nothing to sample.
     */
    fun sample(pixels: IntArray, width: Int, height: Int, x: Float, y: Float, radius: Float): Int? {
        if (width <= 0 || height <= 0) return null
        val centerX = x.coerceIn(0.5f, width - 0.5f)
        val centerY = y.coerceIn(0.5f, height - 0.5f)
        val reach = radius.coerceAtLeast(MIN_RADIUS)

        val left = floor(centerX - reach).toInt().coerceAtLeast(0)
        val right = ceil(centerX + reach).toInt().coerceAtMost(width)
        val top = floor(centerY - reach).toInt().coerceAtLeast(0)
        val bottom = ceil(centerY + reach).toInt().coerceAtMost(height)
        val capacity = (right - left) * (bottom - top)
        val colors = IntArray(capacity)
        val labs = FloatArray(capacity * 3)
        val distances = FloatArray(capacity)
        var count = 0
        for (row in top until bottom) {
            for (column in left until right) {
                val dx = column + 0.5f - centerX
                val dy = row + 0.5f - centerY
                val fromCenter = (dx * dx + dy * dy) / (reach * reach)
                if (fromCenter > 1f) continue
                val color = pixels[row * width + column]
                colors[count] = color
                distances[count] = fromCenter
                Oklab.write(color, labs, count * 3)
                count++
            }
        }
        if (count == 0) return null

        val coreReach = maxOf(CORE_SHARE, MIN_RADIUS / reach).let { it * it }
        val core = (0 until count).filter { distances[it] <= coreReach }
        val start = core.minByOrNull { candidate ->
            core.sumOf { Oklab.distance(labs, candidate * 3, labs, it * 3).toDouble() }
        } ?: 0
        val noise = core.map { Oklab.distance(labs, start * 3, labs, it * 3) }.sorted()
            .let { it.getOrElse(it.size / 2) { 0f } }
        val tolerance = (noise * NOISE_REACH).coerceIn(MIN_TOLERANCE, MAX_TOLERANCE)

        fun weight(index: Int, center: FloatArray): Float =
            // Pixels nearer the finger count for more.
            (1f - 0.6f * distances[index]) *
                belonging(Oklab.distance(labs, index * 3, center, 0), tolerance)

        var center = labs.copyOfRange(start * 3, start * 3 + 3)
        for (step in 0 until MAX_STEPS) {
            val next = FloatArray(3)
            var total = 0f
            for (index in 0 until count) {
                val weight = weight(index, center)
                for (axis in 0..2) next[axis] += labs[index * 3 + axis] * weight
                total += weight
            }
            if (total <= 0f) break
            for (axis in 0..2) next[axis] /= total
            val moved = Oklab.distance(center, 0, next, 0)
            center = next
            if (moved < SETTLED) break
        }

        val mean = LinearMean()
        for (index in 0 until count) mean.add(colors[index], weight(index, center))
        return mean.color() ?: colors[start]
    }
}

/** Tukey's biweight: full weight at the center, falling smoothly to nothing at [tolerance]. */
internal fun belonging(distance: Float, tolerance: Float): Float {
    if (distance >= tolerance) return 0f
    val share = distance / tolerance
    val rest = 1f - share * share
    return rest * rest
}
