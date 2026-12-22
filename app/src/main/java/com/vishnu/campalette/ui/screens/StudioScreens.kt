package com.vishnu.campalette.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.R
import com.vishnu.campalette.data.ThemeMode
import com.vishnu.campalette.data.libraryIdentity
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.DiscreteTickGate
import com.vishnu.campalette.ui.HarmonyMode
import com.vishnu.campalette.ui.PaletteSizeSliderMath
import com.vishnu.campalette.ui.components.AdaptiveLayout
import com.vishnu.campalette.ui.components.AppScreen
import com.vishnu.campalette.ui.components.AppleSearchField
import com.vishnu.campalette.ui.components.AtelierSpacing
import com.vishnu.campalette.ui.components.AtelierTextField
import com.vishnu.campalette.ui.components.AtelierToggle
import com.vishnu.campalette.ui.components.CappedFontScale
import com.vishnu.campalette.ui.components.Chevron
import com.vishnu.campalette.ui.components.CollapsedTitleBar
import com.vishnu.campalette.ui.components.GroupCard
import com.vishnu.campalette.ui.components.GroupDivider
import com.vishnu.campalette.ui.components.GroupRow
import com.vishnu.campalette.ui.components.PaletteGridCard
import com.vishnu.campalette.ui.components.PaletteStrip
import com.vishnu.campalette.ui.components.PrimaryButton
import com.vishnu.campalette.ui.components.SecondaryButton
import com.vishnu.campalette.ui.components.SectionFootnote
import com.vishnu.campalette.ui.components.SectionHeader
import com.vishnu.campalette.ui.components.SegmentedControl
import com.vishnu.campalette.ui.components.SurfaceCard
import com.vishnu.campalette.ui.components.SwipeToDelete
import com.vishnu.campalette.ui.components.ValueLabel
import com.vishnu.campalette.ui.components.dockClearance
import com.vishnu.campalette.ui.components.dockEdgeFade
import com.vishnu.campalette.ui.components.rememberPressScale
import com.vishnu.campalette.ui.components.rememberRowHighlight
import com.vishnu.campalette.ui.components.swatchEdge
import com.vishnu.campalette.ui.theme.AtelierShapes
import com.vishnu.campalette.ui.theme.AtelierTheme
import com.vishnu.campalette.ui.theme.CampaletteTheme
import com.vishnu.campalette.ui.theme.ExpressiveEffectsSpring
import com.vishnu.campalette.ui.theme.LocalReducedMotion
import com.vishnu.campalette.ui.theme.tabular
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * State Holders
 */
data class LibraryState(
    val palettes: List<PaletteStudy>,
    val searchQuery: String,
    val selectedFilter: String,
    val selectedSort: String,
    val isGridView: Boolean,
    val savedIdentities: Set<String>
)

data class EditorState(
    val palette: List<PaletteColor>,
    val name: String,
    val source: String,
    /** Null while the palette shows its own colors. */
    val harmonyMode: HarmonyMode?,
    val selectedHex: String? = null
)

/** True once a large title has scrolled under the status bar and its compact version should show. */
@Composable
private fun rememberTitleCollapsed(listState: LazyListState): State<Boolean> {
    val threshold = with(LocalDensity.current) { 52.dp.toPx() }
    return remember(listState, threshold) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > threshold
        }
    }
}

