package com.vishnu.campalette.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlipCameraIos
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.MainActivity
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.R
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.ColorSample
import com.vishnu.campalette.ui.components.AtelierSpacing
import com.vishnu.campalette.ui.components.CameraPreview
import com.vishnu.campalette.ui.components.CampaletteWindowSizeClass
import com.vishnu.campalette.ui.components.CaptureProgress
import com.vishnu.campalette.ui.components.Chevron
import com.vishnu.campalette.ui.components.GroupCard
import com.vishnu.campalette.ui.components.GroupDivider
import com.vishnu.campalette.ui.components.GroupRow
import com.vishnu.campalette.ui.components.LocalWindowSizeClass
import com.vishnu.campalette.ui.components.MagnifierLoupe
import com.vishnu.campalette.ui.components.PhotoPlacement
import com.vishnu.campalette.ui.components.PhotoSpots
import com.vishnu.campalette.ui.components.PrimaryButton
import com.vishnu.campalette.ui.components.SecondaryButton
import com.vishnu.campalette.ui.components.SectionHeader
import com.vishnu.campalette.ui.components.blockTouchPassthrough
import com.vishnu.campalette.ui.components.dockClearance
import com.vishnu.campalette.ui.components.rememberRowHighlight
import com.vishnu.campalette.ui.components.shutterClearance
import com.vishnu.campalette.ui.components.swatchEdge
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme
import com.vishnu.campalette.ui.theme.ExpressiveEffectsColorSpring
import com.vishnu.campalette.ui.theme.ExpressiveEffectsSpring
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import com.vishnu.campalette.ui.theme.tabular
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * State Holders
 */
@Immutable
data class SamplingLoupeState(
    val bitmap: Bitmap,
    val touchPoint: Offset,
    val containerSize: IntSize,
    val hexCode: String
)

@Immutable
data class LiveCameraState(
    val palette: List<PaletteColor>,
    val selectedColor: PaletteColor?,
    val isCapturing: Boolean,
    val hasCapturedPalette: Boolean,
    val paletteName: String,
    val previewSize: IntSize,
    val isPaletteSaved: Boolean = false,
    /** The colors that were found in the photo on screen. */
    val photoColors: List<PaletteColor> = emptyList()
)

/**
 * Live Camera Screen
 * Implements a 3-layer architecture:
 * 1. Background: Camera Preview or Captured Image
 * 2. Middle: Chrome (Top/Bottom bars)
 * 3. Foreground: Radial Menu or Overlays
 */
