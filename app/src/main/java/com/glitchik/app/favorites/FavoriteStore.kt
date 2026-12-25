package com.glitchik.app.favorites

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * One favorite entry. [uri] is a local content/file URI for local tracks,
 * "audius:<trackId>" for Audius tracks (stream re-resolved on play) and
 * "soundcloud:tracks:<id>" URNs are not favorited (short-lived streams).
 */
data class FavoriteTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUri: String? = null
)

/** Device-local favorites, JSON in SharedPreferences (same pattern as playlists/history). */
class FavoriteStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadAll(): List<FavoriteTrack> = runCatching {
        val root = JSONArray(preferences.getString(KEY_FAVORITES, "[]") ?: "[]")
        buildList {
            for (index in 0 until root.length()) {
                val item = root.optJSONObject(index) ?: continue
                val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: continue
                add(
                    FavoriteTrack(
                        uri = uri,
                        title = item.optString("title", "Без названия").ifBlank { "Без названия" },
                        artist = item.optString("artist", "Неизвестный исполнитель").ifBlank { "Неизвестный исполнитель" },
                        album = item.optString("album").takeIf { it.isNotBlank() && it != "null" },
                        artworkUri = item.optString("artworkUri").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun saveAll(favorites: List<FavoriteTrack>) {
        val root = JSONArray()
        favorites.forEach { favorite ->
            root.put(
                JSONObject()
                    .put("uri", favorite.uri)
                    .put("title", favorite.title)
                    .put("artist", favorite.artist)
                    .put("album", favorite.album ?: JSONObject.NULL)
                    .put("artworkUri", favorite.artworkUri ?: JSONObject.NULL)
            )
        }
        preferences.edit().putString(KEY_FAVORITES, root.toString()).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_favorites"
        const val KEY_FAVORITES = "favorite_tracks_json"
    }
}
