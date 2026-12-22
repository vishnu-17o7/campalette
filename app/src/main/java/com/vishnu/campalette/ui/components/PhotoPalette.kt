package com.vishnu.campalette.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.R
import com.vishnu.campalette.color.ColorArea
import com.vishnu.campalette.color.PhotoColorMap
import com.vishnu.campalette.color.PhotoSpot
import com.vishnu.campalette.data.PalettePhoto
import com.vishnu.campalette.data.PhotoStore
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Null in previews, where palettes show without their photos. */
val LocalPhotoStore = staticCompositionLocalOf<PhotoStore?> { null }

private sealed interface PhotoState {
    data object Loading : PhotoState
    data object Missing : PhotoState
    class Ready(val bitmap: Bitmap) : PhotoState {
        val image: ImageBitmap = bitmap.asImageBitmap()
    }
}

@Composable
private fun rememberPhoto(photo: PalettePhoto?, detail: PhotoStore.Detail): PhotoState {
    val store = LocalPhotoStore.current
    if (photo == null || store == null) return PhotoState.Missing
    var state by remember(store, photo.id, detail) {
        mutableStateOf(store.cached(photo, detail)?.let(PhotoState::Ready) ?: PhotoState.Loading)
    }
    LaunchedEffect(store, photo.id, detail) {
        if (state is PhotoState.Loading) {
            state = store.load(photo, detail)?.let(PhotoState::Ready) ?: PhotoState.Missing
        }
    }
    return state
}

/** Where a photo that fills a box ends up, so that spots can be put on top of it. */
internal class PhotoPlacement(photo: IntSize, private val box: IntSize, verticalBias: Float = 0.5f) {
    private val scale = max(box.width / photo.width.toFloat(), box.height / photo.height.toFloat())
    val size = IntSize((photo.width * scale).roundToInt(), (photo.height * scale).roundToInt())
    val offset = IntOffset(
        ((box.width - size.width) / 2f).roundToInt(),
        ((box.height - size.height) * verticalBias).roundToInt()
    )

    fun locate(spot: PhotoSpot) = Offset(offset.x + spot.x * size.width, offset.y + spot.y * size.height)

    fun shows(spot: PhotoSpot, margin: Float = 0f): Boolean {
        val at = locate(spot)
        return at.x in margin..box.width - margin && at.y in margin..box.height - margin
    }

    companion object {
        /** Slides a photo that is too tall for its box up or down until most of its spots show. */
        fun showing(photo: IntSize, box: IntSize, spots: List<PhotoSpot>, margin: Float): PhotoPlacement =
            listOf(0.5f, 0.35f, 0.65f, 0.2f, 0.8f, 0f, 1f)
                .map { PhotoPlacement(photo, box, it) }
                .maxBy { placement -> spots.count { placement.shows(it, margin) } }
    }
}

private fun DrawScope.drawPlaced(image: ImageBitmap, placement: PhotoPlacement, filter: ColorFilter? = null, mode: BlendMode = BlendMode.SrcOver) =
    drawImage(
        image = image,
        dstOffset = placement.offset,
        dstSize = placement.size,
        colorFilter = filter,
        blendMode = mode,
        filterQuality = FilterQuality.Medium
    )

/** Nearly grey and much darker, so whatever keeps its color looks lit. */
private val UnlitFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(0.12f)
        for (row in 0..2) for (column in 0..2) this[row, column] *= 0.38f
    }
)

private const val HIGHLIGHT_DIMENSION = 224

private class Highlight(val unlit: ImageBitmap, val coverage: Float)

private fun ColorArea.toHighlight(): Highlight {
    val pixels = IntArray(strength.size) { index -> ((1f - strength[index]) * 255f).roundToInt() shl 24 }
    return Highlight(
        unlit = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap(),
        coverage = coverage
    )
}

