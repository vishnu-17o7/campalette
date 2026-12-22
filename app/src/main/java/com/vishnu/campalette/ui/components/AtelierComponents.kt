package com.vishnu.campalette.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.R
import com.vishnu.campalette.data.PalettePhoto
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme
import com.vishnu.campalette.ui.theme.ExpressiveEffectsColorSpring
import com.vishnu.campalette.ui.theme.ExpressiveEffectsSpring
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import com.vishnu.campalette.ui.theme.tabular
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * App Screens
 */
enum class AppScreen {
    Live, History, Editor, Settings
}

@Composable
fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true
): State<Float> {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    return animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed && enabled) 0.97f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Press scale"
    )
}

/** Controls dim slightly as they shrink, so a press still reads when the finger covers them. */
private fun pressAlpha(scale: Float): Float = 1f - (1f - scale) * 4f

/**
 * Fixed-height controls stop growing with very large text, because their labels would be cut off.
 * Body text keeps following the system setting without a limit.
 */
@Composable
internal fun CappedFontScale(maximum: Float = 1.2f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped = remember(density, maximum) {
        Density(density.density, density.fontScale.coerceAtMost(maximum))
    }
    CompositionLocalProvider(LocalDensity provides capped, content = content)
}

/**
 * Shared Utilities
 */

/**
 * Stops taps on empty areas from reaching content stacked underneath. A background alone does not:
 * Compose keeps hit testing siblings until one of them handles pointer input.
 */
fun Modifier.blockTouchPassthrough(): Modifier = pointerInput(Unit) {}

/**
 * Lets [content] slide sideways to reveal a delete action, and calls [onDelete] once it has left.
 * [content] needs an opaque background of its own.
 */
@Composable
fun SwipeToDelete(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val latestOnDelete = rememberUpdatedState(onDelete)
    val scope = rememberCoroutineScope()
    val offsetX = remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    val settleJob = remember { object { var job: Job? = null } }
    val revealed by remember { derivedStateOf { offsetX.floatValue != 0f } }
    val fromStart by remember { derivedStateOf { offsetX.floatValue > 0f } }
    val armed by remember { derivedStateOf { abs(offsetX.floatValue) > width * DELETE_THRESHOLD } }
    val iconScale by animateFloatAsState(
        targetValue = if (armed) 1.2f else 0.9f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "Delete icon"
    )

    fun settle(velocity: Float, canDelete: Boolean) {
        val current = offsetX.floatValue
        val projected = if (reducedMotion) current else current + velocity * 0.12f
        val delete = canDelete && abs(projected) > width * DELETE_THRESHOLD
        val target = if (!delete) 0f else if (projected > 0f) width else -width
        settleJob.job?.cancel()
        settleJob.job = scope.launch {
            if (reducedMotion) {
                offsetX.floatValue = target
            } else {
                animate(
                    initialValue = current,
                    targetValue = target,
                    initialVelocity = velocity,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = 1f)
                ) { value, _ -> offsetX.floatValue = value }
            }
            if (delete) latestOnDelete.value()
        }
    }

    Box(modifier = modifier.clipToBounds().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }) {
        if (revealed) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(AtelierTheme.colors.destructiveFill)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (fromStart) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                )
            }
        }
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offsetX.floatValue }
                .then(
                    if (!enabled) Modifier else Modifier.pointerInput(reducedMotion) {
                        val tracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                settleJob.job?.cancel()
                                tracker.resetTracking()
                            },
                            onDragEnd = { settle(tracker.calculateVelocity().x, canDelete = true) },
                            onDragCancel = { settle(0f, canDelete = false) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                offsetX.floatValue += dragAmount
                                // The row moves with the finger, so track where the finger is on screen.
                                tracker.addPosition(change.uptimeMillis, Offset(offsetX.floatValue, 0f))
                            }
                        )
                    }
                )
        ) {
            content()
        }
    }
}

private const val DELETE_THRESHOLD = 0.4f

enum class CampaletteWindowSizeClass {
    Compact,
    Medium,
    Expanded;

    val isWide: Boolean get() = this != Compact
    val isExpanded: Boolean get() = this == Expanded
}

