package com.vishnu.campalette.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.vishnu.campalette.R
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val SCRIM_ALPHA = 0.40f
private const val FLING_VELOCITY = 700f

/**
 * Position of a bottom sheet, in pixels below its resting place. The scrim follows the same value,
 * so the background brightens under the finger while the sheet is pulled down.
 */
@Stable
private class SheetMotion(private val scope: CoroutineScope) {
    var height by mutableFloatStateOf(0f)
    var offset by mutableFloatStateOf(0f)
        private set
    private var pulled = 0f
    private var settling: Job? = null

    val openFraction: Float
        get() = if (height <= 0f) 0f else (1f - offset / height).coerceIn(0f, 1f)

    fun place(value: Float) {
        settling?.cancel()
        pulled = value
        offset = value
    }

    fun drag(delta: Float) {
        settling?.cancel()
        pulled += delta
        // Past its resting place the sheet resists instead of coming loose from the bottom.
        offset = if (pulled < 0f) -rubberBandDistance(-pulled, height) else pulled
    }

    fun settle(target: Float, velocity: Float = 0f, onSettled: () -> Unit = {}) {
        settling?.cancel()
        settling = scope.launch {
            animate(
                initialValue = offset,
                targetValue = target,
                initialVelocity = velocity,
                animationSpec = spring(
                    dampingRatio = if (target == 0f && abs(velocity) > FLING_VELOCITY) 0.86f else 1f,
                    stiffness = 420f,
                    visibilityThreshold = 0.5f
                )
            ) { value, _ ->
                offset = value
                pulled = value
            }
            onSettled()
        }
    }
}

/**
 * A sheet that is only as tall as its content. On phones it slides up from the bottom and can be
 * pulled down from anywhere, including from a list that is already at its top. On wider windows it
 * is a centered dialog. Scrolling [content] goes in [Modifier.sheetContent], which clears the gesture bar.
 */