@Composable
fun LiveCameraScreen(
    state: LiveCameraState,
    activity: MainActivity,
    capturedImage: Bitmap?,
    samplingLoupe: SamplingLoupeState?,
    gridEnabled: Boolean,
    flashEnabled: Boolean,
    flashAvailable: Boolean,
    lensFacing: Int,
    largeTouchTargets: Boolean,
    onCapture: () -> Unit,
    onCapturePress: () -> Unit = {},
    onClearCapture: () -> Unit,
    onEditPalette: () -> Unit,
    onSavePalette: () -> Unit,
    onPreviewMeasured: (IntSize) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onSampleTap: (ColorSample) -> Unit,
    onSampleLongPress: (ColorSample) -> Unit,
    onSampleDrag: (ColorSample) -> Unit,
    onSampleDragEnd: () -> Unit,
    onColorSelected: (PaletteColor) -> Unit,
    onCameraError: (String) -> Unit,
    onImportGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnSampleTap = rememberUpdatedState(onSampleTap)
    val latestOnSampleLongPress = rememberUpdatedState(onSampleLongPress)
    val latestOnSampleDrag = rememberUpdatedState(onSampleDrag)
    val latestOnSampleDragEnd = rememberUpdatedState(onSampleDragEnd)
    val hexCache = remember { LiveLoupeHexCache() }
    var localLoupe by remember { mutableStateOf<SamplingLoupeState?>(null) }
    val visibleLoupe = localLoupe ?: samplingLoupe

    val sampleRadius = with(LocalDensity.current) { AtelierData.SAMPLE_RADIUS.dp.toPx() }

    val handleSampleTap = remember(sampleRadius) {
        { bitmap: Bitmap, offset: Offset, size: IntSize ->
            localLoupe = null
            AtelierData.sampleColor(bitmap, offset, size, sampleRadius)?.let(latestOnSampleTap.value)
            Unit
        }
    }
    val handleSampleLongPress = remember(sampleRadius) {
        { bitmap: Bitmap, offset: Offset, size: IntSize ->
            val sampled = AtelierData.sampleColor(bitmap, offset, size, sampleRadius)
            if (sampled != null) {
                localLoupe = SamplingLoupeState(
                    bitmap = bitmap,
                    touchPoint = offset,
                    containerSize = size,
                    hexCode = hexCache.hex(sampled.color)
                )
                latestOnSampleLongPress.value(sampled)
            }
        }
    }
    val handleSampleDrag = remember(sampleRadius) {
        { bitmap: Bitmap, offset: Offset, size: IntSize ->
            val sampled = AtelierData.sampleColor(bitmap, offset, size, sampleRadius)
            if (sampled != null) {
                val previous = localLoupe
                val hexCode = hexCache.hex(sampled.color)
                localLoupe = if (
                    previous != null &&
                    previous.bitmap === bitmap &&
                    previous.containerSize == size
                ) {
                    if (previous.touchPoint == offset && previous.hexCode == hexCode) {
                        previous
                    } else {
                        previous.copy(touchPoint = offset, hexCode = hexCode)
                    }
                } else {
                    SamplingLoupeState(bitmap, offset, size, hexCode)
                }
                latestOnSampleDrag.value(sampled)
            }
        }
    }
    val handleSampleDragEnd = remember {
        {
            localLoupe = null
            latestOnSampleDragEnd.value()
        }
    }

    BackHandler(enabled = localLoupe != null) {
        localLoupe = null
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        LiveCameraBody(
            state = state,
            activity = activity,
            capturedImage = capturedImage,
            gridEnabled = gridEnabled,
            flashEnabled = flashEnabled,
            flashAvailable = flashAvailable,
            lensFacing = lensFacing,
            largeTouchTargets = largeTouchTargets,
            onCapture = onCapture,
            onCapturePress = onCapturePress,
            onClearCapture = onClearCapture,
            onEditPalette = onEditPalette,
            onSavePalette = onSavePalette,
            onPreviewMeasured = onPreviewMeasured,
            onFlipCamera = onFlipCamera,
            onToggleFlash = onToggleFlash,
            onToggleGrid = onToggleGrid,
            onFlashAvailabilityChanged = onFlashAvailabilityChanged,
            onSampleTap = handleSampleTap,
            onSampleLongPress = handleSampleLongPress,
            onSampleDrag = handleSampleDrag,
            onSampleDragEnd = handleSampleDragEnd,
            onColorSelected = onColorSelected,
            onCameraError = onCameraError,
            onImportGallery = onImportGallery
        )
        visibleLoupe?.let { loupe ->
            MagnifierLoupe(
                bitmap = loupe.bitmap,
                touchPoint = loupe.touchPoint,
                containerSize = loupe.containerSize,
                hexCode = loupe.hexCode
            )
        }
    }
}