val LocalWindowSizeClass = staticCompositionLocalOf { CampaletteWindowSizeClass.Compact }

fun windowSizeClassFor(width: Dp): CampaletteWindowSizeClass = when {
    width < 600.dp -> CampaletteWindowSizeClass.Compact
    width < 840.dp -> CampaletteWindowSizeClass.Medium
    else -> CampaletteWindowSizeClass.Expanded
}

@Composable
fun AdaptiveLayout(
    modifier: Modifier = Modifier,
    content: @Composable (isTablet: Boolean) -> Unit
) {
    Box(modifier = modifier) {
        content(LocalWindowSizeClass.current.isWide)
    }
}

object CampaletteDock {
    val IslandHeight = 64.dp
    val IslandWidth = 270.dp
    val IslandVerticalPadding = 8.dp
    val ContentGap = 36.dp
    val ShutterSize = 76.dp
    val ShutterGap = 12.dp
}

@Composable
fun dockClearance(extraAboveIsland: Dp = CampaletteDock.ContentGap): Dp {
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return navigationInset +
        CampaletteDock.IslandVerticalPadding +
        CampaletteDock.IslandHeight +
        CampaletteDock.IslandVerticalPadding +
        extraAboveIsland
}

@Composable
fun shutterClearance(): Dp =
    dockClearance() + CampaletteDock.ShutterSize + CampaletteDock.ShutterGap

/**
 * Typography & Labels
 */

@Composable
fun ValueLabel(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Cards & Containers
 */

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AtelierShapes.card,
        color = AtelierTheme.colors.card
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
        )
    }
}

/**
 * Buttons & Inputs
 */

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null
) {
    val fill by animateColorAsState(
        targetValue = AtelierTheme.colors.accentFill,
        animationSpec = if (LocalReducedMotion.current) snap() else tween(300),
        label = "Button fill"
    )
    CapsuleButton(text, onClick, fill, Color.White, modifier, enabled, icon)
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    CapsuleButton(
        text = text,
        onClick = onClick,
        fill = AtelierTheme.colors.buttonFill,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
        enabled = true,
        icon = icon
    )
}

@Composable
private fun CapsuleButton(
    text: String,
    onClick: () -> Unit,
    fill: Color,
    contentColor: Color,
    modifier: Modifier,
    enabled: Boolean,
    icon: (@Composable () -> Unit)?
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interactionSource, enabled)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
                alpha = if (enabled) pressAlpha(pressScale.value) else 0.4f
            }
            .clip(AtelierShapes.control)
            .background(fill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
                role = Role.Button
            )
            .heightIn(min = 50.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            icon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AtelierTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = ""
) {
    val focusManager = LocalFocusManager.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .background(AtelierTheme.colors.card, AtelierShapes.control)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                innerTextField()
            }
        }
    )
}

