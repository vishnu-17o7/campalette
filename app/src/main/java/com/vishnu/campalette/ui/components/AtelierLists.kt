package com.vishnu.campalette.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme
import com.vishnu.campalette.ui.theme.LocalReducedMotion

object AtelierSpacing {
    /** Side margin of every screen and sheet. */
    val Screen = 16.dp
    /** Inset of text inside cards, and of the headers and footnotes that align with it. */
    val CardInset = 16.dp
    val BetweenSections = 28.dp
}

/** A thin inner edge, so near-white and near-black swatches stay visible on any surface. */
@Composable
fun Modifier.swatchEdge(shape: Shape): Modifier =
    border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), shape)

@Composable
fun GroupCard(
    modifier: Modifier = Modifier,
    color: Color = AtelierTheme.colors.card,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = AtelierShapes.card, color = color) {
        Column(content = content)
    }
}

@Composable
fun GroupDivider(startIndent: Dp = AtelierSpacing.CardInset) {
    val color = AtelierTheme.colors.separator
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.5.dp)
            .drawBehind { drawRect(color) }
    )
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(horizontal = AtelierSpacing.CardInset)
            .padding(bottom = 8.dp)
            .semantics { heading() }
    )
}

@Composable
fun SectionFootnote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(horizontal = AtelierSpacing.CardInset)
            .padding(top = 8.dp)
    )
}

@Composable
fun Chevron(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = modifier.size(20.dp)
    )
}

/** Rows light up the moment they are touched and fade when released. */
@Composable
fun rememberRowHighlight(interactionSource: MutableInteractionSource): State<Color> {
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressed = MaterialTheme.colorScheme.onSurface.copy(
        alpha = if (AtelierTheme.colors.isDark) 0.10f else 0.06f
    )
    return animateColorAsState(
        targetValue = if (isPressed) pressed else pressed.copy(alpha = 0f),
        animationSpec = if (isPressed || LocalReducedMotion.current) snap() else tween(260),
        label = "Row highlight"
    )
}

/** The standard list row: optional leading icon, a title, and optional trailing content. */
@Composable
fun GroupRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClickLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(highlight.value) }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClickLabel = onClickLabel,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                }
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = AtelierSpacing.CardInset, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.invoke()
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke(this)
    }
}

/** Palette colors side by side, edge to edge. */
@Composable
fun PaletteStrip(
    colors: List<PaletteColor>,
    modifier: Modifier = Modifier,
    shape: Shape = AtelierShapes.swatch
) {
    Row(modifier = modifier.clip(shape).swatchEdge(shape)) {
        colors.forEach { swatch ->
            Box(Modifier.weight(1f).fillMaxHeight().drawBehind { drawRect(Color(swatch.color)) })
        }
    }
}

/**
 * The compact title that takes over once a screen's large title has scrolled away. It also keeps
 * scrolling content from running through the status bar.
 */
@Composable
fun CollapsedTitleBar(
    title: String,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val separator = AtelierTheme.colors.separator
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(if (reducedMotion) snap() else tween(160)),
        exit = fadeOut(if (reducedMotion) snap() else tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .drawBehind {
                    drawRect(
                        color = separator,
                        topLeft = Offset(0f, size.height - 0.5.dp.toPx()),
                        size = Size(size.width, 0.5.dp.toPx())
                    )
                }
                .statusBarsPadding()
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Fades content into the page behind the floating dock, so rows do not collide with it. */
@Composable
fun Modifier.dockEdgeFade(): Modifier {
    val color = MaterialTheme.colorScheme.background
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val height = inset + CampaletteDock.IslandHeight + CampaletteDock.IslandVerticalPadding * 2
    val brush = remember(color) {
        listOf(color.copy(alpha = 0f), color.copy(alpha = 0.82f), color)
    }
    return drawWithContent {
        drawContent()
        val fade = height.toPx()
        drawRect(
            brush = Brush.verticalGradient(brush, startY = size.height - fade, endY = size.height),
            topLeft = Offset(0f, size.height - fade),
            size = Size(size.width, fade)
        )
    }
}

/** Confirmation and undo messages, as a compact capsule instead of a full-width bar. */
@Composable
fun AtelierToastHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val actionLabel = data.visuals.actionLabel
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .shadow(12.dp, AtelierShapes.control, clip = false)
                    .clip(AtelierShapes.control)
                    .background(AtelierTheme.colors.toast)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .heightIn(min = 48.dp)
                    .padding(start = 20.dp, end = if (actionLabel == null) 20.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f, fill = false).padding(vertical = 12.dp)
                )
                if (actionLabel != null) {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(AtelierShapes.control)
                            .clickable(role = Role.Button) { data.performAction() }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF8CC4FF)
                        )
                    }
                }
            }
        }
    }
}
