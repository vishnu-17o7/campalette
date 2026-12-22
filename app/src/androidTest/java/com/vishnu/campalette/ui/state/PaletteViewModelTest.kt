package com.vishnu.campalette.ui.state

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.core.graphics.createBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.color.PhotoSpot
import com.vishnu.campalette.ui.AtelierData
import com.vishnu.campalette.ui.HarmonyMode
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaletteViewModelTest {
    private val application = IsolatedApplication(ApplicationProvider.getApplicationContext())

    @After
    fun deleteStorage() = application.deleteStorage()

    @Test
    fun savingTwoSampledPalettesWithTheSameNameKeepsBoth() = withViewModel { viewModel ->
        viewModel.awaitLoaded()
        assertBothSampledPalettesAreKept(viewModel)
    }

    @Test
    fun savesMadeBeforeTheLibraryLoadsDoNotOverwriteEachOther() = withViewModel { viewModel ->
        assertBothSampledPalettesAreKept(viewModel)
    }

    private suspend fun assertBothSampledPalettesAreKept(viewModel: PaletteViewModel) {
        viewModel.startSampledPalette(listOf(red), "Sampled", "Live Camera")
        viewModel.saveWorkspace(study("Sampled", red))
        viewModel.startSampledPalette(listOf(blue), "Sampled", "Live Camera")
        viewModel.saveWorkspace(study("Sampled", blue))

        val saved = viewModel.savedWhen { it.size == 2 }
        assertEquals(listOf("Sampled (2)", "Sampled"), saved.map { it.name })
        assertEquals(listOf(listOf(blue), listOf(red)), saved.map { it.colors })
    }

    @Test
    fun savingAnEditedPaletteAgainUpdatesTheSameEntry() = withViewModel { viewModel ->
        viewModel.awaitLoaded()
        viewModel.startSampledPalette(listOf(red), "Sampled", "Live Camera")
        viewModel.saveWorkspace(study("Sampled", red))
        viewModel.addColor(blue)
        viewModel.saveWorkspace(study("Sampled", red, blue))

        val saved = viewModel.savedWhen { it.singleOrNull()?.colors?.size == 2 }
        assertEquals(listOf(red, blue), saved.single().colors)
    }

    @Test
    fun undoRestoresTheDeletionItBelongsTo() = withViewModel { viewModel ->
        val studies = listOf(study("One", red), study("Two", blue), study("Three", green))
        studies.reversed().forEach(viewModel::saveStudy)
        viewModel.savedWhen { it.size == 3 }

        val first = viewModel.deleteStudy(studies[0])
        viewModel.deleteStudy(studies[1])
        viewModel.undoDeleteStudy(first)

        val saved = viewModel.savedWhen { list -> list.any { it.name == "One" } && list.size == 2 }
        assertEquals(listOf("One", "Three"), saved.map { it.name })
    }

    @Test
    fun aFullPaletteIgnoresNewColorsAndTheLastColorStays() = withViewModel { viewModel ->
        val full = List(AtelierData.MAX_PALETTE_COLOR_COUNT) {
            AtelierData.paletteColor("Color $it", 0xFF000000.toInt() + it)
        }
        viewModel.startSampledPalette(full, "Full", "Live Camera")
        assertFalse(viewModel.addColor(red))
        assertEquals(full, viewModel.workspace.value.palette)
        assertEquals(full.first().hexCode, viewModel.workspace.value.selectedHex)

        viewModel.startSampledPalette(listOf(red), "One", "Live Camera")
        assertNull(viewModel.removeColor(red, keepAtLeastOne = true))
        assertEquals(listOf(red), viewModel.workspace.value.palette)
    }

    @Test
    fun undoPutsEachRemovedColorBackInPlace() = withViewModel { viewModel ->
        viewModel.startSampledPalette(listOf(red, green, blue), "Three", "Live Camera")
        val first = requireNotNull(viewModel.removeColor(red))
        val second = requireNotNull(viewModel.removeColor(green))
        assertEquals(listOf(blue), viewModel.workspace.value.palette)

        viewModel.undoRemoveColor(second)
        viewModel.undoRemoveColor(first)
        assertEquals(listOf(red, green, blue), viewModel.workspace.value.palette)
    }

    @Test
    fun undoNeverPutsAColorIntoAnotherPalette() = withViewModel { viewModel ->
        viewModel.startSampledPalette(listOf(red, green), "First", "Live Camera")
        val deletion = requireNotNull(viewModel.removeColor(red))

        viewModel.startSampledPalette(listOf(blue), "Second", "Live Camera")
        viewModel.undoRemoveColor(deletion)

        assertEquals(listOf(blue), viewModel.workspace.value.palette)
    }

    @Test
    fun originalBringsBackTheColorsFromBeforeTheFirstHarmony() = withViewModel { viewModel ->
        viewModel.startSampledPalette(listOf(red, green, blue), "Three", "Live Camera")
        viewModel.applyHarmony(HarmonyMode.Tonal, listOf(red), "Harmony Study")
        viewModel.applyHarmony(HarmonyMode.Analogous, listOf(red, blue), "Harmony Study")
        viewModel.setPaletteName("Renamed")
        assertEquals(HarmonyMode.Analogous, viewModel.workspace.value.harmonyMode)

        viewModel.clearHarmony()

        val workspace = viewModel.workspace.value
        assertEquals(listOf(red, green, blue), workspace.palette)
        assertEquals("Live Camera", workspace.source)
        assertEquals("Renamed", workspace.name)
        assertNull(workspace.harmonyMode)
        assertNull(workspace.beforeHarmony)
    }

    @Test
    fun theOriginalColorsSurviveProcessDeath() = runBlocking {
        val state = SavedStateHandle()
        withContext(Dispatchers.Main) {
            val before = PaletteViewModel(application, state)
            before.startSampledPalette(listOf(red, green, blue), "Three", "Live Camera")
            before.applyHarmony(HarmonyMode.Tonal, listOf(red), "Harmony Study")
            // The workspace is written a moment after the last change.
            withTimeout(5_000) {
                while (state.get<String>("palette_before_harmony") == null) delay(20)
            }

            val after = PaletteViewModel(application, state)
            assertEquals(HarmonyMode.Tonal, after.workspace.value.harmonyMode)
            after.clearHarmony()
            assertEquals(listOf(red, green, blue), after.workspace.value.palette)
        }
    }

    @Test
    fun aSavedPaletteKeepsItsPhotoAndDeletingItDeletesThePhoto() = withViewModel { viewModel ->
        viewModel.awaitLoaded()
        val photo = viewModel.photos.hold(createBitmap(40, 30))
        val spotted = red.copy(spot = PhotoSpot(0.25f, 0.75f))
        viewModel.startSampledPalette(listOf(spotted, blue), "Wall", "Live Camera", photo)
        val study = study("Wall", spotted, blue).copy(photo = photo)
        viewModel.saveWorkspace(study)
        viewModel.clearWorkspace()
        // Another photo comes along, so this one is no longer in use by the camera screen.
        viewModel.photos.hold(createBitmap(10, 10))
        awaitUntil { photoFiles() == listOf("${photo.id}.jpg") }
        assertEquals(study, viewModel.savedWhen { it.size == 1 }.single())

        val undone = viewModel.deleteStudy(study)
        viewModel.undoDeleteStudy(undone)
        viewModel.finishDeletion(undone)
        delay(300)
        assertEquals(listOf("${photo.id}.jpg"), photoFiles())

        viewModel.finishDeletion(viewModel.deleteStudy(study))
        awaitUntil { photoFiles().isEmpty() }
    }

    @Test
    fun aPhotoStaysWhileItsDeletionCanBeUndone() = withViewModel { viewModel ->
        viewModel.awaitLoaded()
        val photos = List(2) { viewModel.photos.hold(createBitmap(40, 30)).also { photo -> viewModel.photos.persist(photo) } }
        val studies = photos.mapIndexed { index, photo -> study("Photo $index", red).copy(photo = photo) }
        studies.forEach(viewModel::saveStudy)
        viewModel.savedWhen { it.size == 2 }
        viewModel.photos.hold(createBitmap(10, 10))

        val first = viewModel.deleteStudy(studies[0])
        viewModel.finishDeletion(viewModel.deleteStudy(studies[1]))
        awaitUntil { photoFiles().size == 1 }
        assertEquals(listOf("${photos[0].id}.jpg"), photoFiles())

        viewModel.undoDeleteStudy(first)
        assertEquals(photos[0], viewModel.savedWhen { it.size == 1 }.single().photo)
    }

    @Test
    fun undoingARemovedColorBringsBackItsPlaceInThePhoto() = withViewModel { viewModel ->
        val spotted = red.copy(spot = PhotoSpot(0.5f, 0.5f))
        viewModel.startSampledPalette(listOf(spotted, blue), "Two", "Live Camera")
        viewModel.undoRemoveColor(requireNotNull(viewModel.removeColor(red)))
        assertEquals(listOf(spotted, blue), viewModel.workspace.value.palette)
    }

    @Test
    fun anInterruptedEditIsKeptInTheHistoryOnce() = withViewModel { viewModel ->
        viewModel.awaitLoaded()
        viewModel.startSampledPalette(listOf(red, blue), "Edited", "Live Camera")
        viewModel.keepWorkspace("Now")
        viewModel.keepWorkspace("Now")
        val history = withTimeout(5_000) { viewModel.library.first { it.historyPalettes.isNotEmpty() } }.historyPalettes
        assertEquals(listOf("Edited"), history.map { it.name })
    }

    @Test
    fun searchUnderstandsColorWordsNamesAndHexValues() = withViewModel { viewModel ->
        listOf(study("Sunset", red), study("Meadow", green), study("Harbor", blue)).forEach(viewModel::saveStudy)
        viewModel.savedWhen { it.size == 3 }
        mapOf(
            "blue" to "Harbor", "red" to "Sunset", "  Green " to "Meadow", "harb" to "Harbor",
            "#30A0" to "Meadow", "3050c0" to "Harbor",
            AtelierData.guessColorName(blue.color) to "Harbor"
        ).forEach { (query, name) ->
            viewModel.setSearchQuery(query)
            val found = withTimeout(5_000) { viewModel.library.first { it.searchQuery == query } }.palettes
            assertEquals(query, listOf(name), found.map { it.name })
        }
    }

    private fun photoFiles(): List<String> =
        File(application.filesDir, "photos").list().orEmpty().toList()

    private suspend fun awaitUntil(condition: () -> Boolean) = withTimeout(5_000) {
        while (!condition()) delay(20)
    }

    private val red = AtelierData.paletteColor("Red", 0xFFC03020.toInt())
    private val green = AtelierData.paletteColor("Green", 0xFF30A050.toInt())
    private val blue = AtelierData.paletteColor("Blue", 0xFF3050C0.toInt())

    private fun study(name: String, vararg colors: PaletteColor) =
        PaletteStudy(name = name, colors = colors.toList(), source = "Live Camera")

    private suspend fun PaletteViewModel.awaitLoaded() {
        savedWhen { true }
    }

    private suspend fun PaletteViewModel.savedWhen(
        condition: (List<PaletteStudy>) -> Boolean
    ): List<PaletteStudy> = withTimeout(5_000) {
        library.first { it.isLoaded && condition(it.savedPalettes) }.savedPalettes
    }

    private fun withViewModel(block: suspend (PaletteViewModel) -> Unit) = runBlocking {
        withContext(Dispatchers.Main) { block(PaletteViewModel(application, SavedStateHandle())) }
    }

    /** Keeps the test away from the palettes stored by an installed copy of the app. */
    private class IsolatedApplication(base: Context) : Application() {
        private val storageName = "palette_view_model_test_${System.nanoTime()}"

        init {
            attachBaseContext(base)
        }

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences(storageName, mode)

        override fun getFilesDir(): File = File(baseContext.cacheDir, storageName).apply { mkdirs() }

        fun deleteStorage() {
            deleteSharedPreferences(storageName)
            filesDir.deleteRecursively()
        }
    }
}