private fun colorMapOf(photo: Bitmap): PhotoColorMap {
    val small = AtelierData.downscaleBitmap(photo, HIGHLIGHT_DIMENSION)
    val pixels = IntArray(small.width * small.height)
    small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
    return PhotoColorMap(pixels, small.width, small.height).also { if (small !== photo) small.recycle() }
}

/**
 * The palette at the top of a screen, under the photo it came from if there is one. Tapping a color
 * lights up the parts of the photo that have it.
 *
 * [baseHex] is the color that harmonies are built from, marked with a dot.
 */
@Composable
fun PaletteHero(
    palette: List<PaletteColor>,
    photo: PalettePhoto?,
    baseHex: String?,
    onSelect: (PaletteColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = rememberPhoto(photo, PhotoStore.Detail.Full)
    var litHex by rememberSaveable(photo?.id) { mutableStateOf<String?>(null) }
    val litColor = palette.firstOrNull { it.hexCode == litHex && it.spot != null }
    val ready = state as? PhotoState.Ready
    val colorMap = remember(ready) { ready?.let { lazy { colorMapOf(it.bitmap) } } }
    val highlight by produceState<Highlight?>(null, colorMap, litColor?.hexCode, palette) {
        value = if (colorMap == null || litColor == null) {
            null
        } else {
            val found = palette.filter { it.spot != null }
            withContext(Dispatchers.Default) {
                colorMap.value.area(found.map(PaletteColor::color), found.indexOf(litColor)).toHighlight()
            }
        }
    }
    val select: (PaletteColor) -> Unit = { color ->
        litHex = color.hexCode.takeIf { it != litHex }
        onSelect(color)
    }

    Column(modifier) {
        if (photo == null || state == PhotoState.Missing) {
            ColorStrip(
                palette = palette,
                baseHex = baseHex,
                onSelect = onSelect,
                modifier = Modifier.fillMaxWidth().height(132.dp).clip(AtelierShapes.card).swatchEdge(AtelierShapes.card)
            )
        } else {
            val picture = @Composable { pictureModifier: Modifier ->
                PhotoWithSpots(
                    photo = photo,
                    image = ready?.image,
                    palette = palette,
                    litHex = litColor?.hexCode,
                    highlight = highlight.takeIf { litColor != null },
                    onSelect = select,
                    onClear = { litHex = null },
                    modifier = pictureModifier
                )
            }
            val strip = @Composable { stripModifier: Modifier ->
                ColorStrip(palette = palette, baseHex = baseHex, onSelect = select, modifier = stripModifier)
            }
            val tallest = (LocalConfiguration.current.screenHeightDp * 0.46f).dp.coerceIn(220.dp, 460.dp)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val available = maxWidth
                val card = Modifier.fillMaxWidth().clip(AtelierShapes.card).swatchEdge(AtelierShapes.card)
                if (available >= 560.dp) {
                    val width = (tallest * photo.aspectRatio).coerceIn(available * 0.35f, available * 0.68f)
                    Row(card.height(tallest)) {
                        picture(Modifier.width(width).fillMaxHeight())
                        strip(Modifier.padding(start = PhotoGap).weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(card) {
                        picture(Modifier.fillMaxWidth().height((available / photo.aspectRatio).coerceIn(200.dp, tallest)))
                        strip(Modifier.padding(top = PhotoGap).fillMaxWidth().height(64.dp))
                    }
                }
            }
        }
        HeroCaption(
            palette = palette,
            hasPhoto = ready != null && palette.any { it.spot != null },
            lit = litColor,
            coverage = highlight?.coverage
        )
    }
}

private val PhotoGap = 3.dp

@Composable
private fun HeroCaption(palette: List<PaletteColor>, hasPhoto: Boolean, lit: PaletteColor?, coverage: Float?) {
    val locale = LocalConfiguration.current.locales[0]
    val stats = remember(palette) { AtelierData.paletteStats(palette) }
    val text = if (lit != null && coverage != null) {
        val percent = (coverage * 100).roundToInt()
        stringResource(
            R.string.photo_color_share,
            lit.hexCode,
            remember(lit.color) { AtelierData.guessColorName(lit.color) },
            if (percent < 1) stringResource(R.string.less_than_one_percent) else String.format(locale, "%d%%", percent)
        )
    } else {
        val summary = stringResource(
            R.string.editor_palette_summary,
            pluralStringResource(R.plurals.library_color_count, palette.size, palette.size),
            stats.warmth,
            String.format(locale, "%.0f%%", stats.avgSaturation)
        )
        if (hasPhoto) stringResource(R.string.photo_hint, summary) else summary
    }
    SectionFootnote(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun PhotoWithSpots(
    photo: PalettePhoto,
    image: ImageBitmap?,
    palette: List<PaletteColor>,
    litHex: String?,
    highlight: Highlight?,
    onSelect: (PaletteColor) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val description = stringResource(R.string.palette_photo)
    val placeholder = palette.firstOrNull()?.let { Color(it.color) } ?: Color.Transparent
    val reveal by animateFloatAsState(
        targetValue = if (image != null) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(220),
        label = "Photo reveal"
    )
    BoxWithConstraints(modifier.clipToBounds().drawBehind { drawRect(placeholder.copy(alpha = 0.35f)) }) {
        val density = LocalDensity.current
        val box = IntSize(constraints.maxWidth, constraints.maxHeight)
        val margin = with(density) { 18.dp.toPx() }
        val placement = remember(photo, box) {
            PhotoPlacement.showing(
                photo = IntSize(photo.width, photo.height),
                box = box,
                spots = palette.mapNotNull(PaletteColor::spot),
                margin = margin
            )
        }
        val latestPalette by rememberUpdatedState(palette)
        val latestOnSelect by rememberUpdatedState(onSelect)
        val latestOnClear by rememberUpdatedState(onClear)
        Box(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .pointerInput(placement) {
                    detectTapGestures { tap ->
                        val nearest = latestPalette
                            .mapNotNull { color -> color.spot?.let { color to (placement.locate(it) - tap).getDistance() } }
                            .minByOrNull { it.second }
                        if (nearest != null && nearest.second <= 32.dp.toPx()) {
                            latestOnSelect(nearest.first)
                        } else {
                            latestOnClear()
                        }
                    }
                }
                .graphicsLayer { alpha = reveal }
                .drawBehind { if (image != null) drawPlaced(image, placement) }
        )
        Crossfade(
            targetState = highlight,
            animationSpec = if (reducedMotion) snap() else tween(280),
            label = "Photo highlight"
        ) { shown ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawBehind {
                        if (shown != null && image != null) {
                            drawPlaced(image, placement, UnlitFilter)
                            drawPlaced(shown.unlit, placement, mode = BlendMode.DstIn)
                        }
                    }
            )
        }
        if (image != null) PhotoSpots(palette, placement, litHex, Modifier.fillMaxSize())
    }
}

/** A dot of each color, on the place in the photo where that color was found. */
@Composable
internal fun PhotoSpots(
    palette: List<PaletteColor>,
    placement: PhotoPlacement,
    litHex: String?,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        palette.forEachIndexed { index, color ->
            val spot = color.spot ?: return@forEachIndexed
            if (placement.shows(spot)) {
                key(color.hexCode) {
                    SpotDot(
                        color = Color(color.color),
                        at = placement.locate(spot),
                        order = index,
                        isLit = color.hexCode == litHex,
                        isDimmed = litHex != null && color.hexCode != litHex
                    )
                }
            }
        }
    }
}

private val DotSize = 22.dp

@Composable
private fun BoxScope.SpotDot(color: Color, at: Offset, order: Int, isLit: Boolean, isDimmed: Boolean) {
    val reducedMotion = LocalReducedMotion.current
    // Dots land one after the other, in the order of the palette.
    val arrival = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (arrival.value < 1f) {
            delay(120L + order * 35L)
            arrival.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 520f))
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (isLit) 1.55f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "Dot size"
    )
    val visibility by animateFloatAsState(
        targetValue = if (isDimmed) 0.45f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(220),
        label = "Dot visibility"
    )
    Box(
        Modifier
            .align(Alignment.TopStart)
            .offset {
                val half = DotSize.toPx() / 2f
                IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt())
            }
            .size(DotSize)
            .graphicsLayer {
                scaleX = scale * arrival.value
                scaleY = scaleX
                alpha = visibility * arrival.value.coerceIn(0f, 1f)
            }
            .shadow(5.dp, CircleShape)
            .background(Color.White, CircleShape)
            .padding(2.5.dp)
            .background(color, CircleShape)
            .border(0.5.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
    )
}

