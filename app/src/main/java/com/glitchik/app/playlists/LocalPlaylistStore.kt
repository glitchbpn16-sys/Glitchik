package com.glitchik.app.playlists

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

data class StoredPlaylistTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUri: String? = null
)

data class StoredPlaylist(
    val id: String,
    val name: String,
    val tracks: List<StoredPlaylistTrack>
)

/**
 * Small local JSON-backed store for user playlists.
 *
 * This is deliberately isolated so it can be migrated to Room later without
 * coupling Compose screens to persistence details.
 */
class LocalPlaylistStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadAll(): List<StoredPlaylist> = runCatching {
        val root = JSONArray(preferences.getString(KEY_PLAYLISTS, "[]") ?: "[]")
        buildList {
            for (index in 0 until root.length()) {
                val playlistJson = root.optJSONObject(index) ?: continue
                val id = playlistJson.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = playlistJson.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                val trackJson = playlistJson.optJSONArray("tracks") ?: JSONArray()
                val tracks = buildList {
                    for (trackIndex in 0 until trackJson.length()) {
                        val item = trackJson.optJSONObject(trackIndex) ?: continue
                        val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: continue
                        add(
                            StoredPlaylistTrack(
                                uri = uri,
                                title = item.optString("title", "Без названия").ifBlank { "Без названия" },
                                artist = item.optString("artist", "Неизвестный исполнитель").ifBlank { "Неизвестный исполнитель" },
                                album = item.optString("album").takeIf { it.isNotBlank() && it != "null" },
                                artworkUri = item.optString("artworkUri").takeIf { it.isNotBlank() && it != "null" }
                            )
                        )
                    }
                }
                add(StoredPlaylist(id = id, name = name, tracks = tracks))
            }
        }
    }.getOrElse { error ->
        Log.w(TAG, "Playlists are unreadable; treating them as empty (next save overwrites the broken value)", error)
        emptyList()
    }

    @Synchronized
    fun saveAll(playlists: List<StoredPlaylist>) {
        val root = JSONArray()
        playlists.forEach { playlist ->
            val tracks = JSONArray()
            playlist.tracks.forEach { track ->
                tracks.put(
                    JSONObject()
                        .put("uri", track.uri)
                        .put("title", track.title)
                        .put("artist", track.artist)
                        .put("album", track.album ?: JSONObject.NULL)
                        .put("artworkUri", track.artworkUri ?: JSONObject.NULL)
                )
            }
            root.put(
                JSONObject()
                    .put("id", playlist.id)
                    .put("name", playlist.name)
                    .put("tracks", tracks)
            )
        }
        preferences.edit().putString(KEY_PLAYLISTS, root.toString()).apply()
    }

    private companion object {
        const val TAG = "GlitchikPlaylists"
        const val PREFERENCES_NAME = "glitchik_playlists"
        const val KEY_PLAYLISTS = "saved_playlists_json"
    }
}
