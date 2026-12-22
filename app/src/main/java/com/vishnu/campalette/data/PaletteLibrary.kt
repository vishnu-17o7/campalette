package com.vishnu.campalette.data

import com.vishnu.campalette.PaletteStudy

/** Content identity for a library entry. Names alone are not unique, so never match on them. */
internal fun PaletteStudy.libraryIdentity(): String = buildString {
    append(name)
    append('|')
    append(source)
    colors.forEach { append('|').append(it.hexCode) }
}

internal data class SaveResult(
    val saved: List<PaletteStudy>,
    val study: PaletteStudy
)

/**
 * Puts [study] at the top of the saved list.
 *
 * It replaces an entry only when that entry is the one being edited ([editingIdentity]) under an
 * unchanged name, or when it is already saved with identical content. Any other entry that happens
 * to share the name is left alone, and the new study gets a numbered name instead.
 */
internal fun List<PaletteStudy>.withSaved(
    study: PaletteStudy,
    editingIdentity: String?
): SaveResult {
    val identity = study.libraryIdentity()
    val others = filterNot { existing ->
        val existingIdentity = existing.libraryIdentity()
        existingIdentity == identity ||
            (existingIdentity == editingIdentity && existing.name == study.name)
    }
    val named = study.copy(name = uniqueName(study.name, others.mapTo(mutableSetOf()) { it.name }))
    return SaveResult(saved = listOf(named) + others, study = named)
}

private val numberedSuffix = Regex(""" \(\d+\)$""")

internal fun uniqueName(name: String, taken: Set<String>): String {
    if (name !in taken) return name
    val base = name.replace(numberedSuffix, "")
    return generateSequence(2) { it + 1 }
        .map { "$base ($it)" }
        .first { it !in taken }
}

/** Everything needed to put one deleted library entry back exactly where it was. */
data class StudyDeletion(
    val identity: String,
    val saved: IndexedValue<PaletteStudy>?,
    val history: IndexedValue<PaletteStudy>?
)

internal fun PaletteLibrarySnapshot.deletionOf(study: PaletteStudy): StudyDeletion {
    val identity = study.libraryIdentity()
    return StudyDeletion(
        identity = identity,
        saved = saved.withIndex().firstOrNull { it.value.libraryIdentity() == identity },
        history = history.withIndex().firstOrNull { it.value.libraryIdentity() == identity }
    )
}

internal fun PaletteLibrarySnapshot.without(deletion: StudyDeletion): PaletteLibrarySnapshot = copy(
    saved = saved.filterNot { it.libraryIdentity() == deletion.identity },
    history = history.filterNot { it.libraryIdentity() == deletion.identity }
)

internal fun PaletteLibrarySnapshot.restoring(deletion: StudyDeletion): PaletteLibrarySnapshot = copy(
    saved = saved.restoring(deletion.saved, deletion.identity),
    history = history.restoring(deletion.history, deletion.identity)
)

/**
 * Fills the gaps that damage left in a stored list with entries from the last [backup].
 *
 * Intact entries always win. The backup is as old as the last save, so when there is damage its
 * order is used, with anything it does not know about first.
 */
internal fun List<StoredStudy>.repairedFrom(backup: List<PaletteStudy>): List<PaletteStudy> {
    val intact = filter { it.isIntact }.mapNotNull { it.study }
    if (intact.size == size) return intact
    val backedUp = backup.mapTo(mutableSetOf()) { it.libraryIdentity() }
    val moments = backup.mapTo(mutableSetOf()) { it.name to it.capturedAt }
    // What is left of a damaged entry is still better than nothing, unless the backup has all of it.
    val remains = mapNotNull { entry ->
        entry.study?.takeIf { study ->
            if (entry.isIntact) study.libraryIdentity() !in backedUp else (study.name to study.capturedAt) !in moments
        }
    }
    return remains + backup
}

private fun List<PaletteStudy>.restoring(
    entry: IndexedValue<PaletteStudy>?,
    identity: String
): List<PaletteStudy> {
    if (entry == null || any { it.libraryIdentity() == identity }) return this
    return toMutableList().apply { add(entry.index.coerceIn(0, size), entry.value) }
}