/** The palette side by side. The dot marks the color that harmonies are built from. */
@Composable
private fun ColorStrip(
    palette: List<PaletteColor>,
    baseHex: String?,
    onSelect: (PaletteColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    Row(modifier.selectableGroup()) {
        palette.forEach { swatch ->
            val isBase = swatch.hexCode == baseHex
            val fill by animateColorAsState(
                targetValue = Color(swatch.color),
                animationSpec = if (reducedMotion) snap() else tween(300),
                label = "Strip color"
            )
            val marker by animateFloatAsState(
                targetValue = if (isBase) 1f else 0f,
                animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 600f),
                label = "Base marker"
            )
            val description = stringResource(
                if (baseHex != null) R.string.accessibility_harmony_base else R.string.show_in_photo,
                swatch.hexCode
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { contentDescription = description }
                    .selectable(
                        selected = isBase,
                        interactionSource = null,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(swatch) }
                    )
                    .drawBehind {
                        drawRect(fill)
                        val fromBottom = minOf(20.dp.toPx(), size.height / 2f)
                        drawCircle(
                            color = Color(AtelierData.readableInk(swatch.color)),
                            radius = 5.dp.toPx() * marker.coerceAtLeast(0f),
                            center = Offset(size.width / 2f, size.height - fromBottom)
                        )
                    }
            )
        }
    }
}

