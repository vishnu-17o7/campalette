package com.vishnu.campalette.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.color.ColorWords
import com.vishnu.campalette.data.CampaletteRepository
import com.vishnu.campalette.data.LibraryCondition
import com.vishnu.campalette.data.LoadedLibrary
import com.vishnu.campalette.data.PaletteLibrarySnapshot
import com.vishnu.campalette.data.PalettePhoto
import com.vishnu.campalette.data.PhotoStore
import com.vishnu.campalette.data.StudyDeletion
import com.vishnu.campalette.data.StudyJson
import com.vishnu.campalette.data.deletionOf
import com.vishnu.campalette.data.libraryIdentity
import com.vishnu.campalette.data.restoring
import com.vishnu.campalette.data.uniqueName
import com.vishnu.campalette.data.withSaved
import com.vishnu.campalette.data.without
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.HarmonyMode
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PaletteWorkspaceState(
    /** Changes whenever the palette is replaced as a whole, not when it is edited. */
    val paletteId: Int = 0,
    val palette: List<PaletteColor> = emptyList(),
    val name: String = "",
    val source: String = "",
    val photo: PalettePhoto? = null,
    val selectedHex: String? = null,
    /** The harmony currently applied, or null while the palette shows its own colors. */
    val harmonyMode: HarmonyMode? = null,
    /** What to go back to when the user leaves the harmony again. Set only while one is applied. */
    val beforeHarmony: PaletteStudy? = null,
    val latestCapturedStudy: PaletteStudy? = null,
    /** Identity of the saved entry this workspace edits, or null when it was never saved. */
    val savedIdentity: String? = null
)

/** Something about the stored library that the user should hear about. */
enum class LibraryNotice { Repaired, Incomplete, SaveFailed, PhotoFailed }

data class ColorDeletion(
    val color: PaletteColor,
    val index: Int,
    val paletteId: Int
)

data class PaletteLibraryUiState(
    val palettes: List<PaletteStudy> = emptyList(),
    val savedPalettes: List<PaletteStudy> = emptyList(),
    val historyPalettes: List<PaletteStudy> = emptyList(),
    val savedIdentities: Set<String> = emptySet(),
    val savedColorHexes: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedFilter: String = "all",
    val isGridView: Boolean = false,
    val isLoaded: Boolean = false
)

private data class LibraryStorageState(
    val saved: List<PaletteStudy> = emptyList(),
    val history: List<PaletteStudy> = emptyList(),
    val isLoaded: Boolean = false
) {
    fun snapshot() = PaletteLibrarySnapshot(saved, history)

    fun with(snapshot: PaletteLibrarySnapshot) =
        copy(saved = snapshot.saved, history = snapshot.history)
}

private data class LibraryControlsState(
    val searchQuery: String = "",
    val selectedFilter: String = "all",
    val isGridView: Boolean = false
)

class PaletteViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = CampaletteRepository(application)
    val photos = PhotoStore(File(application.filesDir, "photos"))
    private val libraryReady = CompletableDeferred<Unit>()
    private val persistenceMutex = Mutex()
    private var workspacePersistJob: Job? = null

    /** False when the library could not be read at all, so saving would replace what is there. */
    private var canStore = true

    /** Deletions that can still be undone. Their photos have to stay until then. */
    private val undoable = mutableSetOf<StudyDeletion>()

    private val _notices = Channel<LibraryNotice>(Channel.BUFFERED)
    val notices: Flow<LibraryNotice> = _notices.receiveAsFlow()

    /** Naming a color takes a while, and every search asks about all of them. */
    private val searchTerms = HashMap<Int, SearchTerms>()

    private class SearchTerms(val name: String, val words: ColorWords)

    private val _workspace = MutableStateFlow(restoreWorkspace(savedStateHandle))
    val workspace: StateFlow<PaletteWorkspaceState> = _workspace

    private val _libraryStorage = MutableStateFlow(LibraryStorageState())
    private val _libraryControls = MutableStateFlow(
        LibraryControlsState(
            searchQuery = savedStateHandle.get<String>(KEY_SEARCH).orEmpty(),
            selectedFilter = savedStateHandle.get<String>(KEY_FILTER) ?: "all",
            isGridView = savedStateHandle.get<Boolean>(KEY_GRID) ?: false
        )
    )

    val library: StateFlow<PaletteLibraryUiState> = combine(
        _libraryStorage,
        _libraryControls
    ) { storage, controls ->
        val savedIdentities = storage.saved.mapTo(mutableSetOf(), PaletteStudy::libraryIdentity)
        val visible = (storage.saved + storage.history)
            .distinctBy(PaletteStudy::libraryIdentity)
            .filter { study -> study.matches(controls.searchQuery.trim()) }
            .filter { study ->
                when (controls.selectedFilter) {
                    "camera" -> study.source.contains("camera", ignoreCase = true) ||
                        study.source.contains("capture", ignoreCase = true)
                    "harmony" -> study.source.contains("harmony", ignoreCase = true)
                    "saved" -> study.libraryIdentity() in savedIdentities
                    else -> true
                }
            }
        PaletteLibraryUiState(
            palettes = visible,
            savedPalettes = storage.saved,
            historyPalettes = storage.history,
            savedIdentities = savedIdentities,
            savedColorHexes = storage.saved.asSequence()
                .filter { it.colors.size == 1 }
                .mapNotNull { it.colors.firstOrNull()?.hexCode }
                .toSet(),
            searchQuery = controls.searchQuery,
            selectedFilter = controls.selectedFilter,
            isGridView = controls.isGridView,
            isLoaded = storage.isLoaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PaletteLibraryUiState()
    )

    init {
        viewModelScope.launch {
            val loaded = try {
                repository.loadLibrary()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                canStore = false
                LoadedLibrary(PaletteLibrarySnapshot(emptyList(), emptyList()), LibraryCondition.Incomplete)
            }
            _libraryStorage.value = LibraryStorageState(
                saved = loaded.snapshot.saved,
                history = loaded.snapshot.history,
                isLoaded = true
            )
            libraryReady.complete(Unit)
            when (loaded.condition) {
                LibraryCondition.Healthy -> deleteUnusedPhotos()
                LibraryCondition.Repaired -> _notices.send(LibraryNotice.Repaired)
                LibraryCondition.Incomplete -> _notices.send(LibraryNotice.Incomplete)
            }
        }
    }

    fun replaceWorkspace(
        palette: List<PaletteColor>,
        name: String,
        source: String,
        latestCapturedStudy: PaletteStudy,
        photo: PalettePhoto? = latestCapturedStudy.photo
    ) {
        val savedIdentity = latestCapturedStudy.libraryIdentity().takeIf { identity ->
            _libraryStorage.value.saved.any { it.libraryIdentity() == identity }
        }
        updateWorkspace {
            it.copy(
                paletteId = it.paletteId + 1,
                palette = palette.uniqueColors(),
                name = name,
                source = source,
                photo = photo,
                selectedHex = palette.firstOrNull()?.hexCode,
                harmonyMode = null,
                beforeHarmony = null,
                latestCapturedStudy = latestCapturedStudy,
                savedIdentity = savedIdentity
            )
        }
    }

    fun clearWorkspace() {
        updateWorkspace { PaletteWorkspaceState(paletteId = it.paletteId + 1) }
    }

    /**
     * Starts a new palette from a sampled color. It is never treated as an edit of the palette it
     * replaces, so saving it cannot overwrite an entry the user already saved.
     */
    fun startSampledPalette(
        colors: List<PaletteColor>,
        name: String,
        source: String,
        photo: PalettePhoto? = null
    ) {
        val cleaned = colors.uniqueColors()
        updateWorkspace {
            it.copy(
                paletteId = it.paletteId + 1,
                palette = cleaned,
                name = name,
                source = source,
                photo = photo,
                selectedHex = cleaned.firstOrNull()?.hexCode,
                harmonyMode = null,
                beforeHarmony = null,
                savedIdentity = null
            )
        }
    }

    fun setPaletteName(name: String) = updateWorkspace { it.copy(name = name) }

    fun selectEditorColor(hex: String?) = updateWorkspace { it.copy(selectedHex = hex) }

    fun applyHarmony(mode: HarmonyMode, palette: List<PaletteColor>, source: String) {
        val cleaned = palette.uniqueColors()
        updateWorkspace {
            it.copy(
                paletteId = it.paletteId + 1,
                palette = cleaned,
                source = source,
                selectedHex = cleaned.firstOrNull()?.hexCode,
                harmonyMode = mode,
                beforeHarmony = it.beforeHarmony ?: PaletteStudy(it.name, it.palette, source = it.source, photo = it.photo)
            )
        }
    }

    /** Brings back the colors from before the first harmony. The name keeps any later edit. */
    fun clearHarmony() {
        updateWorkspace { current ->
            val original = current.beforeHarmony ?: return@updateWorkspace current
            current.copy(
                paletteId = current.paletteId + 1,
                palette = original.colors,
                source = original.source,
                selectedHex = current.selectedHex
                    ?.takeIf { hex -> original.colors.any { it.hexCode == hex } }
                    ?: original.colors.firstOrNull()?.hexCode,
                harmonyMode = null,
                beforeHarmony = null
            )
        }
    }

    /** Returns false when the palette is full. A color that is already there is only selected. */
    fun addColor(color: PaletteColor): Boolean {
        val palette = _workspace.value.palette
        val isNew = palette.none { it.hexCode == color.hexCode }
        if (isNew && palette.size >= AtelierData.MAX_PALETTE_COLOR_COUNT) return false
        updateWorkspace {
            it.copy(
                palette = if (isNew) it.palette + color else it.palette,
                selectedHex = color.hexCode
            )
        }
        return true
    }

    /** Returns the deletion so the caller can undo exactly this one, or null if nothing changed. */
    fun removeColor(color: PaletteColor, keepAtLeastOne: Boolean = false): ColorDeletion? {
        val current = _workspace.value
        val index = current.palette.indexOfFirst { it.hexCode == color.hexCode }
        if (index < 0) return null
        // The palette's own copy knows where in the photo the color was found.
        val removed = current.palette[index]
        val remaining = current.palette.filterNot { it.hexCode == color.hexCode }
        if (keepAtLeastOne && remaining.isEmpty()) return null
        updateWorkspace {
            it.copy(
                palette = remaining,
                selectedHex = it.selectedHex
                    ?.takeIf { selected -> remaining.any { color -> color.hexCode == selected } }
                    ?: remaining.firstOrNull()?.hexCode
            )
        }
        return ColorDeletion(removed, index, current.paletteId)
    }

    /** Does nothing once another palette has taken the place of the one the color came from. */
    fun undoRemoveColor(deletion: ColorDeletion) {
        updateWorkspace { current ->
            if (
                current.paletteId != deletion.paletteId ||
                current.palette.any { it.hexCode == deletion.color.hexCode }
            ) {
                current
            } else {
                val restored = current.palette.toMutableList()
                restored.add(deletion.index.coerceIn(0, restored.size), deletion.color)
                current.copy(
                    palette = restored.take(AtelierData.MAX_PALETTE_COLOR_COUNT),
                    selectedHex = deletion.color.hexCode
                )
            }
        }
    }

    fun reorderColor(from: Int, to: Int) {
        updateWorkspace { current ->
            if (from !in current.palette.indices || to !in current.palette.indices || from == to) {
                current
            } else {
                val reordered = current.palette.toMutableList()
                val item = reordered.removeAt(from)
                reordered.add(to, item)
                current.copy(palette = reordered)
            }
        }
    }

    fun setSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH] = query
        _libraryControls.value = _libraryControls.value.copy(searchQuery = query)
    }

    fun setLibraryFilter(filter: String) {
        savedStateHandle[KEY_FILTER] = filter
        _libraryControls.value = _libraryControls.value.copy(selectedFilter = filter)
    }

    fun toggleLibraryGrid() {
        val isGrid = !_libraryControls.value.isGridView
        savedStateHandle[KEY_GRID] = isGrid
        _libraryControls.value = _libraryControls.value.copy(isGridView = isGrid)
    }

    /** Captures are named to the minute, so two quick ones would otherwise share a name. */
    fun uniqueStudyName(name: String): String {
        val library = _libraryStorage.value
        return uniqueName(name, (library.saved + library.history).mapTo(mutableSetOf()) { it.name })
    }

    /**
     * Puts the workspace into the history unless the library already has it. Called when something
     * from outside, such as a shared photo, is about to replace a palette that is being edited.
     */
    fun keepWorkspace(name: String) {
        val current = _workspace.value
        val study = PaletteStudy(
            name = current.name.ifBlank { name },
            colors = current.palette,
            capturedAt = AtelierData.timestampLabel(),
            source = current.source,
            photo = current.photo
        )
        val identity = study.libraryIdentity()
        val library = _libraryStorage.value
        if (study.colors.isEmpty() || (library.saved + library.history).any { it.libraryIdentity() == identity }) return
        recordHistory(study.copy(name = uniqueStudyName(study.name)))
    }

    /** Makes sure the workspace's photo is still there if the app is closed while editing. */
    fun keepWorkspacePhoto() = keepPhoto(_workspace.value.photo)

    fun recordHistory(study: PaletteStudy) {
        keepPhoto(study.photo)
        mutateLibrary { current ->
            current.copy(
                history = (listOf(study) + current.history)
                    .distinctBy { "${it.capturedAt}|${it.libraryIdentity()}" }
                    .take(MAX_HISTORY_ITEMS)
            )
        }
    }

    /** Saves a library entry without touching other entries that share its name. */
    fun saveStudy(study: PaletteStudy) {
        if (study.colors.isEmpty()) return
        keepPhoto(study.photo)
        val cleaned = study.copy(colors = study.colors.uniqueColors())
        val identity = cleaned.libraryIdentity()
        mutateLibrary { current ->
            val result = current.saved.withSaved(cleaned, editingIdentity = null)
            current.copy(
                saved = result.saved,
                // Keep the history copy in step so the library does not list the palette twice.
                history = current.history.map { entry ->
                    if (entry.libraryIdentity() == identity) entry.copy(name = result.study.name) else entry
                }
            )
        }
    }

    /**
     * Saves the workspace as [study]. Saving again updates the same entry; if the name already
     * belongs to a different palette, the workspace takes the numbered name it was saved under.
     */
    fun saveWorkspace(study: PaletteStudy) {
        if (study.colors.isEmpty()) return
        keepPhoto(study.photo)
        val cleaned = study.copy(colors = study.colors.uniqueColors())
        // The save waits for the library to load, and the workspace may move on in the meantime.
        val origin = _workspace.value
        mutateLibrary { current ->
            val result = current.saved.withSaved(cleaned, origin.savedIdentity)
            updateWorkspace {
                if (it != origin) {
                    it
                } else {
                    it.copy(
                        name = result.study.name,
                        source = result.study.source,
                        savedIdentity = result.study.libraryIdentity()
                    )
                }
            }
            current.copy(saved = result.saved)
        }
    }

    fun saveSingleColor(study: PaletteStudy) {
        val color = study.colors.singleOrNull() ?: return
        mutateLibrary { current ->
            current.copy(
                saved = listOf(study) + current.saved.filterNot {
                    it.colors.size == 1 && it.colors.firstOrNull()?.hexCode == color.hexCode
                }
            )
        }
    }

    /** Returns the deletion so the caller can undo exactly this one. */
    fun deleteStudy(study: PaletteStudy): StudyDeletion {
        val deletion = _libraryStorage.value.snapshot().deletionOf(study)
        undoable += deletion
        mutateLibrary { it.with(it.snapshot().without(deletion)) }
        return deletion
    }

    fun undoDeleteStudy(deletion: StudyDeletion) {
        mutateLibrary { it.with(it.snapshot().restoring(deletion)) }
        undoable -= deletion
    }

    /** Ends the chance to undo [deletion], and deletes its photo with it. */
    fun finishDeletion(deletion: StudyDeletion) {
        undoable -= deletion
        viewModelScope.launch { deleteUnusedPhotos() }
    }

    private suspend fun deleteUnusedPhotos() {
        libraryReady.await()
        if (!canStore) return
        photos.deleteUnused {
            val library = _libraryStorage.value
            val workspace = _workspace.value
            val deleted = undoable.flatMap { listOfNotNull(it.saved?.value, it.history?.value) }
            (library.saved + library.history + deleted)
                .mapNotNullTo(mutableSetOf()) { it.photo?.id }
                .apply {
                    workspace.photo?.let { add(it.id) }
                    workspace.beforeHarmony?.photo?.let { add(it.id) }
                    workspace.latestCapturedStudy?.photo?.let { add(it.id) }
                }
        }
    }

    private fun keepPhoto(photo: PalettePhoto?) {
        if (photo == null) return
        viewModelScope.launch {
            if (!photos.persist(photo)) _notices.send(LibraryNotice.PhotoFailed)
        }
    }

    private fun PaletteStudy.matches(query: String): Boolean {
        if (query.isEmpty() || name.contains(query, ignoreCase = true)) return true
        val terms = colors.map { color ->
            searchTerms.getOrPut(color.color) {
                SearchTerms(AtelierData.guessColorName(color.color), ColorWords(color.color))
            }
        }
        val hex = query.removePrefix("#")
        return colors.any { hex.isNotEmpty() && it.hexCode.contains(hex, ignoreCase = true) } ||
            terms.any { it.name.contains(query, ignoreCase = true) } ||
            ColorWords.match(query, terms.map(SearchTerms::words))
    }

    private fun updateWorkspace(transform: (PaletteWorkspaceState) -> PaletteWorkspaceState) {
        val next = transform(_workspace.value)
        _workspace.value = next
        persistWorkspace(next)
    }

    private fun persistWorkspace(next: PaletteWorkspaceState) {
        workspacePersistJob?.cancel()
        workspacePersistJob = viewModelScope.launch {
            delay(WORKSPACE_PERSIST_DEBOUNCE_MS)
            val workspaceJson: String
            val latestJson: String?
            val beforeHarmonyJson: String?
            withContext(Dispatchers.Default) {
                workspaceJson = StudyJson.encode(
                    listOf(PaletteStudy(next.name, next.palette, source = next.source, photo = next.photo))
                )
                latestJson = next.latestCapturedStudy?.let { StudyJson.encode(listOf(it)) }
                beforeHarmonyJson = next.beforeHarmony?.let { StudyJson.encode(listOf(it)) }
            }
            savedStateHandle[KEY_WORKSPACE] = workspaceJson
            savedStateHandle[KEY_SELECTED_HEX] = next.selectedHex
            savedStateHandle[KEY_HARMONY] = next.harmonyMode?.name
            savedStateHandle[KEY_BEFORE_HARMONY] = beforeHarmonyJson
            savedStateHandle[KEY_LATEST_STUDY] = latestJson
            savedStateHandle[KEY_SAVED_IDENTITY] = next.savedIdentity
        }
    }

    private fun mutateLibrary(transform: (LibraryStorageState) -> LibraryStorageState) {
        viewModelScope.launch {
            libraryReady.await()
            val next = transform(_libraryStorage.value).copy(isLoaded = true)
            _libraryStorage.value = next
            // Closing the app must not cut a save short.
            val isStored = canStore && withContext(NonCancellable) {
                persistenceMutex.withLock { repository.saveLibrary(next.snapshot()) }
            }
            if (!isStored) _notices.send(LibraryNotice.SaveFailed)
        }
    }

    private companion object {
        const val MAX_HISTORY_ITEMS = 100
        const val KEY_WORKSPACE = "palette_workspace"
        const val KEY_SELECTED_HEX = "palette_selected_hex"
        const val KEY_HARMONY = "palette_harmony"
        const val KEY_BEFORE_HARMONY = "palette_before_harmony"
        const val KEY_LATEST_STUDY = "palette_latest_study"
        const val KEY_SAVED_IDENTITY = "palette_saved_identity"
        const val KEY_SEARCH = "library_search"
        const val KEY_FILTER = "library_filter"
        const val KEY_GRID = "library_grid"
        const val WORKSPACE_PERSIST_DEBOUNCE_MS = 64L

        fun restoreWorkspace(handle: SavedStateHandle): PaletteWorkspaceState {
            fun storedStudy(key: String): PaletteStudy? =
                handle.get<String>(key)?.let(StudyJson::decode)?.firstOrNull()

            val study = storedStudy(KEY_WORKSPACE)
            val beforeHarmony = storedStudy(KEY_BEFORE_HARMONY)
            val mode = handle.get<String>(KEY_HARMONY)
                ?.let { stored -> HarmonyMode.entries.firstOrNull { it.name == stored } }
                ?.takeIf { beforeHarmony != null }
            return PaletteWorkspaceState(
                palette = study?.colors.orEmpty(),
                name = study?.name.orEmpty(),
                source = study?.source.orEmpty(),
                photo = study?.photo,
                selectedHex = handle[KEY_SELECTED_HEX],
                harmonyMode = mode,
                beforeHarmony = beforeHarmony.takeIf { mode != null },
                latestCapturedStudy = storedStudy(KEY_LATEST_STUDY),
                savedIdentity = handle[KEY_SAVED_IDENTITY]
            )
        }
    }
}

private fun List<PaletteColor>.uniqueColors(): List<PaletteColor> =
    distinctBy(PaletteColor::color).take(AtelierData.MAX_PALETTE_COLOR_COUNT)
