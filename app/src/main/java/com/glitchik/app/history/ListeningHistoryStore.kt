package com.glitchik.app.history

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.glitchik.app.nativebridge.GlitchikNative

data class PlayedTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUri: String? = null,
    val playedAt: Long
)

/**
 * Android persistence adapter. Serialization, duplicate suppression, ordering
 * and retention are delegated to Rust; SharedPreferences remains the storage API.
 */
class ListeningHistoryStore(context: Context) {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadRecent(limit: Int = DEFAULT_LIMIT): List<PlayedTrack> = runCatching {
        val raw = preferences.getString(KEY_HISTORY, "[]") ?: "[]"
        val json = JSONArray(GlitchikNative.nativeRecentHistory(raw, limit.coerceAtLeast(1)))
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val uri = item.optString(FIELD_URI).takeIf { it.isNotBlank() } ?: continue
                add(PlayedTrack(
                    uri = uri,
                    title = item.optString(FIELD_TITLE).ifBlank { "Аудиофайл" },
                    artist = item.optString(FIELD_ARTIST).ifBlank { "Локальный файл" },
                    album = item.optString(FIELD_ALBUM)
                        .takeIf { it.isNotBlank() && it != "null" },
                    artworkUri = item.optString(FIELD_ARTWORK)
                        .takeIf { it.isNotBlank() && it != "null" },
                    playedAt = item.optLong(FIELD_PLAYED_AT, 0L)
                ))
            }
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun record(track: PlayedTrack): Boolean {
        if (track.uri.isBlank()) return false
        return runCatching {
            val current = preferences.getString(KEY_HISTORY, "[]") ?: "[]"
            val trackJson = JSONObject()
                .put(FIELD_URI, track.uri)
                .put(FIELD_TITLE, track.title)
                .put(FIELD_ARTIST, track.artist)
                .put(FIELD_ALBUM, track.album ?: JSONObject.NULL)
                .put(FIELD_ARTWORK, track.artworkUri ?: JSONObject.NULL)
                .put(FIELD_PLAYED_AT, track.playedAt)
                .toString()
            val response = JSONObject(GlitchikNative.nativeRecordHistory(current, trackJson))
            if (!response.optBoolean("changed")) {
                false
            } else {
                preferences.edit()
                    .putString(KEY_HISTORY, response.optString("history", "[]"))
                    .apply()
                true
            }
        }.getOrDefault(false)
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_listening_history"
        const val KEY_HISTORY = "history_json"
        const val DEFAULT_LIMIT = 200
        const val FIELD_URI = "uri"
        const val FIELD_TITLE = "title"
        const val FIELD_ARTIST = "artist"
        const val FIELD_ALBUM = "album"
        const val FIELD_ARTWORK = "artwork"
        const val FIELD_PLAYED_AT = "played_at"
    }
}