@Composable
fun AppleSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(AtelierShapes.control)
            .background(AtelierTheme.colors.controlFill)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, end = 14.dp)
                .semantics { contentDescription = placeholder },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                }
            }
        )
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = stringResource(R.string.clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SegmentedControl(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    itemRole: Role = Role.Tab
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val lastIndex = (options.size - 1).coerceAtLeast(0)
    val selectedIndex = options.indexOfFirst { it.first == selectedKey }.coerceIn(0, lastIndex)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(AtelierShapes.control)
            .background(AtelierTheme.colors.controlFill)
            .padding(3.dp)
            .selectableGroup()
    ) {
        val itemWidthPx = with(density) { maxWidth.toPx() } / options.size.coerceAtLeast(1)
        val pillOffset = remember { Animatable(selectedIndex * itemWidthPx) }
        var dragOffsetPx by remember { mutableFloatStateOf(selectedIndex * itemWidthPx) }
        var isDragging by remember { mutableStateOf(false) }
        var releaseVelocityPx by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(selectedIndex, itemWidthPx, isDragging, reducedMotion) {
            if (itemWidthPx <= 0f || isDragging) return@LaunchedEffect
            val target = selectedIndex * itemWidthPx
            if (reducedMotion) {
                pillOffset.snapTo(target)
            } else {
                val momentum = abs(releaseVelocityPx) > itemWidthPx * 2f
                pillOffset.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = if (momentum) 0.82f else 1f,
                        stiffness = 400f
                    ),
                    initialVelocity = releaseVelocityPx
                )
            }
            dragOffsetPx = target
            releaseVelocityPx = 0f
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((if (isDragging) dragOffsetPx else pillOffset.value).roundToInt(), 0) }
                .width(with(density) { itemWidthPx.toDp() })
                .fillMaxHeight()
                .shadow(2.dp, AtelierShapes.control, clip = false)
                .background(AtelierTheme.colors.segmentSelected, AtelierShapes.control)
        )

        val dragState = rememberDraggableState { delta ->
            val maximum = lastIndex * itemWidthPx
            dragOffsetPx = resistedNavigationOffset(
                proposed = dragOffsetPx + delta,
                minimum = 0f,
                maximum = maximum,
                resistanceDimension = itemWidthPx
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = options.size > 1,
                    onDragStarted = {
                        pillOffset.stop()
                        dragOffsetPx = pillOffset.value
                        isDragging = true
                    },
                    onDragStopped = { velocity ->
                        val projection = if (reducedMotion) 0f else velocity
                        val projected = projectNavigationOffset(dragOffsetPx, projection)
                        val index = if (itemWidthPx <= 0f) {
                            selectedIndex
                        } else {
                            (projected / itemWidthPx).roundToInt().coerceIn(0, lastIndex)
                        }
                        releaseVelocityPx = projection
                        isDragging = false
                        val key = options[index].first
                        if (key != selectedKey) onSelected(key)
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (key, label) ->
                val selected = key == selectedKey
                val labelColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = if (reducedMotion) snap() else ExpressiveEffectsColorSpring,
                    label = "Segment label"
                )
                val interactionSource = remember { MutableInteractionSource() }
                val pressScale = rememberPressScale(interactionSource)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pressScale.value
                            scaleY = pressScale.value
                        }
                        .clearAndSetSemantics {
                            contentDescription = label
                            role = itemRole
                            this.selected = selected
                            semanticsOnClick {
                                onSelected(key)
                                true
                            }
                        }
                        .selectable(
                            selected = selected,
                            onClick = { onSelected(key) },
                            role = itemRole,
                            interactionSource = interactionSource,
                            indication = null
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CappedFontScale(if (options.size > 3) 1f else 1.2f) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = labelColor,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AtelierToggle(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val minThumbPx = with(density) { 2.dp.toPx() }
    val maxThumbPx = with(density) { 22.dp.toPx() }
    val travelPx = (maxThumbPx - minThumbPx).coerceAtLeast(1f)
    val latestChecked = rememberUpdatedState(checked)
    val latestOnCheckedChange = rememberUpdatedState(onCheckedChange)
    val thumbPx = remember { Animatable(if (checked) maxThumbPx else minThumbPx) }
    var dragThumbPx by remember { mutableFloatStateOf(if (checked) maxThumbPx else minThumbPx) }
    var dragging by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    val toggleStateDescription = stringResource(
        if (checked) R.string.toggle_state_on else R.string.toggle_state_off
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) AtelierTheme.colors.toggleOn else AtelierTheme.colors.toggleOff,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsColorSpring,
        label = "Track"
    )
    val stretch by animateFloatAsState(
        targetValue = if (!reducedMotion && (held || dragging)) 1.06f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Thumb stretch"
    )

    LaunchedEffect(checked, minThumbPx, maxThumbPx, reducedMotion, dragging) {
        if (dragging) return@LaunchedEffect
        val target = if (checked) maxThumbPx else minThumbPx
        if (abs(thumbPx.value - dragThumbPx) > 0.5f) {
            thumbPx.snapTo(dragThumbPx)
        }
        if (reducedMotion) {
            thumbPx.snapTo(target)
        } else {
            thumbPx.animateTo(target, ExpressiveEffectsSpring)
        }
        dragThumbPx = target
    }

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 48.dp)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Switch
                stateDescription = toggleStateDescription
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                semanticsOnClick {
                    onCheckedChange(!checked)
                    true
                }
            }
            .pointerInput(minThumbPx, maxThumbPx, reducedMotion) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    held = true
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var dragged = false
                    var scrolled = false
                    var current = thumbPx.value
                    val slop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            // Consume taps too, or a clickable row around the toggle fires again.
                            if (!scrolled) change.consume()
                            break
                        }
                        if (!dragged && abs(change.position.y - down.position.y) > slop) {
                            // The finger is scrolling the list, not pressing the toggle.
                            scrolled = true
                            break
                        }
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val dx = change.position.x - change.previousPosition.x
                        if (!dragged && abs(change.position.x - down.position.x) > slop) {
                            dragged = true
                            dragging = true
                        }
                        if (dragged) {
                            change.consume()
                            current = resistedNavigationOffset(
                                proposed = current + dx,
                                minimum = minThumbPx,
                                maximum = maxThumbPx,
                                resistanceDimension = travelPx
                            )
                            dragThumbPx = current
                        }
                    }
                    held = false
                    if (scrolled) return@awaitEachGesture
                    if (!dragged) {
                        latestOnCheckedChange.value(!latestChecked.value)
                    } else {
                        val velocity = tracker.calculateVelocity().x
                        val turnOn = if (abs(velocity) > 250f) velocity > 0f else current > (minThumbPx + maxThumbPx) / 2f
                        dragging = false
                        if (turnOn != latestChecked.value) {
                            latestOnCheckedChange.value(turnOn)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (if (dragging) dragThumbPx else thumbPx.value).roundToInt(),
                            y = with(density) { 2.dp.roundToPx() }
                        )
                    }
                    .size(27.dp)
                    .graphicsLayer {
                        scaleX = stretch
                        scaleY = 1f
                    }
                    .shadow(2.dp, CircleShape, clip = false)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

