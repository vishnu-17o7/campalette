package com.vishnu.campalette.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeps the photos that palettes came from, in the app's private storage.
 *
 * Photos are written from decoded pixels, so nothing the original file carried, such as where it was
 * taken, is stored.
 */
class PhotoStore(private val directory: File) {
    private val decoding: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(3)
    private val memory = object : LruCache<String, Bitmap>(MEMORY_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    /** The newest photo, which may not be on disk yet and so must not depend on the cache. */
    @Volatile
    private var held: Pair<String, Bitmap>? = null

    private val oneAtATime = Mutex()

    /** Photos on their way to disk. Cleaning up must not take them for leftovers. */
    private val writing: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Makes [bitmap] available under a new id. It is only in memory until [persist] is called. */
    fun hold(bitmap: Bitmap): PalettePhoto {
        val id = UUID.randomUUID().toString()
        held = id to bitmap
        return PalettePhoto(id, bitmap.width, bitmap.height)
    }

    /** Writes a held photo to disk. Returns false if there is no copy of it on disk afterwards. */
    suspend fun persist(photo: PalettePhoto): Boolean {
        val bitmap = held?.takeIf { it.first == photo.id }?.second ?: memory.get(key(photo.id, Detail.Full))
        writing += photo.id
        return try {
            withContext(NonCancellable + Dispatchers.IO) {
                oneAtATime.withLock {
                    val file = file(photo.id)
                    file.exists() || (bitmap != null && write(bitmap, file))
                }
            }
        } finally {
            writing -= photo.id
        }
    }

    private fun write(bitmap: Bitmap, file: File): Boolean {
        // Written next to its final place and then renamed, so a half-written photo is never read.
        val draft = File(directory, "${file.name}$DRAFT_SUFFIX")
        return try {
            directory.mkdirs()
            FileOutputStream(draft).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, stream)) return false
                stream.fd.sync()
            }
            draft.renameTo(file)
        } catch (_: IOException) {
            false
        } finally {
            draft.delete()
        }
    }

    /** The photo if it is in memory, so that a screen can show it in its very first frame. */
    fun cached(photo: PalettePhoto, detail: Detail): Bitmap? =
        memory.get(key(photo.id, detail)) ?: held?.takeIf { it.first == photo.id }?.second

    suspend fun load(photo: PalettePhoto, detail: Detail): Bitmap? = cached(photo, detail)
        ?: withContext(decoding) { decode(file(photo.id), detail) }
            ?.also { memory.put(key(photo.id, detail), it) }

    private fun decode(file: File, detail: Detail): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sampleSize = 1
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (longSide / (sampleSize * 2) >= detail.longSide) sampleSize *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    }

    /**
     * Deletes every photo whose id is not in [inUse]. The files are listed before [inUse] is asked
     * for, so a photo that arrives in the meantime is never at risk.
     */
    suspend fun deleteUnused(inUse: () -> Set<String>) {
        val files = withContext(Dispatchers.IO) { directory.listFiles().orEmpty().toList() }
        if (files.isEmpty()) return
        val keep = inUse() + writing + setOfNotNull(held?.first)
        withContext(Dispatchers.IO) {
            files.filter { it.name.substringBefore('.') !in keep }.forEach { file ->
                file.delete()
                Detail.entries.forEach { memory.remove(key(file.name.substringBefore('.'), it)) }
            }
        }
    }

    private fun file(id: String): File {
        require(isValidId(id)) { "Not a photo id." }
        return File(directory, "$id.jpg")
    }

    private fun key(id: String, detail: Detail) = "$id/$detail"

    enum class Detail(internal val longSide: Int) {
        /** For the editor, where the photo fills the width of the screen. */
        Full(MAX_DIMENSION),

        /** For library rows and cards. */
        Thumbnail(400)
    }

    companion object {
        /** Longest side of a stored photo: sharp across a phone, and a few hundred kilobytes. */
        const val MAX_DIMENSION = 1600
        private const val QUALITY = 88
        private const val DRAFT_SUFFIX = ".draft"
        private const val MEMORY_BYTES = 32 * 1024 * 1024
        private val idPattern = Regex("[0-9a-f-]{36}")

        /** Ids become file names, so nothing else may pass for one. */
        fun isValidId(id: String): Boolean = idPattern.matches(id)
    }
}