@Composable
private fun groupedRowShape(index: Int, lastIndex: Int): Shape {
    val top = if (index == 0) AtelierShapes.CardRadius else 0.dp
    val bottom = if (index == lastIndex) AtelierShapes.CardRadius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * Palette Library Screen
 */
@Composable
fun PaletteLibraryScreen(
    state: LibraryState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleGrid: () -> Unit,
    onPaletteSelect: (PaletteStudy) -> Unit,
    onDeletePalette: (PaletteStudy) -> Unit,
    onSavePalette: (PaletteStudy) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIdentity by remember { mutableStateOf<String?>(null) }
    // Resolve against the current list so a deleted palette also leaves the detail pane.
    val selectedPalette = state.palettes.firstOrNull { it.libraryIdentity() == selectedIdentity }
    val gridRows = remember(state.palettes) { state.palettes.chunked(2) }
    val listState = rememberLazyListState()
    val titleCollapsed by rememberTitleCollapsed(listState)
    val animatesItems = !LocalReducedMotion.current

    AdaptiveLayout(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { isTablet ->
        val onOpen: (PaletteStudy) -> Unit = { study ->
            if (isTablet) selectedIdentity = study.libraryIdentity() else onPaletteSelect(study)
        }
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .then(if (isTablet) Modifier.widthIn(min = 320.dp, max = 420.dp) else Modifier.weight(1f))
                    .fillMaxHeight()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().dockEdgeFade(),
                    contentPadding = PaddingValues(
                        start = AtelierSpacing.Screen,
                        end = AtelierSpacing.Screen,
                        bottom = dockClearance()
                    )
                ) {
                    item(key = "title") {
                        LargeTitle(text = stringResource(R.string.library_title)) {
                            PressIconButton(onClick = onToggleGrid) {
                                Icon(
                                    imageVector = if (state.isGridView) Icons.AutoMirrored.Rounded.List else Icons.Rounded.GridView,
                                    contentDescription = stringResource(R.string.library_toggle_view),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    item(key = "controls") {
                        AppleSearchField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = stringResource(R.string.library_search_placeholder)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SegmentedControl(
                            options = listOf(
                                "all" to stringResource(R.string.library_filter_all),
                                "camera" to stringResource(R.string.library_filter_camera),
                                "harmony" to stringResource(R.string.library_filter_harmony),
                                "saved" to stringResource(R.string.library_filter_saved)
                            ),
                            selectedKey = state.selectedFilter,
                            onSelected = onFilterChange
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    if (state.palettes.isEmpty()) {
                        item(key = "empty") {
                            LibraryEmptyState(
                                isSearching = state.searchQuery.isNotBlank(),
                                isFiltered = state.selectedFilter != "all",
                                onShowAll = { onFilterChange("all") },
                                onCapture = { onNavigate(AppScreen.Live) },
                                modifier = Modifier.fillParentMaxHeight(0.56f)
                            )
                        }
                    } else if (state.isGridView) {
                        itemsIndexed(
                            items = gridRows,
                            key = { _, rowItems -> rowItems.first().stableUiKey() }
                        ) { _, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (animatesItems) Modifier.animateItem() else Modifier)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { study ->
                                    key(study.stableUiKey()) {
                                        LibraryGridCell(
                                            study = study,
                                            isSaved = study.libraryIdentity() in state.savedIdentities,
                                            onClick = { onOpen(study) },
                                            onDelete = { onDeletePalette(study) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = state.palettes,
                            key = { _, study -> study.stableUiKey() }
                        ) { index, study ->
                            LibraryRow(
                                study = study,
                                isSaved = study.libraryIdentity() in state.savedIdentities,
                                showDivider = index != state.palettes.lastIndex,
                                onClick = { onOpen(study) },
                                onSave = { onSavePalette(study) },
                                onDelete = { onDeletePalette(study) },
                                modifier = Modifier
                                    .then(if (animatesItems) Modifier.animateItem() else Modifier)
                                    .clip(groupedRowShape(index, state.palettes.lastIndex))
                            )
                        }
                    }
                }
                CollapsedTitleBar(
                    title = stringResource(R.string.library_title),
                    visible = titleCollapsed,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Detail Pane (Tablet only)
            if (isTablet) {
                Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(AtelierTheme.colors.separator))
                Box(
                    modifier = Modifier.weight(1.2f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    selectedPalette?.let { selected ->
                        PaletteLibraryDetailPane(
                            study = selected,
                            onEdit = { onPaletteSelect(selected) },
                            isSaved = selected.libraryIdentity() in state.savedIdentities,
                            onSave = { onSavePalette(selected) }
                        )
                    } ?: Text(
                        text = stringResource(R.string.library_select_palette),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun PaletteStudy.stableUiKey(): String = buildString {
    append(capturedAt)
    append('|')
    append(source)
    append('|')
    append(name)
    colors.forEach { append('|').append(it.hexCode) }
}

@Composable
private fun LargeTitle(text: String, actions: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 12.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        actions()
    }
}

@Composable
private fun PressIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    IconButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun PaletteStudy.displayName(): String =
    name.ifEmpty { stringResource(R.string.library_unnamed_palette) }

@Composable
private fun PaletteStudy.colorCount(): String =
    pluralStringResource(R.plurals.library_color_count, colors.size, colors.size)

@Composable
private fun Modifier.deleteAction(name: String, onDelete: () -> Unit): Modifier {
    val label = stringResource(R.string.accessibility_delete_palette, name)
    return semantics {
        customActions = listOf(
            CustomAccessibilityAction(label) {
                onDelete()
                true
            }
        )
    }
}

@Composable
private fun LibraryGridCell(
    study: PaletteStudy,
    isSaved: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = study.displayName()
    SwipeToDelete(onDelete = onDelete, modifier = modifier.clip(AtelierShapes.card)) {
        PaletteGridCard(
            title = name,
            subtitle = study.colorCount(),
            swatches = study.colors,
            onClick = onClick,
            isSaved = isSaved,
            modifier = Modifier.deleteAction(name, onDelete)
        )
    }
}

@Composable
private fun LibraryRow(
    study: PaletteStudy,
    isSaved: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = study.displayName()
    val swatchDescription = stringResource(
        R.string.accessibility_palette_colors,
        study.colors.joinToString(separator = ", ") { it.hexCode }
    )
    val saveDescription = stringResource(
        if (isSaved) R.string.accessibility_save_palette_again else R.string.accessibility_save_palette,
        name
    )
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    SwipeToDelete(onDelete = onDelete, modifier = modifier) {
        Column(Modifier.background(AtelierTheme.colors.card)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .deleteAction(name, onDelete)
                    .drawBehind { drawRect(highlight.value) }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                    .heightIn(min = 80.dp)
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaletteStrip(
                    colors = study.colors,
                    modifier = Modifier
                        .size(width = 96.dp, height = 60.dp)
                        .semantics { contentDescription = swatchDescription }
                )
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${study.colorCount()} · ${study.source}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PressIconButton(onClick = onSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = saveDescription,
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (showDivider) GroupDivider(startIndent = 122.dp)
        }
    }
}

@Composable
private fun LibraryEmptyState(
    isSearching: Boolean,
    isFiltered: Boolean,
    onShowAll: () -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    when {
        isSearching -> EmptyStudioState(
            title = stringResource(R.string.library_empty_search),
            body = stringResource(R.string.library_empty_search_body),
            modifier = modifier
        )
        isFiltered -> EmptyStudioState(
            title = stringResource(R.string.library_empty_filter),
            body = stringResource(R.string.library_empty_filter_body),
            modifier = modifier
        ) {
            SecondaryButton(text = stringResource(R.string.library_show_all), onClick = onShowAll)
        }
        else -> EmptyStudioState(
            title = stringResource(R.string.library_empty_title),
            body = stringResource(R.string.library_empty_body),
            modifier = modifier
        ) {
            PrimaryButton(text = stringResource(R.string.library_capture_action), onClick = onCapture)
        }
    }
}

@Composable
private fun PaletteLibraryDetailPane(
    study: PaletteStudy,
    onEdit: () -> Unit,
    isSaved: Boolean,
    onSave: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val stats = remember(study.colors) { AtelierData.paletteStats(study.colors) }
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 32.dp, vertical = 24.dp)
            .padding(bottom = dockClearance(extraAboveIsland = 0.dp)),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        PaletteStrip(
            colors = study.colors,
            shape = AtelierShapes.card,
            modifier = Modifier.fillMaxWidth().height(200.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = study.displayName(),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.library_captured_via, study.source),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SurfaceCard {
            Row(modifier = Modifier.fillMaxWidth()) {
                ValueLabel(stringResource(R.string.label_colors), "${study.colors.size}", Modifier.weight(1f))
                ValueLabel(stringResource(R.string.label_warmth), stats.warmth, Modifier.weight(1f))
                ValueLabel(
                    stringResource(R.string.label_contrast),
                    String.format(locale, "%.1f:1", stats.contrastRatio),
                    Modifier.weight(1f)
                )
            }
        }
        GroupCard {
            study.colors.forEachIndexed { index, color ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorRowContent(color)
                }
                if (index != study.colors.lastIndex) GroupDivider(startIndent = 70.dp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                text = stringResource(if (isSaved) R.string.library_filter_saved else R.string.save_palette),
                onClick = onSave,
                modifier = Modifier.weight(1f),
                icon = {
                    Icon(
                        if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            PrimaryButton(
                text = stringResource(R.string.library_edit_palette),
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                icon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(20.dp)) }
            )
        }
    }
}

/** Swatch, hex, and name. Shared by the editor's list and the tablet detail pane. */
@Composable
private fun RowScope.ColorRowContent(color: PaletteColor) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(Color(color.color), AtelierShapes.swatch)
            .swatchEdge(AtelierShapes.swatch)
    )
    Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
        Text(
            text = color.hexCode,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = remember(color.color) { AtelierData.guessColorName(color.color) },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Palette Editor Screen
 */
@Composable
fun PaletteEditorScreen(
    state: EditorState,
    onNameChange: (String) -> Unit,
    onHarmonyModeChange: (HarmonyMode?) -> Unit,
    onSelectColor: (PaletteColor) -> Unit,
    onInspectColor: (PaletteColor) -> Unit,
    onDeleteColor: (PaletteColor) -> Unit,
    onReorder: (from: Int, to: Int) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier,
    onReorderStart: () -> Unit = {},
    onReorderDrop: () -> Unit = {}
) {
    if (state.palette.isEmpty()) {
        EmptyStudioState(
            title = stringResource(R.string.editor_empty_title),
            body = stringResource(R.string.editor_empty_body),
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        ) {
            PrimaryButton(
                text = stringResource(R.string.editor_open_camera),
                onClick = { onNavigate(AppScreen.Live) }
            )
            SecondaryButton(
                text = stringResource(R.string.editor_browse_library),
                onClick = { onNavigate(AppScreen.History) }
            )
        }
        return
    }

    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState, state.palette, onReorder, onReorderDrop)
    val reducedMotion = LocalReducedMotion.current
    val baseColor = state.palette.firstOrNull { it.hexCode == state.selectedHex } ?: state.palette.first()
    val navigationBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CappedFontScale(1.3f) {
            EditorTopBar(
                isScrolled = listState.canScrollBackward,
                onBack = onBack,
                onShare = onShare,
                onSave = onSave
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).widthIn(max = 720.dp).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AtelierSpacing.Screen,
                end = AtelierSpacing.Screen,
                top = 8.dp,
                bottom = 32.dp + navigationBottomPadding
            )
        ) {
            item(key = "strip") {
                BaseColorStrip(
                    palette = state.palette,
                    base = baseColor,
                    onSelect = onSelectColor
                )
                PaletteSummary(state.palette)
                Spacer(Modifier.height(AtelierSpacing.BetweenSections))
            }
            item(key = "name") {
                SectionHeader(stringResource(R.string.editor_palette_name))
                AtelierTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.editor_palette_name),
                    placeholder = stringResource(R.string.editor_palette_name_hint)
                )
                Spacer(Modifier.height(AtelierSpacing.BetweenSections))
            }
            item(key = "harmony") {
                SectionHeader(stringResource(R.string.editor_harmony))
                SegmentedControl(
                    options = listOf(
                        ORIGINAL_KEY to stringResource(R.string.harmony_original_short),
                        HarmonyMode.Analogous.name to stringResource(R.string.harmony_analogous_short),
                        HarmonyMode.Complementary.name to stringResource(R.string.harmony_complement_short),
                        HarmonyMode.Tonal.name to stringResource(R.string.harmony_tonal_short)
                    ),
                    selectedKey = state.harmonyMode?.name ?: ORIGINAL_KEY,
                    onSelected = { key ->
                        onHarmonyModeChange(HarmonyMode.entries.firstOrNull { it.name == key })
                    },
                    itemRole = Role.RadioButton
                )
                SectionFootnote(stringResource(R.string.editor_harmony_footnote, baseColor.hexCode))
                Spacer(Modifier.height(AtelierSpacing.BetweenSections))
            }
            item(key = "colors") {
                SectionHeader(stringResource(R.string.label_colors))
            }
            itemsIndexed(items = state.palette, key = { _, color -> color.hexCode }) { index, color ->
                val isDragging = reorder.draggedHex == color.hexCode
                val lift by animateFloatAsState(
                    targetValue = if (reorder.isHeld(color.hexCode)) 1f else 0f,
                    animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
                    label = "Row lift"
                )
                val shape = if (isDragging) {
                    AtelierShapes.card
                } else {
                    groupedRowShape(index, state.palette.lastIndex)
                }
                Box(
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .then(if (isDragging || reducedMotion) Modifier else Modifier.animateItem())
                        .graphicsLayer {
                            translationY = if (isDragging) reorder.offset else 0f
                            scaleX = 1f + 0.02f * lift
                            scaleY = scaleX
                            shadowElevation = 16.dp.toPx() * lift
                            this.shape = shape
                            clip = true
                        }
                ) {
                    EditorColorRow(
                        color = color,
                        canDelete = state.palette.size > 1,
                        canMoveUp = index > 0,
                        canMoveDown = index < state.palette.lastIndex,
                        showDivider = index != state.palette.lastIndex && !isDragging,
                        onInspect = { onInspectColor(color) },
                        onUseAsBase = { onSelectColor(color) },
                        onDelete = { onDeleteColor(color) },
                        onMove = { step -> onReorder(index, index + step) },
                        modifier = Modifier.pointerInput(color.hexCode) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    onReorderStart()
                                    reorder.start(color.hexCode)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    reorder.drag(amount.y)
                                },
                                onDragEnd = reorder::release,
                                onDragCancel = reorder::release
                            )
                        }
                    )
                }
            }
            item(key = "colors_footnote") {
                SectionFootnote(stringResource(R.string.editor_colors_footnote))
            }
        }
    }
}

private const val ORIGINAL_KEY = "original"

@Composable
private fun EditorTopBar(
    isScrolled: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    val separator = AtelierTheme.colors.separator
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (isScrolled) {
                    val line = 0.5.dp.toPx()
                    drawRect(separator, Offset(0f, size.height - line), Size(size.width, line))
                }
            }
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        PressIconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_to_app),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = stringResource(R.string.editor_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PressIconButton(onClick = onShare) {
                Icon(
                    Icons.Rounded.IosShare,
                    contentDescription = stringResource(R.string.editor_share),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(AtelierShapes.control)
                    .clickable(role = Role.Button, onClick = onSave)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.editor_save),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/** The whole palette at a glance. The dot marks the color that harmonies are built from. */
@Composable
private fun BaseColorStrip(
    palette: List<PaletteColor>,
    base: PaletteColor,
    onSelect: (PaletteColor) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(AtelierShapes.card)
            .swatchEdge(AtelierShapes.card)
            .selectableGroup()
    ) {
        palette.forEach { swatch ->
            val isBase = swatch.hexCode == base.hexCode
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
            val description = stringResource(R.string.accessibility_harmony_base, swatch.hexCode)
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
                        drawCircle(
                            color = Color(AtelierData.readableInk(swatch.color)),
                            radius = 5.dp.toPx() * marker.coerceAtLeast(0f),
                            center = Offset(size.width / 2f, size.height - 20.dp.toPx())
                        )
                    }
            )
        }
    }
}

@Composable
private fun PaletteSummary(palette: List<PaletteColor>) {
    val locale = LocalConfiguration.current.locales[0]
    val stats = remember(palette) { AtelierData.paletteStats(palette) }
    SectionFootnote(
        stringResource(
            R.string.editor_palette_summary,
            pluralStringResource(R.plurals.library_color_count, palette.size, palette.size),
            stats.warmth,
            String.format(locale, "%.0f%%", stats.avgSaturation)
        )
    )
}

@Composable
private fun EditorColorRow(
    color: PaletteColor,
    canDelete: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    showDivider: Boolean,
    onInspect: () -> Unit,
    onUseAsBase: () -> Unit,
    onDelete: () -> Unit,
    onMove: (step: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val inspectLabel = stringResource(R.string.inspect_color, color.hexCode)
    val baseLabel = stringResource(R.string.accessibility_harmony_base, color.hexCode)
    val deleteLabel = stringResource(R.string.accessibility_delete_color, color.hexCode)
    val moveUpLabel = stringResource(R.string.accessibility_move_color_up, color.hexCode)
    val moveDownLabel = stringResource(R.string.accessibility_move_color_down, color.hexCode)
    val actions = buildList {
        fun action(label: String, run: () -> Unit) = add(CustomAccessibilityAction(label) { run(); true })
        action(baseLabel, onUseAsBase)
        // A palette keeps at least one color, so the last row cannot be deleted.
        if (canDelete) action(deleteLabel, onDelete)
        if (canMoveUp) action(moveUpLabel) { onMove(-1) }
        if (canMoveDown) action(moveDownLabel) { onMove(1) }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    SwipeToDelete(onDelete = onDelete, enabled = canDelete, modifier = modifier) {
        Column(Modifier.background(AtelierTheme.colors.card)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { customActions = actions }
                    .drawBehind { drawRect(highlight.value) }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = inspectLabel,
                        onClick = onInspect
                    )
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorRowContent(color)
                Chevron()
            }
            if (showDivider) GroupDivider(startIndent = 70.dp)
        }
    }
}

/** Tracks one row being dragged through the editor's list, including scrolling at the edges. */
@Stable
private class ReorderState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val edge: Float
) {
    var palette: List<PaletteColor> = emptyList()
    var reducedMotion = false
    var onReorder: (Int, Int) -> Unit = { _, _ -> }
    var onDrop: () -> Unit = {}

    /** The row that floats above the list. It stays set while it settles into place. */
    var draggedHex by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set
    private var held by mutableStateOf(false)
    private var settling: Job? = null

    fun isHeld(hex: String) = held && draggedHex == hex

    fun start(hex: String) {
        settling?.cancel()
        offset = 0f
        draggedHex = hex
        held = true
        scope.launch {
            while (held) {
                withFrameNanos { }
                scrollAtEdges()
            }
        }
    }

    fun drag(amount: Float) {
        offset += amount
        swapIfNeeded()
    }

    fun release() {
        if (!held) return
        held = false
        onDrop()
        settling = scope.launch {
            if (!reducedMotion) {
                animate(offset, 0f, animationSpec = spring(dampingRatio = 1f, stiffness = 500f)) { value, _ ->
                    offset = value
                }
            }
            offset = 0f
            draggedHex = null
        }
    }

    private fun draggedItem() =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggedHex }

    private fun swapIfNeeded() {
        val height = draggedItem()?.size?.toFloat() ?: return
        val from = palette.indexOfFirst { it.hexCode == draggedHex }
        if (from < 0 || height <= 0f) return
        val to = (from + (offset / height).roundToInt()).coerceIn(0, palette.lastIndex)
        if (to == from) return
        // The list would otherwise follow the first visible row to its new place.
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        palette = palette.toMutableList().apply { add(to, removeAt(from)) }
        onReorder(from, to)
        offset -= (to - from) * height
    }

    private fun scrollAtEdges() {
        val item = draggedItem() ?: return
        val top = item.offset + offset
        val bottom = top + item.size
        val step = when {
            top < edge -> -(edge - top).coerceAtMost(edge) / 6f
            bottom > listState.layoutInfo.viewportEndOffset - edge ->
                (bottom - (listState.layoutInfo.viewportEndOffset - edge)).coerceAtMost(edge) / 6f
            else -> return
        }
        val scrolled = listState.dispatchRawDelta(step)
        if (scrolled != 0f) {
            offset += scrolled
            swapIfNeeded()
        }
    }
}

@Composable
private fun rememberReorderState(
    listState: LazyListState,
    palette: List<PaletteColor>,
    onReorder: (Int, Int) -> Unit,
    onDrop: () -> Unit
): ReorderState {
    val scope = rememberCoroutineScope()
    val edge = with(LocalDensity.current) { 56.dp.toPx() }
    val state = remember(listState, edge) { ReorderState(listState, scope, edge) }
    val reducedMotion = LocalReducedMotion.current
    SideEffect {
        state.palette = palette
        state.reducedMotion = reducedMotion
        state.onReorder = onReorder
        state.onDrop = onDrop
    }
    return state
}

/**
 * Settings Screen
 */
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    paletteTintEnabled: Boolean,
    onPaletteTintChange: (Boolean) -> Unit,
    reducedMotion: Boolean,
    onReducedMotionChange: (Boolean) -> Unit,
    paletteColorCount: Int,
    onPaletteColorCountChange: (Int) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    versionName: String,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val titleCollapsed by rememberTitleCollapsed(listState)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dockEdgeFade(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AtelierSpacing.Screen,
                end = AtelierSpacing.Screen,
                bottom = dockClearance()
            )
        ) {
            item { LargeTitle(text = stringResource(R.string.settings_title)) }

            item {
                SettingsSection(
                    title = stringResource(R.string.settings_appearance),
                    footnote = stringResource(R.string.settings_appearance_description)
                ) {
                    SegmentedControl(
                        options = listOf(
                            ThemeMode.System.storageValue to stringResource(R.string.settings_theme_system),
                            ThemeMode.Light.storageValue to stringResource(R.string.settings_theme_light),
                            ThemeMode.Dark.storageValue to stringResource(R.string.settings_theme_dark)
                        ),
                        selectedKey = themeMode.storageValue,
                        onSelected = { onThemeModeChange(ThemeMode.fromStorageValue(it)) },
                        modifier = Modifier.padding(12.dp),
                        itemRole = Role.RadioButton
                    )
                    GroupDivider()
                    SettingsToggleRow(
                        stringResource(R.string.settings_palette_accent),
                        paletteTintEnabled,
                        onPaletteTintChange
                    )
                }
            }

            item {
                SettingsSection(
                    title = stringResource(R.string.settings_capture),
                    footnote = stringResource(R.string.settings_palette_size_description)
                ) {
                    SettingsPaletteSizeSlider(
                        count = paletteColorCount,
                        onCountChange = onPaletteColorCountChange
                    )
                }
            }

            item {
                SettingsSection(
                    title = stringResource(R.string.settings_interaction),
                    footnote = stringResource(R.string.settings_interaction_description)
                ) {
                    SettingsToggleRow(
                        stringResource(R.string.settings_reduced_motion),
                        reducedMotion,
                        onReducedMotionChange
                    )
                    GroupDivider()
                    SettingsToggleRow(
                        stringResource(R.string.settings_haptics),
                        hapticsEnabled,
                        onHapticsChange
                    )
                }
            }

            item {
                SettingsSection(
                    title = stringResource(R.string.settings_section_about),
                    footnote = stringResource(R.string.settings_about_credits)
                ) {
                    GroupRow(title = stringResource(R.string.settings_version), onClick = null) {
                        Text(
                            text = versionName,
                            style = MaterialTheme.typography.bodyLarge.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GroupDivider()
                    GroupRow(
                        title = stringResource(R.string.settings_privacy_policy),
                        onClick = onOpenPrivacyPolicy
                    ) { Chevron() }
                    GroupDivider()
                    GroupRow(
                        title = stringResource(R.string.settings_terms),
                        onClick = onOpenTerms
                    ) { Chevron() }
                }
            }
        }
        CollapsedTitleBar(
            title = stringResource(R.string.settings_title),
            visible = titleCollapsed,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    footnote: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.padding(top = 8.dp, bottom = AtelierSpacing.BetweenSections - 8.dp)) {
        SectionHeader(title)
        GroupCard(content = content)
        SectionFootnote(footnote)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val highlight = rememberRowHighlight(interactionSource)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(highlight.value) }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = AtelierSpacing.CardInset, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        AtelierToggle(
            checked = checked,
            label = title,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsPaletteSizeSlider(
    count: Int,
    onCountChange: (Int) -> Unit
) {
    val min = AtelierData.MIN_PALETTE_COLOR_COUNT
    val max = AtelierData.MAX_PALETTE_COLOR_COUNT
    val range = (max - min).toFloat()
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    var rawValue by remember { mutableFloatStateOf(count.toFloat()) }
    val latestCount = rememberUpdatedState(count)
    val latestOnCountChange = rememberUpdatedState(onCountChange)
    val tickGate = remember { DiscreteTickGate(count) }
    SideEffect {
        if (!dragging && tickGate.last != count) {
            tickGate.reset(count)
        }
    }
    val displayCount = if (dragging) {
        rawValue.roundToInt().coerceIn(min, max)
    } else {
        count
    }
    val targetFraction = ((if (dragging) rawValue else count.toFloat()) - min) / range
    val thumbFraction = animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = if (dragging || reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Palette size thumb"
    )
    val thumbScale = animateFloatAsState(
        targetValue = if (!reducedMotion && dragging) 1.08f else 1f,
        animationSpec = if (reducedMotion) snap() else ExpressiveEffectsSpring,
        label = "Palette size press"
    )
    val valueLabel = stringResource(R.string.settings_palette_size_value, displayCount)
    val trackFill = MaterialTheme.colorScheme.primary
    val trackRest = AtelierTheme.colors.controlFill

    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_palette_size),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyLarge.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                }
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    contentDescription = valueLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = (displayCount - min).toFloat(),
                        range = 0f..range,
                        steps = max - min - 1
                    )
                    setProgress { value ->
                        val next = PaletteSizeSliderMath.tick(min + value * range, min, max)
                        tickGate.offer(next)?.let { latestOnCountChange.value(it) }
                        true
                    }
                }
                .pointerInput(min, max) {
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val thumbRadius = with(density) { 14.dp.toPx() }
                    fun emitTick(raw: Float) {
                        tickGate.offerRaw(raw, min, max)?.let { latestOnCountChange.value(it) }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        dragging = true
                        val startCount = latestCount.value
                        tickGate.reset(startCount)
                        val thumbX = PaletteSizeSliderMath.thumbCenterX(
                            startCount, min, max, width, thumbRadius
                        )
                        val grabbingThumb = PaletteSizeSliderMath.isThumbGrab(
                            down.position.x, thumbX, thumbRadius
                        )
                        val grabOffsetX = if (grabbingThumb) down.position.x - thumbX else 0f
                        rawValue = if (grabbingThumb) {
                            startCount.toFloat()
                        } else {
                            PaletteSizeSliderMath.rawFromX(
                                down.position.x, width, thumbRadius, min, max
                            )
                        }
                        if (!grabbingThumb) emitTick(rawValue)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val moved = change.positionChanged()
                            change.consume()
                            if (!moved) continue
                            rawValue = PaletteSizeSliderMath.rawFromX(
                                change.position.x - grabOffsetX,
                                width,
                                thumbRadius,
                                min,
                                max
                            )
                            emitTick(rawValue)
                        }
                        dragging = false
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val thumbRadiusPx = with(density) { 14.dp.toPx() }
            val inner = (constraints.maxWidth.toFloat() - thumbRadiusPx * 2f).coerceAtLeast(1f)
            Canvas(Modifier.fillMaxSize()) {
                val trackHeight = 6.dp.toPx()
                val trackTop = center.y - trackHeight / 2f
                val rounding = CornerRadius(trackHeight / 2f)
                val thumbX = thumbRadiusPx + thumbFraction.value * inner
                drawRoundRect(trackRest, Offset(0f, trackTop), Size(size.width, trackHeight), rounding)
                drawRoundRect(trackFill, Offset(0f, trackTop), Size(thumbX, trackHeight), rounding)
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset((thumbFraction.value * inner).roundToInt(), 0) }
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = thumbScale.value
                        scaleY = thumbScale.value
                    }
                    .shadow(6.dp, CircleShape, clip = false)
                    .background(Color.White, CircleShape)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = min.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = max.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Empty States & Overlays
 */
@Composable
private fun EmptyStudioState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SwatchFan(size = 52.dp)
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp)
        )
        if (actions != null) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = actions
            )
        }
    }
}

