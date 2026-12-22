package com.vishnu.campalette.data

import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import org.json.JSONException
import org.json.JSONObject

/**
 * Safety copies of the library, kept in files of their own so that whatever damages the main copy
 * leaves them alone.
 *
 * There are two backups: the library as it was last saved, and an older one that is at least a day
 * behind once the app has been used that long. Anything that could not be read is set aside too,
 * before a save can overwrite it.
 */
internal class LibraryVault(private val directory: File) {
    private val latest = File(directory, "backup.json")
    private val older = File(directory, "backup-older.json")

    fun backUp(savedJson: String, historyJson: String): Boolean {
        val text = JSONObject().put(KEY_SAVED, savedJson).put(KEY_HISTORY, historyJson).toString()
        val now = System.currentTimeMillis()
        if (latest.exists() && now - older.lastModified() > TimeUnit.DAYS.toMillis(1)) {
            read(latest)?.let { write(older, it) }
        }
        return write(latest, text)
    }

    /** The newest backup that can be read in full, or else the one with the most left in it. */
    fun restore(): PaletteLibrarySnapshot? {
        val backups = listOf(latest, older).mapNotNull { file -> read(file)?.let(::parse) }
        return backups.firstOrNull { it.isIntact }?.snapshot
            ?: backups.map { it.snapshot }.maxByOrNull { it.saved.size + it.history.size }
    }

    /** Sets [text] aside. Returns false if that failed, in which case it must not be overwritten. */
    fun setAside(text: String): Boolean {
        val copies = damagedCopies()
        if (copies.any { read(it) == text }) return true
        copies.drop(MAX_DAMAGED_COPIES - 1).forEach(File::delete)
        return write(File(directory, "$DAMAGED_PREFIX${System.currentTimeMillis()}.json"), text)
    }

    internal fun damagedCopies(): List<File> =
        directory.listFiles { file -> file.name.startsWith(DAMAGED_PREFIX) }.orEmpty().sortedByDescending { it.name }

    private class Backup(val snapshot: PaletteLibrarySnapshot, val isIntact: Boolean)

    private fun parse(text: String): Backup? = try {
        val stored = JSONObject(text)
        val saved = StudyJson.read(stored.getString(KEY_SAVED))
        val history = StudyJson.read(stored.getString(KEY_HISTORY))
        Backup(
            snapshot = PaletteLibrarySnapshot(
                saved = saved.mapNotNull(StoredStudy::study),
                history = history.mapNotNull(StoredStudy::study)
            ),
            isIntact = (saved + history).all(StoredStudy::isIntact)
        )
    } catch (_: JSONException) {
        null
    }

    private fun read(file: File): String? = try {
        if (file.exists()) AtomicFile(file).readFully().decodeToString() else null
    } catch (_: IOException) {
        null
    }

    private fun write(file: File, text: String): Boolean {
        val target = AtomicFile(file)
        val stream = try {
            directory.mkdirs()
            target.startWrite()
        } catch (_: IOException) {
            return false
        }
        return try {
            stream.write(text.encodeToByteArray())
            target.finishWrite(stream)
            true
        } catch (_: IOException) {
            target.failWrite(stream)
            false
        }
    }

    private companion object {
        const val KEY_SAVED = "saved"
        const val KEY_HISTORY = "history"
        const val DAMAGED_PREFIX = "damaged-"
        const val MAX_DAMAGED_COPIES = 5
    }
}