/**
 * Palettes
 */

/** Library grid cell. The colors fill the top of the card, since they are what people look for. */
@Composable
fun PaletteGridCard(
    title: String,
    subtitle: String,
    swatches: List<PaletteColor>,
    onClick: () -> Unit,
    isSaved: Boolean,
    modifier: Modifier = Modifier,
    photo: PalettePhoto? = null
) {
    val swatchDescription = stringResource(
        R.string.accessibility_palette_colors,
        swatches.joinToString(separator = ", ") { it.hexCode }
    )
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AtelierTheme.colors.card)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .drawWithContent {
                drawContent()
                drawRect(highlight.value)
            }
    ) {
        PalettePreview(
            colors = swatches,
            photo = photo,
            stripHeight = 28.dp,
            shape = RectangleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .semantics { contentDescription = swatchDescription }
        )
        Column(modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSaved) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = stringResource(R.string.library_filter_saved),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Navigation & Progress
 */

@Composable
fun BottomBar(
    currentScreen: AppScreen,
    onScreenSelected: (AppScreen) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    useCameraGlass: Boolean = currentScreen == AppScreen.Live
) {
    val destinations = remember {
        listOf(AppScreen.History, AppScreen.Live, AppScreen.Settings)
    }
    val selectedIndex = destinations.indexOf(currentScreen).takeIf { it >= 0 } ?: 1
    val reducedMotion = LocalReducedMotion.current
    val layoutDirection = LocalLayoutDirection.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useDarkGlass = isDark || useCameraGlass
    // On a black page the bar is a step lighter, so it reads as a surface and not just an outline.
    val glassBase = when {
        useCameraGlass -> Color.Black
        isDark -> Color(0xFF1E1E20)
        else -> Color.White
    }
    // One hairline that catches light at the top edge, like the rim of a piece of glass.
    val dockEdge = remember(useDarkGlass) {
        Brush.verticalGradient(
            if (useDarkGlass) {
                listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))
            } else {
                listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.08f))
            }
        )
    }
    val glassFill = glassBase.copy(alpha = if (useDarkGlass) 0.58f else 0.72f)
    val glassStyle = remember(useDarkGlass, glassBase) {
        HazeStyle(
            blurRadius = 32.dp,
            backgroundColor = glassBase.copy(alpha = if (useDarkGlass) 0.52f else 0.64f),
            tints = listOf(HazeTint(glassBase.copy(alpha = if (useDarkGlass) 0.38f else 0.48f)))
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockShape = CircleShape
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = CampaletteDock.IslandWidth)
                .fillMaxWidth()
                .height(CampaletteDock.IslandHeight)
                .shadow(4.dp, dockShape, clip = false)
                .clip(dockShape)
                .background(glassFill)
                .hazeEffect(
                    state = hazeState,
                    style = glassStyle
                ) {
                    noiseFactor = 0.04f
                }
                .border(width = 0.75.dp, brush = dockEdge, shape = dockShape)
                .testTag("bottom_navigation_island"),
            contentAlignment = Alignment.CenterStart
        ) {
            val density = LocalDensity.current
            // The pill keeps the same distance to the bar on every side, so their curves run parallel.
            val pillInset = 4.dp
            val itemWidth = (maxWidth - pillInset * 2) / destinations.size
            val itemWidthPx = with(density) { itemWidth.toPx() }
            val minimumAnchorPx = with(density) { pillInset.toPx() }
            fun anchorFor(logicalIndex: Int): Float =
                minimumAnchorPx + logicalIndex * itemWidthPx

            val lastLogicalIndex = destinations.lastIndex
            val maximumAnchorPx = minimumAnchorPx + lastLogicalIndex * itemWidthPx
            val selectedAnchorPx = anchorFor(selectedIndex)
            val indicatorOffset = remember { Animatable(selectedAnchorPx) }
            var dragOffsetPx by remember { mutableFloatStateOf(selectedAnchorPx) }
            var isDragging by remember { mutableStateOf(false) }
            var releaseVelocityPx by remember { mutableFloatStateOf(0f) }
            var settleRequest by remember { mutableIntStateOf(0) }

            LaunchedEffect(
                selectedIndex,
                itemWidthPx,
                layoutDirection,
                isDragging,
                settleRequest,
                reducedMotion
            ) {
                if (!isDragging) {
                    val target = anchorFor(selectedIndex)
                    if (reducedMotion) {
                        indicatorOffset.snapTo(target)
                    } else {
                        val carriesMomentum = abs(releaseVelocityPx) > itemWidthPx * 2f
                        indicatorOffset.animateTo(
                            targetValue = target,
                            animationSpec = spring(
                                dampingRatio = if (carriesMomentum) 0.82f else Spring.DampingRatioNoBouncy,
                                stiffness = 520f
                            ),
                            initialVelocity = releaseVelocityPx
                        )
                    }
                    dragOffsetPx = target
                    releaseVelocityPx = 0f
                }
            }

            val dragState = rememberDraggableState { delta ->
                val startRelativeDelta = if (layoutDirection == LayoutDirection.Rtl) -delta else delta
                val proposed = dragOffsetPx + startRelativeDelta
                dragOffsetPx = resistedNavigationOffset(
                    proposed = proposed,
                    minimum = minimumAnchorPx,
                    maximum = maximumAnchorPx,
                    resistanceDimension = itemWidthPx
                )
            }
            val visuallyActiveIndex = if (isDragging && itemWidthPx > 0f) {
                ((dragOffsetPx - minimumAnchorPx) / itemWidthPx)
                    .roundToInt()
                    .coerceIn(0, lastLogicalIndex)
            } else {
                selectedIndex
            }
            // Over the camera the scene can be any color, so the active tab is plain white there.
            val navigationAccent = if (useCameraGlass) Color.White else MaterialTheme.colorScheme.primary
            // Kept light, because the colored label has to stay readable on top of it.
            val indicatorColor = when {
                useCameraGlass -> Color.White.copy(alpha = 0.20f)
                isDark -> Color.White.copy(alpha = 0.11f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f)
            }
            val inactiveColor = if (useDarkGlass) {
                Color.White.copy(alpha = 0.78f)
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f)
            }

            Box(
                modifier = Modifier
                    .offset {
                        val x = if (isDragging) dragOffsetPx else indicatorOffset.value
                        IntOffset(x.roundToInt(), 0)
                    }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(vertical = pillInset)
                    .graphicsLayer {
                        val dragScale = if (isDragging && !reducedMotion) 1.035f else 1f
                        scaleX = dragScale
                        scaleY = dragScale
                    }
                    .clip(CircleShape)
                    .background(indicatorColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = pillInset)
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        onDragStarted = {
                            indicatorOffset.stop()
                            dragOffsetPx = indicatorOffset.value
                            isDragging = true
                        },
                        onDragStopped = { velocity ->
                            val startRelativeVelocity = if (layoutDirection == LayoutDirection.Rtl) -velocity else velocity
                            val projectionVelocity = if (reducedMotion) 0f else startRelativeVelocity
                            val projected = projectNavigationOffset(dragOffsetPx, projectionVelocity)
                            val targetLogicalIndex = ((projected - minimumAnchorPx) / itemWidthPx)
                                .roundToInt()
                                .coerceIn(0, lastLogicalIndex)
                            releaseVelocityPx = projectionVelocity
                            indicatorOffset.snapTo(dragOffsetPx)
                            settleRequest++
                            isDragging = false
                            val destination = destinations[targetLogicalIndex]
                            if (destination != currentScreen) onScreenSelected(destination)
                        }
                    )
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarItem(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = stringResource(R.string.bottom_nav_library),
                    selected = currentScreen == AppScreen.History,
                    visuallyActive = visuallyActiveIndex == 0,
                    activeColor = navigationAccent,
                    inactiveColor = inactiveColor,
                    onClick = { onScreenSelected(AppScreen.History) },
                    modifier = Modifier.weight(1f)
                )

                BottomBarItem(
                    icon = Icons.Rounded.CameraAlt,
                    label = stringResource(R.string.bottom_nav_camera),
                    selected = currentScreen == AppScreen.Live,
                    visuallyActive = visuallyActiveIndex == 1,
                    activeColor = navigationAccent,
                    inactiveColor = inactiveColor,
                    onClick = { onScreenSelected(AppScreen.Live) },
                    modifier = Modifier.weight(1f)
                )

                BottomBarItem(
                    icon = Icons.Rounded.Settings,
                    label = stringResource(R.string.bottom_nav_settings),
                    selected = currentScreen == AppScreen.Settings,
                    visuallyActive = visuallyActiveIndex == 2,
                    activeColor = navigationAccent,
                    inactiveColor = inactiveColor,
                    onClick = { onScreenSelected(AppScreen.Settings) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun projectNavigationOffset(
    currentOffset: Float,
    velocity: Float,
    decelerationRate: Float = 0.99f
): Float = currentOffset + (velocity / 1000f) * decelerationRate / (1f - decelerationRate)

private fun resistedNavigationOffset(
    proposed: Float,
    minimum: Float,
    maximum: Float,
    resistanceDimension: Float
): Float = when {
    proposed < minimum -> minimum - rubberBandDistance(minimum - proposed, resistanceDimension)
    proposed > maximum -> maximum + rubberBandDistance(proposed - maximum, resistanceDimension)
    else -> proposed
}

internal fun rubberBandDistance(
    overshoot: Float,
    dimension: Float,
    constant: Float = 0.55f
): Float = if (dimension <= 0f) {
    0f
} else {
    (overshoot * dimension * constant) / (dimension + constant * abs(overshoot))
}

@Composable
private fun BottomBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    visuallyActive: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val color by animateColorAsState(
        targetValue = if (visuallyActive) activeColor else inactiveColor,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsColorSpring,
        label = "Color"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Bottom navigation press"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
                semanticsOnClick {
                    onClick()
                    true
                }
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            // The label keeps room for letters that hang below the line. Without this, the group
            // is centered by its boxes but looks too high.
            .padding(top = 1.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        CappedFontScale {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CaptureProgress(modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val findingColors = stringResource(R.string.finding_colors)
    val rotation = if (reducedMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "Capture spinner").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "Spinner rotation"
        )
    }

    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(12.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.52f))
            .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .semantics { contentDescription = findingColors },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = rotation?.value ?: 0f }
        ) {
            val stroke = Stroke(width = 2.25.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 88f,
                useCenter = false,
                style = stroke
            )
        }
    }
}

