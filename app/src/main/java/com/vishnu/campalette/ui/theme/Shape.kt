package com.vishnu.campalette.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * One corner scale for the whole app. Controls are capsules like the dock, and nested corners stay
 * concentric: a swatch inset 10dp inside a card uses the card radius minus the inset.
 */
object AtelierShapes {
    val CardRadius = 22.dp
    val SwatchRadius = 12.dp
    val SheetRadius = 34.dp

    val control = CircleShape
    val card = RoundedCornerShape(CardRadius)
    val swatch = RoundedCornerShape(SwatchRadius)
    val sheet = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius)
    val dialog = RoundedCornerShape(SheetRadius)
}

val Shapes = Shapes(
    small = AtelierShapes.swatch,
    medium = RoundedCornerShape(16.dp),
    large = AtelierShapes.card,
    extraLarge = AtelierShapes.dialog
)