@Composable
private fun LiveCameraBody(
    state: LiveCameraState,
    activity: MainActivity,
    capturedImage: Bitmap?,
    gridEnabled: Boolean,
    flashEnabled: Boolean,
    flashAvailable: Boolean,
    lensFacing: Int,
    largeTouchTargets: Boolean,
    onCapture: () -> Unit,
    onCapturePress: () -> Unit,
    onClearCapture: () -> Unit,
    onEditPalette: () -> Unit,
    onSavePalette: () -> Unit,
    onPreviewMeasured: (IntSize) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onSampleTap: (Bitmap, Offset, IntSize) -> Unit,
    onSampleLongPress: (Bitmap, Offset, IntSize) -> Unit,
    onSampleDrag: (Bitmap, Offset, IntSize) -> Unit,
    onSampleDragEnd: () -> Unit,
    onColorSelected: (PaletteColor) -> Unit,
    onCameraError: (String) -> Unit,
    onImportGallery: () -> Unit
) {
    val dockPadding = dockClearance()
    val liveStripPadding = shutterClearance()
    val sizeClass = LocalWindowSizeClass.current
    val reducedMotion = LocalReducedMotion.current
    val reviewOnSide = sizeClass == CampaletteWindowSizeClass.Expanded &&
        LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    val reviewTransformOrigin = if (reviewOnSide) TransformOrigin(1f, 0.5f) else TransformOrigin(0.5f, 1f)
    val compactHeight = LocalConfiguration.current.screenHeightDp < 480
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues()
    val safeStartPadding = safeDrawingPadding.calculateStartPadding(layoutDirection)
    val safeEndPadding = safeDrawingPadding.calculateEndPadding(layoutDirection)
    Box(Modifier.fillMaxSize()) {
        if (capturedImage != null) {
            androidx.compose.foundation.Image(
                bitmap = capturedImage.asImageBitmap(),
                contentDescription = stringResource(R.string.captured_image),
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged(onPreviewMeasured)
                    .pointerInput(capturedImage) {
                        detectTapGestures(
                            onTap = { onSampleTap(capturedImage, it, size) }
                        )
                    }
                    .pointerInput(capturedImage) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onSampleLongPress(capturedImage, it, size) },
                            onDrag = { change, _ ->
                                change.consume()
                                onSampleDrag(capturedImage, change.position, size)
                            },
                            onDragEnd = onSampleDragEnd,
                            onDragCancel = onSampleDragEnd
                        )
                    },
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
            if (state.photoColors.isNotEmpty() && state.previewSize != IntSize.Zero) {
                val placement = remember(capturedImage, state.previewSize) {
                    PhotoPlacement(IntSize(capturedImage.width, capturedImage.height), state.previewSize)
                }
                PhotoSpots(state.photoColors, placement, litHex = null, modifier = Modifier.fillMaxSize())
            }
        } else {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                lensFacing = lensFacing,
                flashEnabled = flashEnabled,
                gridEnabled = gridEnabled,
                onPreviewMeasured = onPreviewMeasured,
                onFlashAvailabilityChanged = onFlashAvailabilityChanged,
                onCameraError = onCameraError,
                onSampleTap = onSampleTap,
                onSampleLongPress = onSampleLongPress,
                onSampleDrag = onSampleDrag,
                onSampleDragEnd = onSampleDragEnd,
                activity = activity
            )
        }

        CameraEdgeShade()

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = 14.dp + safeStartPadding,
                    top = 10.dp,
                    end = 14.dp + safeEndPadding,
                    bottom = 10.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CameraChromeButton(
                onClick = if (capturedImage != null) onClearCapture else onImportGallery,
                contentDescription = stringResource(
                    if (capturedImage != null) R.string.clear_capture else R.string.import_photo
                )
            ) {
                Icon(
                    if (capturedImage != null) Icons.Rounded.Close else Icons.Rounded.Image,
                    contentDescription = null,
                    tint = Color.White
                )
            }

            if (capturedImage != null) {
                CameraChromeButton(
                    onClick = onSavePalette,
                    contentDescription = stringResource(if (state.isPaletteSaved) R.string.palette_saved else R.string.save_palette)
                ) {
                    SaveIcon(state.isPaletteSaved)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (flashAvailable) {
                        val flashTint by animateColorAsState(
                            targetValue = if (flashEnabled) Color(0xFFFFD60A) else Color.White,
                            animationSpec = if (reducedMotion) snap() else ExpressiveEffectsColorSpring,
                            label = "Flash tint"
                        )
                        CameraChromeButton(onClick = onToggleFlash, contentDescription = stringResource(R.string.toggle_flash)) {
                            Icon(
                                if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = null,
                                tint = flashTint
                            )
                        }
                    }
                    val gridTint by animateColorAsState(
                        targetValue = if (gridEnabled) Color(0xFFFFD60A) else Color.White,
                        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsColorSpring,
                        label = "Grid tint"
                    )
                    CameraChromeButton(onClick = onToggleGrid, contentDescription = stringResource(R.string.toggle_grid)) {
                        Icon(
                            Icons.Rounded.GridOn,
                            contentDescription = null,
                            tint = gridTint
                        )
                    }
                    CameraChromeButton(onClick = onFlipCamera, contentDescription = stringResource(R.string.flip_camera)) {
                        Icon(Icons.Rounded.FlipCameraIos, contentDescription = null, tint = Color.White)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.isCapturing,
            modifier = Modifier.align(Alignment.Center),
            enter = if (reducedMotion) {
                fadeIn(snap())
            } else {
                fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.92f)
            },
            exit = if (reducedMotion) {
                fadeOut(snap())
            } else {
                fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.92f)
            }
        ) {
            CaptureProgress()
        }

        AnimatedVisibility(
            visible = capturedImage != null && !state.isCapturing && state.palette.isNotEmpty(),
            modifier = if (reviewOnSide && compactHeight) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 20.dp + safeEndPadding,
                        bottom = dockClearance(extraAboveIsland = 8.dp)
                    )
                    .width(380.dp)
            } else if (reviewOnSide) {
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        end = 20.dp + safeEndPadding,
                        top = 88.dp,
                        bottom = dockPadding
                    )
                    .width(380.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 14.dp + safeStartPadding,
                        end = 14.dp + safeEndPadding,
                        bottom = dockPadding
                    )
                    .widthIn(max = 480.dp)
            },
            enter = if (reducedMotion) {
                fadeIn(snap())
            } else {
                fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.96f, transformOrigin = reviewTransformOrigin)
            },
            exit = if (reducedMotion) {
                fadeOut(snap())
            } else {
                fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f, transformOrigin = reviewTransformOrigin)
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(18.dp, AtelierShapes.dialog, clip = false),
                shape = AtelierShapes.dialog,
                color = AtelierTheme.colors.sheet,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                if (state.palette.isNotEmpty()) {
                    Column(modifier = Modifier.padding(if (compactHeight && reviewOnSide) 12.dp else 16.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = state.paletteName.ifBlank { stringResource(R.string.live_palette) },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.review_hint,
                                    pluralStringResource(
                                        R.plurals.library_color_count,
                                        state.palette.size,
                                        state.palette.size
                                    )
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(if (compactHeight && reviewOnSide) 8.dp else 14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(
                                    when {
                                        largeTouchTargets -> 64.dp
                                        compactHeight && reviewOnSide -> 40.dp
                                        else -> 72.dp
                                    }
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .swatchEdge(RoundedCornerShape(18.dp))
                        ) {
                            state.palette.forEach { paletteColor ->
                                key(paletteColor.hexCode) {
                                    PaletteSwatchChip(paletteColor = paletteColor, onClick = onColorSelected)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(if (compactHeight && reviewOnSide) 8.dp else 14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryButton(
                                text = stringResource(R.string.retake),
                                onClick = onClearCapture,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            PrimaryButton(
                                text = stringResource(R.string.editor_title),
                                onClick = onEditPalette,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.palette.isNotEmpty() && !state.isCapturing && capturedImage == null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 18.dp, end = 18.dp, bottom = liveStripPadding)
                .widthIn(max = 480.dp),
            enter = if (reducedMotion) {
                fadeIn(snap())
            } else {
                fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 1f))
            },
            exit = if (reducedMotion) {
                fadeOut(snap())
            } else {
                fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 1f))
            }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AtelierShapes.control,
                color = Color.Black.copy(alpha = 0.52f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(AtelierShapes.control)
                            .border(0.5.dp, Color.White.copy(alpha = 0.22f), AtelierShapes.control)
                    ) {
                        state.palette.forEach { paletteColor ->
                            key(paletteColor.hexCode) {
                                PaletteSwatchChip(paletteColor = paletteColor, onClick = onColorSelected)
                            }
                        }
                    }
                    IconButton(onClick = onSavePalette) {
                        SaveIcon(
                            saved = state.isPaletteSaved,
                            contentDescription = stringResource(
                                if (state.isPaletteSaved) R.string.palette_saved else R.string.save_palette
                            )
                        )
                    }
                }
            }
        }

        // Sampling has no button of its own, so the first tap needs a nudge.
        AnimatedVisibility(
            visible = capturedImage == null && !state.isCapturing && state.palette.isEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 18.dp, end = 18.dp, bottom = liveStripPadding),
            enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(220, delayMillis = 500)),
            exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(120))
        ) {
            Text(
                text = stringResource(R.string.live_hint),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(AtelierShapes.control)
                    .background(Color.Black.copy(alpha = 0.46f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        AnimatedVisibility(
            visible = capturedImage == null && !state.isCapturing,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = dockPadding),
            enter = if (reducedMotion) fadeIn(snap()) else fadeIn(tween(140)),
            exit = if (reducedMotion) fadeOut(snap()) else fadeOut(tween(100))
        ) {
            CameraShutterButton(onClick = onCapture, onPress = onCapturePress)
        }
    }
}

/** Keeps white controls and the clock readable over bright scenes. */
@Composable
private fun CameraEdgeShade() {
    Box(
        Modifier.fillMaxSize().drawBehind {
            val top = 140.dp.toPx()
            val bottom = 240.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent), endY = top),
                size = Size(size.width, top)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.46f)),
                    startY = size.height - bottom,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - bottom),
                size = Size(size.width, bottom)
            )
        }
    )
}

