package com.deymon.ytlike

import android.content.Context
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Where a like/dislike came from. */
enum class Source(val id: String, val label: String) {
    APP("app", "Приложение"),
    TILE("tile", "Плитка"),
    NOTIFICATION("notification", "Уведомление"),
    VOLUME("volume", "Кнопка громкости"),
    SHORTCUT("shortcut", "Ярлык");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: APP
    }
}

/** One press of a like/dislike button, successful or not. */
data class Entry(
    val time: Long,
    val thumbUp: Boolean,
    val ok: Boolean,
    /** The press removed an existing like/dislike. */
    val undo: Boolean,
    val track: String,
    val artist: String,
    val source: Source,
    /** Error text for failed presses. */
    val note: String,
) {
    /** A like/dislike that was really added. */
    val added get() = ok && !undo

    fun toJson(): JSONObject = JSONObject()
        .put("t", time)
        .put("up", thumbUp)
        .put("ok", ok)
        .put("undo", undo)
        .put("track", track)
        .put("artist", artist)
        .put("src", source.id)
        .put("note", note)

    companion object {
        fun fromJson(json: JSONObject) = Entry(
            time = json.getLong("t"),
            thumbUp = json.optBoolean("up", true),
            ok = json.optBoolean("ok", true),
            undo = json.optBoolean("undo", false),
            track = json.optString("track"),
            artist = json.optString("artist"),
            source = Source.of(json.optString("src")),
            note = json.optString("note"),
        )
    }
}

/**
 * Append-only log of presses, stored as one JSON object per line in the app's private files.
 * Kept in memory after the first read; every call is cheap enough for the main thread.
 */
object History {
    private const val FILE_NAME = "history.jsonl"

    /** Rewrite the file only after the log has grown this far past the limit, not on every press. */
    private const val TRIM_SLACK = 50

    private var cache: MutableList<Entry>? = null // oldest first

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE_NAME)

    @Synchronized
    private fun load(context: Context): MutableList<Entry> {
        cache?.let { return it }
        val list = mutableListOf<Entry>()
        val file = file(context)
        if (file.exists()) {
            file.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                try {
                    list += Entry.fromJson(JSONObject(line))
                } catch (e: JSONException) {
                    // A torn last line after a crash; skip it.
                }
            }
        }
        cache = list
        return list
    }

    /** Newest first. */
    @Synchronized
    fun all(context: Context): List<Entry> = load(context).asReversed().toList()

    @Synchronized
    fun count(context: Context): Int = load(context).size

    @Synchronized
    fun record(context: Context, source: Source, thumbUp: Boolean, result: Like.Result) {
        if (!AppSettings.historyEnabled(context)) return
        val entry = Entry(
            time = System.currentTimeMillis(),
            thumbUp = thumbUp,
            ok = result.ok,
            undo = result.undo,
            track = result.track,
            artist = result.artist,
            source = source,
            note = if (result.ok) "" else result.message,
        )
        val list = load(context)
        list += entry
        val limit = AppSettings.historyLimit(context)
        if (limit > 0 && list.size > limit + TRIM_SLACK) {
            trimTo(limit, list)
            rewrite(context, list)
        } else {
            file(context).appendText(entry.toJson().toString() + "\n")
        }
    }

    /** Apply a new, smaller limit right away. */
    @Synchronized
    fun enforceLimit(context: Context) {
        val limit = AppSettings.historyLimit(context)
        val list = load(context)
        if (limit > 0 && list.size > limit) {
            trimTo(limit, list)
            rewrite(context, list)
        }
    }

    @Synchronized
    fun clear(context: Context) {
        load(context).clear()
        file(context).delete()
    }

    private fun trimTo(limit: Int, list: MutableList<Entry>) {
        list.subList(0, list.size - limit).clear()
    }

    private fun rewrite(context: Context, list: List<Entry>) {
        file(context).writeText(list.joinToString("") { it.toJson().toString() + "\n" })
    }

    /** Plain-text dump for sharing, newest first. */
    fun export(context: Context, entries: List<Entry> = all(context)): String {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return buildString {
            append("YT Like — история (${entries.size})\n\n")
            for (entry in entries) {
                val icon = if (entry.thumbUp) "👍" else "👎"
                append(format.format(Date(entry.time))).append("  ")
                when {
                    !entry.ok -> append("⚠ ").append(entry.note)
                    else -> {
                        append(icon).append(' ')
                        if (entry.undo) append("(снято) ")
                        append(entry.track.ifBlank { "—" })
                        if (entry.artist.isNotBlank()) append(" — ").append(entry.artist)
                    }
                }
                append("  [").append(entry.source.label).append("]\n")
            }
        }
    }
}
