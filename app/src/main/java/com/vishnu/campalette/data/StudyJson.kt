package com.vishnu.campalette.data

import com.vishnu.campalette.PaletteColor
import com.vishnu.campalette.PaletteStudy
import com.vishnu.campalette.color.PhotoSpot
import com.vishnu.campalette.ui.AtelierData
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * One stored palette as it was found. [study] is null when nothing of it can be read, and [isIntact]
 * is false when some of it is missing.
 */
internal data class StoredStudy(val study: PaletteStudy?, val isIntact: Boolean)

/** Reads and writes palettes. Every entry stands alone, so a damaged one never takes others along. */
object StudyJson {
    fun encode(studies: List<PaletteStudy>): String = JSONArray().apply {
        studies.forEach { put(encode(it)) }
    }.toString()

    /** Everything that can be read, in order. */
    fun decode(json: String): List<PaletteStudy> = read(json).mapNotNull(StoredStudy::study)

    internal fun read(json: String): List<StoredStudy> {
        val text = json.trim()
        if (text.isEmpty() || text == "null") return emptyList()
        val array = try {
            JSONArray(text)
        } catch (_: JSONException) {
            return salvage(text)
        }
        return List(array.length()) { index -> decode(array.opt(index) as? JSONObject) }
    }

    /**
     * Picks the complete entries out of text that is not valid as a whole, such as a file that was
     * cut short. The damage itself always counts as one unreadable entry.
     */
    private fun salvage(text: String): List<StoredStudy> {
        val entries = completeObjects(text).map { entry ->
            decode(
                try {
                    JSONObject(entry)
                } catch (_: JSONException) {
                    null
                }
            )
        }
        return entries.filter { it.study != null } + StoredStudy(study = null, isIntact = false)
    }

    private fun completeObjects(text: String): List<String> = buildList {
        var depth = 0
        var start = 0
        var inString = false
        var index = 0
        while (index < text.length) {
            when (val character = text[index]) {
                '\\' -> if (inString) index++
                '"' -> inString = !inString
                '{', '}' -> if (!inString) {
                    if (character == '{') {
                        if (depth == 0) start = index
                        depth++
                    } else if (depth > 0) {
                        depth--
                        if (depth == 0) add(text.substring(start, index + 1))
                    }
                }
            }
            index++
        }
    }

    private fun encode(study: PaletteStudy) = JSONObject().apply {
        put("n", study.name)
        put("nt", study.note)
        put("c", study.capturedAt)
        put("s", study.source)
        study.photo?.let { photo ->
            put("ph", JSONObject().put("i", photo.id).put("w", photo.width).put("h", photo.height))
        }
        put("cl", JSONArray().apply { study.colors.forEach { put(encode(it)) } })
    }

    private fun encode(color: PaletteColor) = JSONObject().apply {
        put("nm", color.name)
        put("h", color.color)
        put("hx", color.hexCode)
        put("r", color.red)
        put("g", color.green)
        put("b", color.blue)
        color.spot?.let { spot ->
            put("x", spot.x.toDouble())
            put("y", spot.y.toDouble())
        }
    }

    private fun decode(stored: JSONObject?): StoredStudy {
        val storedColors = stored?.optJSONArray("cl") ?: return StoredStudy(study = null, isIntact = false)
        val colors = List(storedColors.length()) { index -> decodeColor(storedColors.optJSONObject(index)) }
        val readable = colors.filterNotNull()
        if (readable.isEmpty() && colors.isNotEmpty()) return StoredStudy(study = null, isIntact = false)
        return StoredStudy(
            study = PaletteStudy(
                name = stored.optString("n"),
                colors = readable,
                note = stored.optString("nt"),
                capturedAt = stored.optString("c"),
                source = stored.optString("s"),
                photo = stored.optJSONObject("ph")?.let(::decodePhoto)
            ),
            isIntact = readable.size == colors.size && stored.has("n")
        )
    }

    private fun decodeColor(stored: JSONObject?): PaletteColor? {
        val rgb = stored?.let(::decodeRgb) ?: return null
        val x = stored.optDouble("x")
        val y = stored.optDouble("y")
        return AtelierData.paletteColor(stored.optString("nm"), rgb).copy(
            spot = if (x in 0.0..1.0 && y in 0.0..1.0) PhotoSpot(x.toFloat(), y.toFloat()) else null
        )
    }

    /** The color is stored three ways. Any one of them is enough. */
    private fun decodeRgb(stored: JSONObject): Int? {
        val packed = (stored.opt("h") as? Number)?.toInt()
        if (packed != null && packed ushr 24 == 0xFF) return packed
        val hex = stored.optString("hx")
        if (hexPattern.matches(hex)) return OPAQUE or hex.drop(1).toInt(16)
        val channels = listOf("r", "g", "b").map { stored.optInt(it, -1) }
        if (channels.any { it !in 0..255 }) return null
        return OPAQUE or (channels[0] shl 16) or (channels[1] shl 8) or channels[2]
    }

    private fun decodePhoto(stored: JSONObject): PalettePhoto? =
        PalettePhoto(stored.optString("i"), stored.optInt("w"), stored.optInt("h"))
            .takeIf { PhotoStore.isValidId(it.id) && it.width > 0 && it.height > 0 }

    private const val OPAQUE = 0xFF shl 24
    private val hexPattern = Regex("#[0-9A-Fa-f]{6}")
}
