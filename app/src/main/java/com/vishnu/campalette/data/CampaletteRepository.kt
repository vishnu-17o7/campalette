package com.vishnu.campalette.data

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.content.edit
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.ui.AtelierData
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PaletteLibrarySnapshot(
    val saved: List<PaletteStudy>,
    val history: List<PaletteStudy>
)

/** What happened to the library while it was read. */
enum class LibraryCondition {
    Healthy,

    /** Damage was found, and everything came back from a backup. */
    Repaired,

    /** Damage was found, and some palettes could not be brought back. */
    Incomplete
}

data class LoadedLibrary(
    val snapshot: PaletteLibrarySnapshot,
    val condition: LibraryCondition
)

data class SettingsSnapshot(
    val hapticsEnabled: Boolean = true,
    val paletteTintEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.System,
    val paletteColorCount: Int = AtelierData.DEFAULT_PALETTE_COLOR_COUNT
)

/**
 * The single persistence boundary for small user-owned app state.
 *
 * JSON parsing and synchronous SharedPreferences commits stay off the main thread. A commit is
 * intentional here: ViewModels serialize writes and can therefore make ordering deterministic.
 */
@SuppressLint("ApplySharedPref", "UseKtx")
class CampaletteRepository(context: Context) {
    private val vault = LibraryVault(File(context.filesDir, "library"))

    /** Text that could not be read in full and has no copy yet, so nothing may replace it. */
    private var unprotected: String? = null

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    /**
     * Reads the library entry by entry. Gaps are filled from the backup, and whatever could not be
     * read is set aside before anything can overwrite it.
     */
    suspend fun loadLibrary(): LoadedLibrary = withContext(Dispatchers.IO) {
        val stored = listOf(KEY_SAVED, KEY_HISTORY).map(::storedText)
        val entries = stored.map { text -> text?.let(StudyJson::read) }
        val isDamaged = entries.any { list -> list != null && list.any { !it.isIntact } }
        // A settings file that cannot be parsed reads as an empty one. Deleting every palette
        // stores an empty list instead, so nothing at all next to a backup means it was lost.
        val isMissing = entries.any { it == null }
        if (!isDamaged && !isMissing) {
            return@withContext LoadedLibrary(entries.toSnapshot(emptySnapshot), LibraryCondition.Healthy)
        }

        val backup = vault.restore() ?: emptySnapshot
        val snapshot = entries.toSnapshot(backup)
        if (!isDamaged && snapshot == entries.toSnapshot(emptySnapshot)) {
            return@withContext LoadedLibrary(snapshot, LibraryCondition.Healthy)
        }
        if (isDamaged) {
            val text = stored.joinToString("\n") { it.orEmpty() }
            unprotected = text.takeUnless(vault::setAside)
        }
        val isIncomplete = entries.zip(listOf(backup.saved, backup.history)).any { (list, copy) ->
            list != null && list.any { !it.isIntact } && copy.size < list.size
        }
        saveLibrary(snapshot)
        LoadedLibrary(snapshot, if (isIncomplete) LibraryCondition.Incomplete else LibraryCondition.Repaired)
    }

    private fun storedText(key: String): String? = try {
        preferences.getString(key, null)
    } catch (_: ClassCastException) {
        null
    }

    private fun List<List<StoredStudy>?>.toSnapshot(backup: PaletteLibrarySnapshot) = PaletteLibrarySnapshot(
        saved = this[0]?.repairedFrom(backup.saved) ?: backup.saved,
        history = this[1]?.repairedFrom(backup.history) ?: backup.history
    )

    /**
     * Stores the library and then its backup. Returns false if it is not safely on disk, for
     * example because the phone is full.
     */
    suspend fun saveLibrary(snapshot: PaletteLibrarySnapshot): Boolean = withContext(Dispatchers.IO) {
        unprotected?.let { text ->
            if (!vault.setAside(text)) return@withContext false
            unprotected = null
        }
        val savedJson = StudyJson.encode(snapshot.saved)
        val historyJson = StudyJson.encode(snapshot.history)
        // Never replace a good copy with one that cannot be read back.
        if ((StudyJson.read(savedJson) + StudyJson.read(historyJson)).any { !it.isIntact }) {
            return@withContext false
        }
        val isStored = preferences.edit()
            .putString(KEY_SAVED, savedJson)
            .putString(KEY_HISTORY, historyJson)
            .commit()
        if (isStored) vault.backUp(savedJson, historyJson)
        isStored
    }

    suspend fun loadSettings(): SettingsSnapshot = withContext(Dispatchers.IO) {
        SettingsSnapshot(
            hapticsEnabled = preferences.getBoolean(KEY_HAPTICS, true),
            paletteTintEnabled = preferences.getBoolean(KEY_PALETTE_TINT, true),
            reducedMotion = preferences.getBoolean(KEY_REDUCED_MOTION, false),
            themeMode = ThemeMode.fromStorageValue(preferences.getString(KEY_THEME_MODE, null)),
            paletteColorCount = preferences.getInt(KEY_PALETTE_COLOR_COUNT, AtelierData.DEFAULT_PALETTE_COLOR_COUNT)
                .coerceIn(AtelierData.MIN_PALETTE_COLOR_COUNT, AtelierData.MAX_PALETTE_COLOR_COUNT)
        )
    }

    suspend fun setHapticsEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        preferences.edit(commit = true) { putBoolean(KEY_HAPTICS, enabled) }
        Unit
    }

    suspend fun setPaletteTintEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        preferences.edit(commit = true) { putBoolean(KEY_PALETTE_TINT, enabled) }
        Unit
    }

    suspend fun setReducedMotion(enabled: Boolean) = withContext(Dispatchers.IO) {
        preferences.edit(commit = true) { putBoolean(KEY_REDUCED_MOTION, enabled) }
        Unit
    }

    suspend fun setThemeMode(themeMode: ThemeMode) = withContext(Dispatchers.IO) {
        preferences.edit(commit = true) { putString(KEY_THEME_MODE, themeMode.storageValue) }
        Unit
    }

    suspend fun setPaletteColorCount(count: Int) = withContext(Dispatchers.IO) {
        val clamped = count.coerceIn(AtelierData.MIN_PALETTE_COLOR_COUNT, AtelierData.MAX_PALETTE_COLOR_COUNT)
        preferences.edit(commit = true) { putInt(KEY_PALETTE_COLOR_COUNT, clamped) }
        Unit
    }

    private companion object {
        val emptySnapshot = PaletteLibrarySnapshot(emptyList(), emptyList())
        const val PREFERENCES_NAME = "campalette"
        const val KEY_SAVED = "saved_json"
        const val KEY_HISTORY = "history_json"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_PALETTE_TINT = "palette_tint_enabled"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_PALETTE_COLOR_COUNT = "palette_color_count"
    }
}