/** Swaps bookmark for check with a small pop, so saving is confirmed where the finger is. */
@Composable
private fun SaveIcon(saved: Boolean, contentDescription: String? = null) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = saved,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(snap()).togetherWith(fadeOut(snap()))
            } else {
                (fadeIn(tween(120)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = 500f), initialScale = 0.5f))
                    .togetherWith(fadeOut(tween(80)))
            }
        },
        label = "Save icon"
    ) { isSaved ->
        Icon(
            if (isSaved) Icons.Rounded.Check else Icons.Rounded.BookmarkBorder,
            contentDescription = contentDescription,
            tint = Color.White
        )
    }
}

@Composable
private fun CameraShutterButton(
    onClick: () -> Unit,
    onPress: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val latestOnPress = rememberUpdatedState(onPress)
    LaunchedEffect(isPressed) {
        if (isPressed) latestOnPress.value()
    }
    val reducedMotion = LocalReducedMotion.current
    val ringScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Shutter ring press"
    )
    val discScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.93f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Shutter disc press"
    )
    val captureDescription = stringResource(R.string.capture_photo)
    Box(
        modifier = Modifier
            .size(76.dp)
            .semantics {
                contentDescription = captureDescription
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .scale(ringScale)
                .border(4.dp, Color.White, CircleShape)
                .background(Color.Black.copy(alpha = 0.16f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(60.dp)
                .scale(discScale)
                .background(Color.White, CircleShape)
        )
    }
}

@Composable
private fun CameraChromeButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.97f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Chrome button press"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .scale(scale)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.34f),
            contentColor = Color.White
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

@Composable
private fun RowScope.PaletteSwatchChip(
    paletteColor: PaletteColor,
    onClick: (PaletteColor) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Swatch press"
    )
    val inspectDescription = stringResource(R.string.inspect_color, paletteColor.hexCode)
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .scale(scale)
            .background(Color(paletteColor.color))
            .semantics {
                contentDescription = inspectDescription
                role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = { onClick(paletteColor) }
            )
    )
}

