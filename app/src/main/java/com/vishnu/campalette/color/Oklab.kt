package com.vishnu.campalette.color

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Björn Ottosson's OKLab, a color space where distances match perceived differences.
 *
 * Plain Kotlin on purpose: nothing in this package needs an Android device to be tested.
 */
internal object Oklab {
    private val linearByChannel = FloatArray(256) { channel ->
        val value = channel / 255.0
        (if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)).toFloat()
    }

    /** Light is additive in linear space only, so averages have to be taken there. */
    fun toLinear(channel: Int): Float = linearByChannel[channel and 0xFF]

    fun toChannel(linear: Double): Int {
        val value = linear.coerceIn(0.0, 1.0)
        val encoded = if (value <= 0.0031308) value * 12.92 else 1.055 * value.pow(1.0 / 2.4) - 0.055
        return (encoded * 255.0).roundToInt()
    }

    fun of(color: Int): FloatArray = FloatArray(3).also { write(color, it, 0) }

    /** Writes lightness, green-red, and blue-yellow to [target], starting at [offset]. */
    fun write(color: Int, target: FloatArray, offset: Int) {
        val r = toLinear(color shr 16)
        val g = toLinear(color shr 8)
        val b = toLinear(color)
        val l = cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b)
        val m = cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b)
        val s = cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b)
        target[offset] = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s
        target[offset + 1] = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s
        target[offset + 2] = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s
    }

    fun distance(a: FloatArray, aOffset: Int, b: FloatArray, bOffset: Int): Float {
        val lightness = a[aOffset] - b[bOffset]
        val greenRed = a[aOffset + 1] - b[bOffset + 1]
        val blueYellow = a[aOffset + 2] - b[bOffset + 2]
        return sqrt(lightness * lightness + greenRed * greenRed + blueYellow * blueYellow)
    }
}

/** Weighted mean of colors, taken in linear light. */
internal class LinearMean {
    private var red = 0.0
    private var green = 0.0
    private var blue = 0.0
    private var total = 0.0

    fun add(color: Int, weight: Float) {
        red += Oklab.toLinear(color shr 16) * weight
        green += Oklab.toLinear(color shr 8) * weight
        blue += Oklab.toLinear(color) * weight
        total += weight
    }

    /** Null when nothing with any weight was added. */
    fun color(): Int? {
        if (total <= 0.0) return null
        return (0xFF shl 24) or
            (Oklab.toChannel(red / total) shl 16) or
            (Oklab.toChannel(green / total) shl 8) or
            Oklab.toChannel(blue / total)
    }
}
