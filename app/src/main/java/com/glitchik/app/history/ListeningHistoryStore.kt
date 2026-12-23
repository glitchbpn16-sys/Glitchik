package com.glitchik.app.history

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

data class PlayedTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUri: String? = null,
    val playedAt: Long
)

/**
 * Device-local listening history. Consecutive duplicate events for the same
 * track within a short window are coalesced so Media3 callbacks do not double-log.
 */
class ListeningHistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadRecent(limit: Int = DEFAULT_LIMIT): List<PlayedTrack> = synchronized(LOCK) { loadRecentLocked(limit) }

    private fun loadRecentLocked(limit: Int): List<PlayedTrack> = runCatching {
        val json = JSONArray(preferences.getString(KEY_HISTORY, "[]") ?: "[]")
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val uri = item.optString(FIELD_URI).takeIf { it.isNotBlank() } ?: continue
                add(
                    PlayedTrack(
                        uri = uri,
                        title = item.optString(FIELD_TITLE).ifBlank { "Аудиофайл" },
                        artist = item.optString(FIELD_ARTIST).ifBlank { "Локальный файл" },
                        album = item.optString(FIELD_ALBUM).takeIf { it.isNotBlank() && it != "null" },
                        artworkUri = item.optString(FIELD_ARTWORK).takeIf { it.isNotBlank() && it != "null" },
                        playedAt = item.optLong(FIELD_PLAYED_AT, 0L)
                    )
                )
            }
        }.sortedByDescending { it.playedAt }.take(limit.coerceIn(1, MAX_ENTRIES))
    }.getOrElse { error ->
        Log.w(TAG, "Listening history is unreadable; treating it as empty", error)
        emptyList()
    }

    fun record(track: PlayedTrack): Boolean = synchronized(LOCK) { recordLocked(track) }

    private fun recordLocked(track: PlayedTrack): Boolean {
        if (track.uri.isBlank()) return false
        val current = loadRecentLocked(MAX_ENTRIES)
        val newest = current.firstOrNull()
        if (newest != null &&
            newest.uri == track.uri &&
            track.playedAt >= newest.playedAt &&
            track.playedAt - newest.playedAt < DUPLICATE_WINDOW_MS
        ) return false

        val updated = (listOf(track) + current)
            .distinctBy { it.uri to it.playedAt }
            .take(MAX_ENTRIES)
        save(updated)
        return true
    }

    fun clear() = synchronized(LOCK) { clearLocked() }

    private fun clearLocked() {
        preferences.edit().remove(KEY_HISTORY).apply()
    }

    private fun save(entries: List<PlayedTrack>) {
        val json = JSONArray()
        entries.forEach { entry ->
            json.put(
                JSONObject()
                    .put(FIELD_URI, entry.uri)
                    .put(FIELD_TITLE, entry.title)
                    .put(FIELD_ARTIST, entry.artist)
                    .put(FIELD_ALBUM, entry.album ?: JSONObject.NULL)
                    .put(FIELD_ARTWORK, entry.artworkUri ?: JSONObject.NULL)
                    .put(FIELD_PLAYED_AT, entry.playedAt)
            )
        }
        preferences.edit().putString(KEY_HISTORY, json.toString()).apply()
    }

    private companion object {
        const val TAG = "GlitchikHistory"
        val LOCK = Any()
        const val PREFERENCES_NAME = "glitchik_listening_history"
        const val KEY_HISTORY = "history_json"
        const val MAX_ENTRIES = 500
        const val DEFAULT_LIMIT = 200
        const val DUPLICATE_WINDOW_MS = 5_000L
        const val FIELD_URI = "uri"
        const val FIELD_TITLE = "title"
        const val FIELD_ARTIST = "artist"
        const val FIELD_ALBUM = "album"
        const val FIELD_ARTWORK = "artwork"
        const val FIELD_PLAYED_AT = "played_at"
    }
}
