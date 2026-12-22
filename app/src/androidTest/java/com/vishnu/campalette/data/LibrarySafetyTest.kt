package com.vishnu.campalette.data

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.color.PhotoSpot
import com.vishnu.campalette.ui.AtelierData
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibrarySafetyTest {
    private val context = IsolatedContext(ApplicationProvider.getApplicationContext())
    private val preferences = context.getSharedPreferences("campalette", Context.MODE_PRIVATE)
    private val vaultFiles get() = File(context.filesDir, "library")
    private val studies = List(5) { index ->
        PaletteStudy(
            name = "Study \"$index\" {[,",
            colors = List(3) {
                AtelierData.paletteColor("Color $it", 0xFF204060.toInt() + index * 100 + it)
                    .copy(spot = PhotoSpot(0.1f * it, 0.2f))
            },
            capturedAt = "22 Dec, 18:0$index",
            source = "Live Camera",
            photo = PalettePhoto("00000000-0000-0000-0000-00000000000$index", 1200, 1600)
        )
    }
    private val library = PaletteLibrarySnapshot(saved = studies.take(2), history = studies)

    @After
    fun cleanUp() = context.deleteStorage()

    @Test
    fun oneDamagedEntryNeverTakesTheOthersAlong() {
        val stored = JSONArray(StudyJson.encode(studies))
        stored.put(1, "garbage")
        stored.getJSONObject(3).remove("cl")
        assertEquals(listOf(studies[0], studies[2], studies[4]), StudyJson.decode(stored.toString()))
    }

    @Test
    fun textThatWasCutShortKeepsEverythingBeforeTheCut() {
        val json = StudyJson.encode(studies)
        assertEquals(studies.take(4), StudyJson.decode(json.dropLast(40)))
        assertEquals(studies.drop(1), StudyJson.decode(json.replaceFirst("\"n\":", "\"n\"")))
        assertFalse(StudyJson.read(json.dropLast(40)).all { it.isIntact })
    }

    @Test
    fun aColorSurvivesAsLongAsOneOfItsThreeFormsDoes() {
        fun read(color: String) = StudyJson.read("""[{"n":"One","cl":[$color]}]""").single()
        val teal = 0xFF2A6864.toInt()
        listOf(
            """{"nm":"Teal","h":$teal}""", """{"nm":"Teal","hx":"#2A6864"}""",
            """{"nm":"Teal","h":"?","hx":"","r":42,"g":104,"b":100}"""
        ).forEach { assertEquals(it, AtelierData.paletteColor("Teal", teal), read(it).study?.colors?.single()) }
        assertNull(read("""{"nm":"Teal","hx":"teal"}""").study)
    }

    @Test
    fun aDamagedLibraryIsRepairedFromTheBackup() = runBlocking {
        assertTrue(CampaletteRepository(context).saveLibrary(library))
        val damaged = JSONArray(StudyJson.encode(studies)).put(2, 7).toString()
        preferences.edit().putString("history_json", damaged).commit()

        assertEquals(LoadedLibrary(library, LibraryCondition.Repaired), CampaletteRepository(context).loadLibrary())
        // The repair is stored, and the damaged text is kept as well.
        assertEquals(LoadedLibrary(library, LibraryCondition.Healthy), CampaletteRepository(context).loadLibrary())
        assertTrue(LibraryVault(vaultFiles).damagedCopies().single().readText().contains(damaged))
    }

    @Test
    fun aLostSettingsFileDoesNotEmptyTheLibrary() = runBlocking {
        CampaletteRepository(context).saveLibrary(library)
        preferences.edit().clear().commit()
        assertEquals(LoadedLibrary(library, LibraryCondition.Repaired), CampaletteRepository(context).loadLibrary())
    }

    @Test
    fun deletingEverythingIsNotMistakenForDamage() = runBlocking {
        val empty = PaletteLibrarySnapshot(emptyList(), emptyList())
        assertEquals(LoadedLibrary(empty, LibraryCondition.Healthy), CampaletteRepository(context).loadLibrary())
        CampaletteRepository(context).saveLibrary(library)
        CampaletteRepository(context).saveLibrary(empty)
        assertEquals(LoadedLibrary(empty, LibraryCondition.Healthy), CampaletteRepository(context).loadLibrary())
    }

    @Test
    fun withoutABackupTheRestIsKeptAndTheDamageIsReported() = runBlocking {
        val damaged = JSONArray(StudyJson.encode(studies)).put(0, "x").toString()
        preferences.edit().putString("saved_json", "not-json").putString("history_json", damaged).commit()

        val loaded = CampaletteRepository(context).loadLibrary()
        assertEquals(LibraryCondition.Incomplete, loaded.condition)
        assertEquals(PaletteLibrarySnapshot(emptyList(), studies.drop(1)), loaded.snapshot)
        assertTrue(LibraryVault(vaultFiles).damagedCopies().single().readText().startsWith("not-json"))
    }

    @Test
    fun aBrokenBackupFallsBackToTheOlderOne() = runBlocking {
        val repository = CampaletteRepository(context)
        repository.saveLibrary(library)
        repository.saveLibrary(library.copy(saved = studies))
        File(vaultFiles, "backup.json").writeText("{\"saved\":")
        preferences.edit().clear().commit()
        assertEquals(library, CampaletteRepository(context).loadLibrary().snapshot)
    }

    @Test
    fun nothingIsOverwrittenUntilADamagedLibraryHasACopy() = runBlocking {
        preferences.edit().putString("saved_json", "not-json").putString("history_json", "[]").commit()
        // A file where the folder should be makes every write to it fail.
        assertTrue(vaultFiles.createNewFile())
        val repository = CampaletteRepository(context)
        repository.loadLibrary()
        assertFalse(repository.saveLibrary(library))
        assertEquals("not-json", preferences.getString("saved_json", null))

        assertTrue(vaultFiles.delete())
        assertTrue(repository.saveLibrary(library))
    }

    @Test
    fun photosAreStoredOnceAndReadBack() = runBlocking {
        val folder = File(context.filesDir, "photos")
        val store = PhotoStore(folder)
        val photo = store.hold(createBitmap(1600, 1200).apply { eraseColor(Color.rgb(40, 100, 160)) })
        assertTrue(List(4) { async { store.persist(photo) } }.awaitAll().all { it })
        assertEquals(listOf("${photo.id}.jpg"), folder.list()?.toList())

        val reopened = PhotoStore(folder)
        assertNull(reopened.cached(photo, PhotoStore.Detail.Full))
        val full = requireNotNull(reopened.load(photo, PhotoStore.Detail.Full))
        assertEquals(1600 to 1200, full.width to full.height)
        assertEquals(400 to 300, reopened.load(photo, PhotoStore.Detail.Thumbnail)?.let { it.width to it.height })
        assertNotNull(reopened.cached(photo, PhotoStore.Detail.Thumbnail))
    }

    @Test
    fun cleaningUpOnlyRemovesPhotosNobodyUses() = runBlocking {
        val folder = File(context.filesDir, "photos")
        val store = PhotoStore(folder)
        val (used, unused, newest) = List(3) { store.hold(small()).also { photo -> store.persist(photo) } }
        File(folder, "${unused.id}.jpg.draft").writeText("half a photo")
        store.deleteUnused { setOf(used.id) }
        assertEquals(setOf("${used.id}.jpg", "${newest.id}.jpg"), folder.list()?.toSet())
        assertNull(store.load(unused, PhotoStore.Detail.Full))
    }

    @Test
    fun aPhotoThatCannotBeWrittenSaysSo() = runBlocking {
        val blocked = File(context.filesDir, "photos").apply { createNewFile() }
        val store = PhotoStore(blocked)
        assertFalse(store.persist(store.hold(small())))
    }

    @Test
    fun onlyIdsMadeHereBecomeFileNames() {
        listOf("../../shared_prefs/campalette", "", "a/b", "00000000-0000-0000-0000-00000000000/").forEach {
            assertFalse(it, PhotoStore.isValidId(it))
        }
    }

    private fun small(): Bitmap = createBitmap(20, 20)

    /** Keeps the test away from the palettes stored by an installed copy of the app. */
    private class IsolatedContext(base: Context) : ContextWrapper(base) {
        private val storageName = "library_safety_test_${System.nanoTime()}"

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences(storageName, mode)

        override fun getFilesDir(): File = File(baseContext.cacheDir, storageName).apply { mkdirs() }

        fun deleteStorage() {
            filesDir.deleteRecursively()
            deleteSharedPreferences(storageName)
        }
    }
}
