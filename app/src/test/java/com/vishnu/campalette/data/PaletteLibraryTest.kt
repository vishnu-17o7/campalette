package com.vishnu.campalette.data

import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.PaletteStudy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaletteLibraryTest {
    @Test
    fun savingADifferentPaletteWithTheSameNameKeepsBoth() {
        val first = study("Capture 22 Dec, 14:05", "#112233")
        val second = study("Capture 22 Dec, 14:05", "#445566")

        val result = listOf(first).withSaved(second, editingIdentity = null)

        assertEquals("Capture 22 Dec, 14:05 (2)", result.study.name)
        assertEquals(listOf(result.study, first), result.saved)
    }

    @Test
    fun savingAnEditedPaletteUpdatesItsOwnEntryOnly() {
        val original = study("Forest", "#112233")
        val sameName = study("Forest", "#AABBCC")
        val edited = study("Forest", "#112233", "#778899")

        val result = listOf(original).withSaved(edited, original.libraryIdentity())
        assertEquals(listOf(edited), result.saved)

        val withNeighbour = listOf(original, sameName).withSaved(edited, original.libraryIdentity())
        assertEquals(listOf(edited.copy(name = "Forest (2)"), sameName), withNeighbour.saved)
    }

    @Test
    fun renamingThenSavingKeepsTheOriginalEntry() {
        val original = study("Forest", "#112233")
        val renamed = original.copy(name = "Pine")

        assertEquals(
            listOf(renamed, original),
            listOf(original).withSaved(renamed, original.libraryIdentity()).saved
        )
    }

    @Test
    fun savingIdenticalContentAgainDoesNotDuplicateIt() {
        val entry = study("Forest", "#112233")

        assertEquals(listOf(entry), listOf(entry).withSaved(entry, editingIdentity = null).saved)
    }

    @Test
    fun uniqueNameSkipsNumbersAlreadyTaken() {
        assertEquals("Forest", uniqueName("Forest", emptySet()))
        assertEquals("Forest (3)", uniqueName("Forest", setOf("Forest", "Forest (2)")))
        assertEquals("Forest (3)", uniqueName("Forest (2)", setOf("Forest", "Forest (2)")))
    }

    @Test
    fun eachDeletionRestoresItsOwnEntryInPlace() {
        val a = study("A", "#111111")
        val b = study("B", "#222222")
        val c = study("C", "#333333")
        val library = PaletteLibrarySnapshot(saved = listOf(a, b, c), history = listOf(b, a))

        val deletionA = library.deletionOf(a)
        val withoutA = library.without(deletionA)
        val deletionB = withoutA.deletionOf(b)
        val withoutBoth = withoutA.without(deletionB)
        assertEquals(PaletteLibrarySnapshot(listOf(c), emptyList()), withoutBoth)

        val restoredA = withoutBoth.restoring(deletionA)
        assertEquals(PaletteLibrarySnapshot(listOf(a, c), listOf(a)), restoredA)
        assertEquals(restoredA, restoredA.restoring(deletionA))
        assertEquals(library, withoutA.restoring(deletionA))
    }

    @Test
    fun deletionRemembersOnlyTheListsThatHeldTheEntry() {
        val saved = study("Saved", "#111111")
        val deletion = PaletteLibrarySnapshot(listOf(saved), emptyList()).deletionOf(saved)

        assertEquals(0, deletion.saved?.index)
        assertNull(deletion.history)
    }

    @Test
    fun aDamagedEntryComesBackFromTheBackupAndNothingIsRepeated() {
        val studies = List(4) { study("Study $it", "#11223$it") }
        val stored = studies.mapIndexed { index, study ->
            if (index == 1) StoredStudy(null, isIntact = false) else StoredStudy(study, isIntact = true)
        }
        assertEquals(studies, stored.repairedFrom(studies))
        // Saved after the backup was made, so only the main copy knows about it.
        val newest = study("Newest", "#ABCDEF")
        assertEquals(listOf(newest) + studies, (listOf(StoredStudy(newest, true)) + stored).repairedFrom(studies))
    }

    @Test
    fun withoutDamageTheBackupIsIgnored() {
        val stored = listOf(StoredStudy(study("Kept", "#112233"), isIntact = true))
        assertEquals(listOf(study("Kept", "#112233")), stored.repairedFrom(listOf(study("Deleted", "#445566"))))
        assertEquals(emptyList<PaletteStudy>(), emptyList<StoredStudy>().repairedFrom(listOf(study("Deleted", "#445566"))))
    }

    @Test
    fun aHalfReadableEntryIsKeptOnlyWhenTheBackupLacksIt() {
        val whole = study("Forest", "#112233", "#445566")
        val half = StoredStudy(study("Forest", "#112233"), isIntact = false)
        assertEquals(listOf(whole), listOf(half).repairedFrom(listOf(whole)))
        assertEquals(listOf(half.study), listOf(half).repairedFrom(emptyList()))
    }

    private fun study(name: String, vararg hexes: String) = PaletteStudy(
        name = name,
        colors = hexes.map { hex ->
            val rgb = hex.drop(1).toInt(16)
            PaletteColor(hex, rgb, hex, rgb shr 16 and 0xFF, rgb shr 8 and 0xFF, rgb and 0xFF)
        },
        source = "Live Camera"
    )
}
