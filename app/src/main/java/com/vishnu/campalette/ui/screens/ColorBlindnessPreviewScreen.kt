package com.vishnu.campalette.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.R
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.components.AtelierSheet
import com.vishnu.campalette.ui.components.PaletteStrip
import com.vishnu.campalette.ui.components.SectionFootnote
import com.vishnu.campalette.ui.components.SectionHeader
import com.vishnu.campalette.ui.components.SegmentedControl
import com.vishnu.campalette.ui.components.sheetContent
import com.vishnu.campalette.ui.components.swatchEdge
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import com.vishnu.campalette.ui.theme.tabular

@Composable
fun ColorBlindnessPreviewScreen(
    paletteColor: PaletteColor,
    palette: List<PaletteColor>,
    initialType: AtelierData.ColorBlindnessType,
    onTypeChanged: (AtelierData.ColorBlindnessType) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    val types = listOf(
        AtelierData.ColorBlindnessType.Protanopia to stringResource(R.string.colorblind_protanopia),
        AtelierData.ColorBlindnessType.Deuteranopia to stringResource(R.string.colorblind_deuteranopia),
        AtelierData.ColorBlindnessType.Tritanopia to stringResource(R.string.colorblind_tritanopia)
    )
    val selectedLabel = types.first { it.first == selectedType }.second
    val simulated = remember(selectedType, paletteColor.color) {
        simulate(paletteColor, selectedType)
    }
    val simulatedPalette = remember(selectedType, palette) { palette.map { simulate(it, selectedType) } }
    val lookalikes = remember(selectedType, paletteColor.color, palette) {
        palette.filter {
            it.color != paletteColor.color &&
                AtelierData.checkColorBlindnessConflict(paletteColor.color, it.color, selectedType)
        }
    }

    AtelierSheet(
        title = stringResource(R.string.colorblind_title),
        subtitle = remember(paletteColor.color) { AtelierData.guessColorName(paletteColor.color) },
        dismissLabel = stringResource(R.string.close_color_vision),
        onDismiss = onClose,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .sheetContent(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SegmentedControl(
                options = types.map { (type, label) -> type.name to label },
                selectedKey = selectedType.name,
                onSelected = { key ->
                    val type = AtelierData.ColorBlindnessType.valueOf(key)
                    selectedType = type
                    onTypeChanged(type)
                },
                itemRole = Role.RadioButton
            )

            Column {
                // Touching halves make even a small shift visible.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(AtelierShapes.card)
                        .swatchEdge(AtelierShapes.card)
                ) {
                    ComparisonHalf(
                        label = stringResource(R.string.colorblind_original),
                        color = paletteColor,
                        modifier = Modifier.weight(1f)
                    )
                    ComparisonHalf(
                        label = selectedLabel,
                        color = simulated,
                        modifier = Modifier.weight(1f)
                    )
                }
                SectionFootnote(
                    if (lookalikes.isEmpty()) {
                        stringResource(R.string.colorblind_no_lookalikes)
                    } else {
                        stringResource(
                            R.string.colorblind_lookalikes,
                            lookalikes.joinToString { it.hexCode }
                        )
                    }
                )
            }

            if (palette.size > 1) {
                Column {
                    SectionHeader(stringResource(R.string.colorblind_palette, selectedLabel))
                    PaletteStrip(
                        colors = simulatedPalette,
                        shape = AtelierShapes.card,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    )
                }
            }
        }
    }
}

private fun simulate(color: PaletteColor, type: AtelierData.ColorBlindnessType): PaletteColor =
    AtelierData.paletteColor(color.name, AtelierData.applyColorBlindness(color.color, type))

@Composable
private fun ComparisonHalf(label: String, color: PaletteColor, modifier: Modifier = Modifier) {
    val fill by animateColorAsState(
        targetValue = Color(color.color),
        animationSpec = if (LocalReducedMotion.current) snap() else tween(240),
        label = "Comparison color"
    )
    val ink = Color(AtelierData.readableInk(color.color))
    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {}
            .drawBehind { drawRect(fill) }
            .padding(16.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.86f))
            Text(
                text = color.hexCode,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = ink
            )
        }
    }
}