private fun fillCenterScale(
    containerSize: IntSize,
    bitmapWidth: Int,
    bitmapHeight: Int
): Float = max(
    containerSize.width.toFloat() / bitmapWidth.toFloat(),
    containerSize.height.toFloat() / bitmapHeight.toFloat()
)

private fun fillCenterBitmapCoord(
    touch: Float,
    container: Int,
    bitmapSize: Int,
    scale: Float
): Float = (touch + (bitmapSize * scale - container) / 2f) / scale

private val LoupeRadius = 56.dp
private val LoupeRingWidth = 7.dp
private const val LOUPE_ZOOM = 3f

/**
 * Magnifies the pixels under the finger. The ring takes on the color being sampled, so it can be
 * judged at a larger size than the few pixels in the middle.
 */
@Composable
fun MagnifierLoupe(
    bitmap: Bitmap,
    touchPoint: Offset,
    containerSize: IntSize,
    modifier: Modifier = Modifier,
    hexCode: String = ""
) {
    val srcRect = remember { android.graphics.Rect() }
    val destRect = remember { android.graphics.Rect() }
    val sampled = remember(hexCode) {
        runCatching { Color(hexCode.toColorInt()) }.getOrDefault(Color.White)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val gap = 36.dp.roundToPx()
                val x = (touchPoint.x.roundToInt() - placeable.width / 2)
                    .coerceIn(0, (containerSize.width - placeable.width).coerceAtLeast(0))
                val y = (touchPoint.y.roundToInt() - placeable.height - gap)
                    .coerceIn(0, (containerSize.height - placeable.height).coerceAtLeast(0))
                layout(placeable.width, placeable.height) { placeable.place(x, y) }
            }
            .padding(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(LoupeRadius * 2)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.Black)
        ) {
            if (containerSize.width == 0 || containerSize.height == 0 ||
                bitmap.width == 0 || bitmap.height == 0
            ) {
                return@Canvas
            }
            val scale = fillCenterScale(containerSize, bitmap.width, bitmap.height)
            val mappedX = fillCenterBitmapCoord(touchPoint.x, containerSize.width, bitmap.width, scale)
            val mappedY = fillCenterBitmapCoord(touchPoint.y, containerSize.height, bitmap.height, scale)
            val radius = size.width / 2f
            val sampleRadius = radius / LOUPE_ZOOM / scale
            val left = mappedX - sampleRadius
            val top = mappedY - sampleRadius
            val span = sampleRadius * 2f
            srcRect.set(
                left.coerceAtLeast(0f).toInt(),
                top.coerceAtLeast(0f).toInt(),
                (left + span).coerceAtMost(bitmap.width.toFloat()).toInt(),
                (top + span).coerceAtMost(bitmap.height.toFloat()).toInt()
            )
            if (srcRect.width() > 0 && srcRect.height() > 0) {
                destRect.set(
                    ((srcRect.left - left) / span * size.width).roundToInt(),
                    ((srcRect.top - top) / span * size.width).roundToInt(),
                    ((srcRect.right - left) / span * size.width).roundToInt(),
                    ((srcRect.bottom - top) / span * size.width).roundToInt()
                )
                drawContext.canvas.nativeCanvas.drawBitmap(bitmap, srcRect, destRect, null)
            }

            val ring = LoupeRingWidth.toPx()
            val hairline = 1.dp.toPx()
            drawCircle(sampled, radius = radius - ring / 2f, style = Stroke(ring))
            drawCircle(Color.White, radius = radius - hairline / 2f, style = Stroke(hairline))
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = radius - ring - hairline / 2f,
                style = Stroke(hairline)
            )

            // Exactly the part of the photo that is read, at the magnification shown.
            val reticle = AtelierData.SAMPLE_RADIUS.dp.toPx() * LOUPE_ZOOM
            drawCircle(Color.Black.copy(alpha = 0.4f), radius = reticle, style = Stroke(3.dp.toPx()))
            drawCircle(Color.White, radius = reticle, style = Stroke(1.5.dp.toPx()))
        }
        if (hexCode.isNotEmpty()) {
            Text(
                text = hexCode,
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = Color.White,
                modifier = Modifier
                    .clip(AtelierShapes.control)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