@Composable
fun AtelierSheet(
    title: String,
    subtitle: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    toastHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 480
    val compact = LocalWindowSizeClass.current == CampaletteWindowSizeClass.Compact || compactHeight
    val reducedMotion = LocalReducedMotion.current
    val slides = compact && !reducedMotion
    val scope = rememberCoroutineScope()
    val motion = remember { SheetMotion(scope) }
    val fade = remember { Animatable(0f) }
    val latestOnDismiss = rememberUpdatedState(onDismiss)
    var presented by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }
    val minimumPull = with(LocalDensity.current) { 72.dp.toPx() }

    fun dismiss(velocity: Float = 0f) {
        if (dismissing) return
        dismissing = true
        if (slides) {
            motion.settle(motion.height, velocity) { latestOnDismiss.value() }
        } else {
            scope.launch {
                fade.animateTo(0f, tween(if (reducedMotion) 90 else 160))
                latestOnDismiss.value()
            }
        }
    }

    fun release(velocity: Float) {
        val shouldDismiss = if (abs(velocity) > FLING_VELOCITY) {
            velocity > 0f
        } else {
            motion.offset > maxOf(motion.height * 0.30f, minimumPull)
        }
        when {
            shouldDismiss -> dismiss(velocity)
            reducedMotion -> motion.place(0f)
            else -> motion.settle(0f, velocity)
        }
    }

    LaunchedEffect(presented) {
        if (!presented) return@LaunchedEffect
        if (slides) {
            motion.place(motion.height)
            fade.snapTo(1f)
            motion.settle(0f)
        } else {
            fade.animateTo(1f, tween(if (reducedMotion) 90 else 180))
        }
    }

    val pullFromList = remember(compact) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!compact || available.y >= 0f || motion.offset <= 0f) return Offset.Zero
                val used = maxOf(available.y, -motion.offset)
                motion.drag(used)
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!compact || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                motion.drag(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!compact || motion.offset <= 0f) return Velocity.Zero
                release(available.y)
                return available
            }
        }
    }

    Dialog(
        onDismissRequest = { dismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        val pageWindow = LocalActivity.current?.window
        val isDark = AtelierTheme.colors.isDark
        SideEffect {
            if (window == null) return@SideEffect
            // The sheet draws its own scrim. The window's dim would appear at once and add to it.
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
            // The page stays visible behind the status bar, so keep the icon color it had.
            WindowCompat.getInsetsController(window, view).apply {
                if (pageWindow != null) {
                    isAppearanceLightStatusBars = WindowCompat
                        .getInsetsController(pageWindow, pageWindow.decorView)
                        .isAppearanceLightStatusBars
                }
                isAppearanceLightNavigationBars = !isDark
            }
        }
        Box(modifier = Modifier.fillMaxSize().then(modifier)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fade.value * if (compact) motion.openFraction else 1f }
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .semantics { contentDescription = dismissLabel }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = dismissLabel,
                        onClick = { dismiss() }
                    )
            )
            val safeSides = WindowInsetsSides.Horizontal +
                if (compact) WindowInsetsSides.Top else WindowInsetsSides.Vertical
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(safeSides)),
                contentAlignment = if (compact) Alignment.BottomCenter else Alignment.Center
            ) {
                val sheetColor = AtelierTheme.colors.sheet
                Surface(
                    modifier = Modifier
                        .widthIn(max = if (compact) 640.dp else 560.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxHeight * if (compactHeight) 1f else 0.94f)
                        .onSizeChanged { size ->
                            motion.height = size.height.toFloat()
                            if (size.height > 0) presented = true
                        }
                        .graphicsLayer {
                            translationY = motion.offset
                            alpha = fade.value
                            if (!compact && !reducedMotion) {
                                scaleX = 0.96f + 0.04f * fade.value
                                scaleY = scaleX
                            }
                        }
                        .drawBehind {
                            // Fills the gap below the sheet while it stretches past its resting place.
                            if (compact && motion.offset < 0f) {
                                drawRect(
                                    color = sheetColor,
                                    topLeft = Offset(0f, size.height - 1f),
                                    size = Size(size.width, 1f - motion.offset)
                                )
                            }
                        }
                        .nestedScroll(pullFromList)
                        .draggable(
                            state = rememberDraggableState(motion::drag),
                            orientation = Orientation.Vertical,
                            enabled = compact,
                            onDragStopped = { velocity -> release(velocity) }
                        )
                        .pointerInput(Unit) { detectTapGestures(onTap = {}) }
                        .semantics {
                            paneTitle = title
                            isTraversalGroup = true
                        },
                    shape = if (compact) AtelierShapes.sheet else AtelierShapes.dialog,
                    color = sheetColor
                ) {
                    Column(
                        modifier = Modifier
                            .then(if (reducedMotion) Modifier else Modifier.animateContentSize())
                    ) {
                        if (compact) DragHandle() else Spacer(Modifier.height(12.dp))
                        SheetHeader(title = title, subtitle = subtitle, onDone = { dismiss() })
                        content()
                    }
                }
            }
            if (toastHostState != null) {
                AtelierToastHost(
                    hostState = toastHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                )
            }
        }
    }
}

/** Scrolls, and ends above the gesture bar while still passing underneath it on the way. */
@Composable
fun Modifier.sheetContent(): Modifier = this
    .verticalScroll(rememberScrollState())
    .navigationBarsPadding()
    .padding(start = AtelierSpacing.Screen, end = AtelierSpacing.Screen, top = 8.dp, bottom = 24.dp)

@Composable
private fun DragHandle() {
    Box(
        modifier = Modifier.fillMaxWidth().height(18.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            Modifier
                .size(width = 36.dp, height = 5.dp)
                .clip(AtelierShapes.control)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
        )
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String, onDone: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            // Leaves room for Done on both sides, so a long name cannot run underneath it.
            modifier = Modifier.padding(horizontal = 76.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(AtelierShapes.control)
                .clickable(role = Role.Button, onClick = onDone)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.editor_color_picker_done),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
