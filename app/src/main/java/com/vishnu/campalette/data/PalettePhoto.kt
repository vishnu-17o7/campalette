package com.vishnu.campalette.data

import androidx.compose.runtime.Immutable

/** The photo a palette came from. The size is stored so that its place on screen is known early. */
@Immutable
data class PalettePhoto(val id: String, val width: Int, val height: Int) {
    val aspectRatio: Float get() = width / height.toFloat()
}