/**
 * Color Detail Screen
 *
 * Opens on [paletteColor]. Tapping a tint or shade shows that color in place, so it can be copied,
 * saved, or added without losing the one it came from.
 */
@Composable
fun ColorDetailScreen(
    paletteColor: PaletteColor,
    paletteHexes: Set<String>,
    savedColorHexes: Set<String>,
    isPaletteSaved: Boolean,
    onShownColorChange: (PaletteColor) -> Unit,
    onCopy: (String) -> Unit,
    onSaveColor: (PaletteColor) -> Unit,
    onSavePalette: () -> Unit,
    onAddToPalette: (PaletteColor) -> Unit,
    onRemoveFromPalette: (PaletteColor) -> Unit,
    onShowColorBlindness: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shown by remember(paletteColor.color) { mutableStateOf(paletteColor) }
    val isInPalette = shown.hexCode in paletteHexes
    val isColorSaved = shown.hexCode in savedColorHexes
    val navigationBottomPadding = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .blockTouchPassthrough()
    ) {
        ColorHero(color = shown, onCopy = onCopy, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = AtelierSpacing.Screen,
                    top = 24.dp,
                    end = AtelierSpacing.Screen,
                    bottom = 24.dp + navigationBottomPadding
                ),
            verticalArrangement = Arrangement.spacedBy(AtelierSpacing.BetweenSections)
        ) {
            Column {
                SectionHeader(stringResource(R.string.color_values))
                GroupCard {
                    val formats = colorFormats(shown)
                    formats.forEachIndexed { index, (label, value) ->
                        FormatRow(label = label, value = value, onCopy = { onCopy(value) })
                        if (index < formats.lastIndex) GroupDivider(startIndent = 72.dp)
                    }
                }
            }

            Column {
                SectionHeader(stringResource(R.string.tints_and_shades))
                ColorRamp(
                    base = paletteColor,
                    selected = shown,
                    onSelect = {
                        shown = it
                        onShownColorChange(it)
                    }
                )
            }

            if (!isInPalette) {
                PrimaryButton(
                    text = stringResource(R.string.add_to_palette),
                    onClick = { onAddToPalette(shown) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            GroupCard {
                GroupRow(
                    title = stringResource(if (isColorSaved) R.string.color_saved else R.string.save_color),
                    onClick = { onSaveColor(shown) }
                ) {
                    RowIcon(if (isColorSaved) Icons.Rounded.Check else Icons.Rounded.BookmarkBorder)
                }
                if (!isPaletteSaved) {
                    GroupDivider()
                    GroupRow(
                        title = stringResource(R.string.save_palette),
                        onClick = onSavePalette
                    ) {
                        RowIcon(Icons.Rounded.BookmarkBorder)
                    }
                }
                GroupDivider()
                GroupRow(
                    title = stringResource(R.string.color_vision),
                    onClick = onShowColorBlindness
                ) {
                    Chevron()
                }
            }

            if (isInPalette) {
                GroupCard {
                    GroupRow(
                        title = stringResource(R.string.remove_from_palette),
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = { onRemoveFromPalette(shown) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorHero(
    color: PaletteColor,
    onCopy: (String) -> Unit,
    onBack: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val background by animateColorAsState(
        targetValue = Color(color.color),
        animationSpec = if (reducedMotion) snap() else tween(260),
        label = "Hero color"
    )
    val ink = Color(AtelierData.readableInk(color.color))
    val copyHexDescription = stringResource(R.string.copy_hex)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 232.dp)
            .drawBehind { drawRect(background) }
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = AtelierSpacing.Screen - 2.dp, top = 6.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(44.dp).background(ink.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_app),
                    tint = ink
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = copyHexDescription,
                    onClick = { onCopy(color.hexCode) }
                )
                .padding(horizontal = AtelierSpacing.Screen + AtelierSpacing.CardInset, vertical = 20.dp)
        ) {
            Text(
                text = color.hexCode,
                style = MaterialTheme.typography.displayLarge.tabular(),
                color = ink
            )
            Text(
                text = remember(color.color) { AtelierData.guessColorName(color.color) },
                style = MaterialTheme.typography.titleMedium,
                color = ink.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
private fun colorFormats(color: PaletteColor): List<Pair<String, String>> {
    val hexLabel = stringResource(R.string.format_hex)
    val rgbLabel = stringResource(R.string.format_rgb)
    val hslLabel = stringResource(R.string.format_hsl)
    return remember(color, hexLabel, rgbLabel, hslLabel) {
        val hsl = AtelierData.rgbToHsl(color.red, color.green, color.blue)
        listOf(
            hexLabel to color.hexCode,
            rgbLabel to "rgb(${color.red}, ${color.green}, ${color.blue})",
            hslLabel to "hsl(${hsl[0].roundToInt()}, ${hsl[1].roundToInt()}%, ${hsl[2].roundToInt()}%)"
        )
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun FormatRow(label: String, value: String, onCopy: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    var copies by remember(value) { mutableIntStateOf(0) }
    var copied by remember(value) { mutableStateOf(false) }
    LaunchedEffect(copies) {
        if (copies == 0) return@LaunchedEffect
        copied = true
        delay(1_400)
        copied = false
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(highlight.value) }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.copy),
                onClick = {
                    copies++
                    onCopy()
                }
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = AtelierSpacing.CardInset, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 56.dp).padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium).tabular(),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        CopyIcon(copied = copied)
    }
}

/** Turns into a check for a moment, so the copied row confirms itself. */
@Composable
private fun CopyIcon(copied: Boolean) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = copied,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(snap()).togetherWith(fadeOut(snap()))
            } else {
                (fadeIn(tween(120)) + scaleIn(tween(160), initialScale = 0.6f)).togetherWith(fadeOut(tween(80)))
            }
        },
        label = "Copy icon"
    ) { isCopied ->
        Icon(
            imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp).padding(1.dp)
        )
    }
}

/** One continuous run from the lightest tint to the darkest shade, with the original in between. */
@Composable
private fun ColorRamp(
    base: PaletteColor,
    selected: PaletteColor,
    onSelect: (PaletteColor) -> Unit
) {
    val ramp = remember(base) {
        val (tints, shades) = AtelierData.generateRelatedColors(base.color)
        tints.asReversed() + base + shades
    }
    val shape = AtelierShapes.card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(shape)
            .swatchEdge(shape)
            .selectableGroup()
    ) {
        ramp.forEach { color ->
            val isSelected = color.hexCode == selected.hexCode
            val marker by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = if (LocalReducedMotion.current) snap() else spring(dampingRatio = 0.6f, stiffness = 600f),
                label = "Ramp marker"
            )
            val description = stringResource(R.string.inspect_color, color.hexCode)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { contentDescription = description }
                    .selectable(
                        selected = isSelected,
                        interactionSource = null,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(color) }
                    )
                    .drawBehind {
                        drawRect(Color(color.color))
                        drawCircle(
                            color = Color(AtelierData.readableInk(color.color)),
                            radius = 5.dp.toPx() * marker.coerceAtLeast(0f)
                        )
                    }
            )
        }
    }
}

private class LiveLoupeHexCache {
    private var lastRgb = Int.MIN_VALUE
    private var lastHex = ""

    fun hex(color: Int): String {
        val rgb = 0xFFFFFF and color
        if (rgb == lastRgb && lastHex.isNotEmpty()) return lastHex
        lastRgb = rgb
        val chars = CharArray(7)
        chars[0] = '#'
        var value = rgb
        for (index in 6 downTo 1) {
            val nibble = value and 0xF
            chars[index] = if (nibble < 10) ('0' + nibble) else ('A' + (nibble - 10))
            value = value ushr 4
        }
        lastHex = String(chars)
        return lastHex
    }
}
