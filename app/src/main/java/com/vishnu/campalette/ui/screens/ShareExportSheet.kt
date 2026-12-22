package com.vishnu.campalette.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.R
import com.vishnu.campalette.ui.components.AtelierSheet
import com.vishnu.campalette.ui.components.GroupCard
import com.vishnu.campalette.ui.components.GroupDivider
import com.vishnu.campalette.ui.components.GroupRow
import com.vishnu.campalette.ui.components.PaletteStrip
import com.vishnu.campalette.ui.components.SectionHeader
import com.vishnu.campalette.ui.components.sheetContent
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme

@Composable
fun ShareExportSheet(
    palette: List<PaletteColor>,
    paletteName: String,
    isPaletteSaved: Boolean,
    snackbarHostState: SnackbarHostState,
    onSavePalette: () -> Unit,
    onShareImage: () -> Unit,
    onCopyAllHex: () -> Unit,
    onExportCss: () -> Unit,
    onExportSwift: () -> Unit,
    onExportAndroid: () -> Unit,
    onExportFigma: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AtelierSheet(
        title = stringResource(R.string.export_palette),
        subtitle = paletteName.ifBlank { stringResource(R.string.current_palette) },
        dismissLabel = stringResource(R.string.close_export_sheet),
        onDismiss = onClose,
        modifier = modifier,
        toastHostState = snackbarHostState
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .sheetContent(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            PaletteStrip(
                colors = palette,
                shape = AtelierShapes.card,
                modifier = Modifier.fillMaxWidth().height(88.dp)
            )

            GroupCard(color = AtelierTheme.colors.sheetCard) {
                ActionRow(stringResource(R.string.share_as_image), Icons.Rounded.Image, onShareImage)
                GroupDivider(startIndent = 50.dp)
                ActionRow(stringResource(R.string.copy_all_hex), Icons.Rounded.ContentCopy, onCopyAllHex)
                GroupDivider(startIndent = 50.dp)
                ActionRow(
                    label = stringResource(if (isPaletteSaved) R.string.palette_saved else R.string.save_palette),
                    icon = if (isPaletteSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    onClick = onSavePalette
                )
            }

            Column {
                SectionHeader(stringResource(R.string.copy_for))
                GroupCard(color = AtelierTheme.colors.sheetCard) {
                    FormatRow(stringResource(R.string.export_format_css), "CSS", onExportCss)
                    GroupDivider()
                    FormatRow(stringResource(R.string.export_format_swift), "Swift", onExportSwift)
                    GroupDivider()
                    FormatRow(stringResource(R.string.export_format_android), "XML", onExportAndroid)
                    GroupDivider()
                    FormatRow(stringResource(R.string.export_format_figma), "JSON", onExportFigma)
                }
            }
        }
    }
}

@Composable
private fun ActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    GroupRow(
        title = label,
        onClick = onClick,
        leading = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    )
}

@Composable
private fun FormatRow(label: String, format: String, onClick: () -> Unit) {
    GroupRow(title = label, onClick = onClick, onClickLabel = stringResource(R.string.copy)) {
        Text(
            text = format,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