/**
 * A palette in the library: its photo over its colors, or just the colors when there is no photo.
 * [stripHeight] is how much of the height the colors keep under a photo.
 */
@Composable
fun PalettePreview(
    colors: List<PaletteColor>,
    photo: PalettePhoto?,
    stripHeight: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = AtelierShapes.swatch
) {
    val state = rememberPhoto(photo, PhotoStore.Detail.Thumbnail)
    if (state == PhotoState.Missing) {
        PaletteStrip(colors, modifier, shape)
        return
    }
    val image = (state as? PhotoState.Ready)?.image
    val wasReady = remember(photo?.id) { image != null }
    val reveal by animateFloatAsState(
        targetValue = if (image != null) 1f else 0f,
        animationSpec = if (wasReady || LocalReducedMotion.current) snap() else tween(180),
        label = "Thumbnail reveal"
    )
    val placeholder = colors.firstOrNull()?.let { Color(it.color) } ?: Color.Transparent
    Column(modifier.clip(shape).swatchEdge(shape)) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .drawBehind {
                    if (reveal < 1f) drawRect(placeholder.copy(alpha = 0.35f))
                    if (image != null) {
                        val placement = PhotoPlacement(
                            IntSize(image.width, image.height),
                            IntSize(size.width.roundToInt(), size.height.roundToInt())
                        )
                        drawImage(
                            image = image,
                            dstOffset = placement.offset,
                            dstSize = placement.size,
                            alpha = reveal,
                            filterQuality = FilterQuality.Medium
                        )
                    }
                }
        )
        Row(Modifier.padding(top = 2.dp).fillMaxWidth().height(stripHeight)) {
            colors.forEach { swatch ->
                Box(Modifier.weight(1f).fillMaxHeight().drawBehind { drawRect(Color(swatch.color)) })
            }
        }
    }
}