private val FanColors = listOf(Color(0xFF2B78F0), Color(0xFF2FB9A3), Color(0xFFF2B33D), Color(0xFFEB6A50))

/** Four color chips fanned out like a paint deck. Shown where there is no palette to show yet. */
@Composable
private fun SwatchFan(size: Dp) {
    Canvas(Modifier.size(width = size * 2.1f, height = size * 1.5f)) {
        val chip = Size(size.toPx() * 0.72f, size.toPx() * 1.2f)
        val pivot = Offset(center.x, this.size.height * 1.05f)
        val corner = CornerRadius(chip.width * 0.24f)
        val topLeft = Offset(center.x - chip.width / 2f, this.size.height * 0.08f)
        FanColors.forEachIndexed { index, color ->
            rotate(degrees = (index - 1.5f) * 19f, pivot = pivot) {
                drawRoundRect(color, topLeft, chip, corner)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = topLeft,
                    size = chip,
                    cornerRadius = corner,
                    style = Stroke(1.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun OnboardingPermissionScreen(
    onRequestPermission: () -> Unit,
    onImportGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 480
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 28.dp)
                .padding(top = 12.dp, bottom = dockClearance(extraAboveIsland = 12.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))
            SwatchFan(size = if (compactHeight) 40.dp else 84.dp)
            Spacer(modifier = Modifier.height(if (compactHeight) 12.dp else 36.dp))
            Text(
                text = stringResource(R.string.permission_title),
                style = if (compactHeight) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.displayLarge
                },
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.permission_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp)
            )
            Spacer(modifier = Modifier.weight(1f).heightIn(min = 20.dp))
            if (compactHeight) {
                Row(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.permission_import_gallery),
                        onClick = onImportGallery,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = stringResource(R.string.permission_allow_camera),
                        onClick = onRequestPermission,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                PrimaryButton(
                    text = stringResource(R.string.permission_allow_camera),
                    onClick = onRequestPermission,
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryButton(
                    text = stringResource(R.string.permission_import_gallery),
                    onClick = onImportGallery,
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Preview(name = "Library tablet", showBackground = true, widthDp = 840, heightDp = 1280)
@Composable
private fun PaletteLibraryScreenTabletPreview() {
    PaletteLibraryScreenPreview()
}

@Preview(name = "Library phone", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun PaletteLibraryScreenPreview() {
    val palette = AtelierData.defaultPalette()
    CampaletteTheme {
        PaletteLibraryScreen(
            state = LibraryState(
                palettes = listOf(
                    PaletteStudy("Forest Walk", palette, source = "Live camera"),
                    PaletteStudy("Desert Dawn", palette.reversed(), source = "Saved")
                ),
                searchQuery = "",
                selectedFilter = "all",
                selectedSort = "Recent",
                isGridView = false,
                savedIdentities = emptySet()
            ),
            onSearchChange = {},
            onFilterChange = {},
            onToggleGrid = {},
            onPaletteSelect = {},
            onDeletePalette = {},
            onSavePalette = {},
            onNavigate = {}
        )
    }
}

@Preview(name = "Editor phone", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun PaletteEditorScreenPreview() {
    CampaletteTheme {
        PaletteEditorScreen(
            state = EditorState(AtelierData.defaultPalette(), "Morning Atelier", "Live camera", null, AtelierData.defaultPalette().first().hexCode),
            onNameChange = {},
            onHarmonyModeChange = {},
            onSelectColor = {},
            onInspectColor = {},
            onDeleteColor = {},
            onReorder = { _, _ -> },
            onSave = {},
            onShare = {},
            onBack = {},
            onNavigate = {}
        )
    }
}

@Preview(name = "Settings dark", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun SettingsScreenPreview() {
    CampaletteTheme(darkTheme = true) {
        SettingsScreen(
            themeMode = ThemeMode.Dark,
            onThemeModeChange = {},
            paletteTintEnabled = true,
            onPaletteTintChange = {},
            reducedMotion = false,
            onReducedMotionChange = {},
            paletteColorCount = AtelierData.DEFAULT_PALETTE_COLOR_COUNT,
            onPaletteColorCountChange = {},
            hapticsEnabled = true,
            onHapticsChange = {},
            versionName = "1.0.0",
            onOpenPrivacyPolicy = {},
            onOpenTerms = {}
        )
    }
}
