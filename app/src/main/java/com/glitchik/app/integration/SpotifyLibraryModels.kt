package com.glitchik.app.integration

import org.json.JSONArray
import org.json.JSONObject

data class SpotifySavedTrack(
    val id: String,
    val title: String,
    val artists: String,
    val album: String,
    val spotifyUrl: String?,
    val addedAt: String?,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val spotifyUri: String = "spotify:track:$id",
    val isPlayable: Boolean = true
)

data class SpotifySavedAlbum(
    val id: String,
    val name: String,
    val artists: String,
    val albumType: String,
    val releaseDate: String,
    val totalTracks: Int,
    val addedAt: String?,
    val artworkUrl: String?,
    val spotifyUrl: String?
)

data class SpotifyUserPlaylist(
    val id: String,
    val name: String,
    val description: String?,
    val ownerName: String?,
    val trackCount: Int,
    val isCollaborative: Boolean,
    val isPublic: Boolean?,
    val artworkUrl: String?,
    val spotifyUrl: String?
)

data class SpotifyPlaylistTrack(
    val id: String?,
    val title: String,
    val artists: String,
    val album: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val spotifyUri: String,
    val spotifyUrl: String?,
    val isPlayable: Boolean
)

data class SpotifyPage<T>(
    val items: List<T>,
    val next: String?,
    val total: Int
)

data class SpotifyRecentlyPlayedTrack(
    val track: SpotifyPlaylistTrack,
    val playedAt: String
)


data class SpotifyConnectDevice(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val isRestricted: Boolean,
    val volumePercent: Int?
)

data class SpotifyRemotePlaybackState(
    val isPlaying: Boolean,
    val progressMs: Long,
    val track: SpotifyPlaylistTrack?,
    val device: SpotifyConnectDevice?,
    val shuffleEnabled: Boolean,
    val repeatMode: String
)

internal object SpotifyLibraryParser {

    fun parseSavedTracksPage(jsonText: String): SpotifyPage<SpotifySavedTrack> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        val parsed = buildList {
            for (index in 0 until items.length()) {
                val wrapper = items.optJSONObject(index) ?: continue
                val track = wrapper.optJSONObject("track") ?: continue
                val item = parseTrack(track) ?: continue
                val id = item.id ?: continue
                add(
                    SpotifySavedTrack(
                        id = id,
                        title = item.title,
                        artists = item.artists,
                        album = item.album,
                        spotifyUrl = item.spotifyUrl,
                        addedAt = wrapper.optNonBlankString("added_at"),
                        artworkUrl = item.artworkUrl,
                        durationMs = item.durationMs,
                        spotifyUri = item.spotifyUri,
                        isPlayable = item.isPlayable
                    )
                )
            }
        }
        return SpotifyPage(parsed.distinctBy { it.id }, root.optString("next").nullableUrl(), root.optInt("total", parsed.size))
    }

    fun parseSavedAlbumsPage(jsonText: String): SpotifyPage<SpotifySavedAlbum> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        val parsed = buildList {
            for (index in 0 until items.length()) {
                val wrapper = items.optJSONObject(index) ?: continue
                val album = wrapper.optJSONObject("album") ?: continue
                val id = album.optNonBlankString("id") ?: continue
                val name = album.optNonBlankString("name") ?: continue
                add(
                    SpotifySavedAlbum(
                        id = id,
                        name = name,
                        artists = album.artistNames(),
                        albumType = album.optNonBlankString("album_type").orEmpty(),
                        releaseDate = album.optNonBlankString("release_date").orEmpty(),
                        totalTracks = album.optInt("total_tracks").coerceAtLeast(0),
                        addedAt = wrapper.optNonBlankString("added_at"),
                        artworkUrl = album.firstImageUrl(),
                        spotifyUrl = album.spotifyExternalUrl()
                    )
                )
            }
        }
        return SpotifyPage(parsed.distinctBy { it.id }, root.optString("next").nullableUrl(), root.optInt("total", parsed.size))
    }

    fun parsePlaylistsPage(jsonText: String): SpotifyPage<SpotifyUserPlaylist> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        val parsed = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optNonBlankString("id") ?: continue
                val name = item.optNonBlankString("name") ?: continue
                val ownerName = item.optJSONObject("owner")?.optNonBlankString("display_name")
                val trackCount = item.optJSONObject("tracks")?.optInt("total")?.coerceAtLeast(0)
                    ?: item.optJSONObject("items")?.optInt("total")?.coerceAtLeast(0)
                    ?: 0
                add(
                    SpotifyUserPlaylist(
                        id = id,
                        name = name,
                        description = item.optNonBlankString("description"),
                        ownerName = ownerName,
                        trackCount = trackCount,
                        isCollaborative = item.optBoolean("collaborative", false),
                        isPublic = if (item.has("public") && !item.isNull("public")) item.optBoolean("public") else null,
                        artworkUrl = item.firstImageUrl(),
                        spotifyUrl = item.spotifyExternalUrl()
                    )
                )
            }
        }
        return SpotifyPage(parsed.distinctBy { it.id }, root.optString("next").nullableUrl(), root.optInt("total", parsed.size))
    }

    fun parseTopTracks(jsonText: String): List<SpotifyPlaylistTrack> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                if (item.optNonBlankString("type")?.let { it != "track" } == true) continue
                val track = parseTrack(item) ?: continue
                if (!track.spotifyUri.startsWith("spotify:track:")) continue
                add(track)
            }
        }.distinctBy { it.spotifyUri }
    }

    fun parseCreatedPlaylist(jsonText: String): SpotifyUserPlaylist? {
        val playlist = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val wrapped = JSONObject().put("items", JSONArray().put(playlist))
        return parsePlaylistsPage(wrapped.toString()).items.firstOrNull()
    }

    fun parsePlaylistItemsPage(jsonText: String): SpotifyPage<SpotifyPlaylistTrack> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        val parsed = buildList {
            for (index in 0 until items.length()) {
                val wrapper = items.optJSONObject(index) ?: continue
                val item = wrapper.optJSONObject("item") ?: wrapper.optJSONObject("track") ?: continue
                if (item.optNonBlankString("type")?.let { it != "track" } == true) continue
                val track = parseTrack(item) ?: continue
                val uri = track.spotifyUri.takeIf(String::isNotBlank) ?: continue
                add(
                    SpotifyPlaylistTrack(
                        id = track.id,
                        title = track.title,
                        artists = track.artists,
                        album = track.album,
                        durationMs = track.durationMs,
                        artworkUrl = track.artworkUrl,
                        spotifyUri = uri,
                        spotifyUrl = track.spotifyUrl,
                        isPlayable = track.isPlayable
                    )
                )
            }
        }
        return SpotifyPage(parsed, root.optString("next").nullableUrl(), root.optInt("total", parsed.size))
    }

    fun parseRecentlyPlayed(jsonText: String): List<SpotifyRecentlyPlayedTrack> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (index in 0 until items.length()) {
                val wrapper = items.optJSONObject(index) ?: continue
                val trackJson = wrapper.optJSONObject("track") ?: continue
                if (trackJson.optNonBlankString("type")?.let { it != "track" } == true) continue
                val track = parseTrack(trackJson) ?: continue
                val playedAt = wrapper.optNonBlankString("played_at") ?: continue
                add(
                    SpotifyRecentlyPlayedTrack(
                        track = track,
                        playedAt = playedAt
                    )
                )
            }
        }
    }

    fun parseAlbumTracksPage(jsonText: String, albumName: String, artworkUrl: String?): SpotifyPage<SpotifyPlaylistTrack> {
        val root = JSONObject(jsonText)
        val items = root.optJSONArray("items") ?: JSONArray()
        val parsed = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                if (item.optNonBlankString("type")?.let { it != "track" } == true) continue
                val track = parseTrack(item, fallbackAlbum = albumName, fallbackArtwork = artworkUrl) ?: continue
                add(
                    SpotifyPlaylistTrack(
                        id = track.id,
                        title = track.title,
                        artists = track.artists,
                        album = track.album,
                        durationMs = track.durationMs,
                        artworkUrl = track.artworkUrl,
                        spotifyUri = track.spotifyUri,
                        spotifyUrl = track.spotifyUrl,
                        isPlayable = track.isPlayable
                    )
                )
            }
        }
        return SpotifyPage(parsed, root.optString("next").nullableUrl(), root.optInt("total", parsed.size))
    }

    fun parsePlaybackState(jsonText: String?): SpotifyRemotePlaybackState? {
        if (jsonText.isNullOrBlank()) return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (!root.has("is_playing") || root.isNull("is_playing")) return null

        val device = root.optJSONObject("device")?.let { value ->
            val id = value.optNonBlankString("id")
            if (id == null) null else SpotifyConnectDevice(
                id = id,
                name = value.optNonBlankString("name").orEmpty(),
                type = value.optNonBlankString("type").orEmpty(),
                isActive = value.optBoolean("is_active", false),
                isRestricted = value.optBoolean("is_restricted", false),
                volumePercent = value.optIntOrNull("volume_percent")?.coerceIn(0, 100)
            )
        }

        val trackJson = root.optJSONObject("item")
        val track = trackJson?.takeIf {
            it.optNonBlankString("type").let { type -> type == null || type == "track" }
        }?.let { parseTrack(it) }?.let { parsed ->
            SpotifyPlaylistTrack(
                id = parsed.id,
                title = parsed.title,
                artists = parsed.artists,
                album = parsed.album,
                durationMs = parsed.durationMs,
                artworkUrl = parsed.artworkUrl,
                spotifyUri = parsed.spotifyUri,
                spotifyUrl = parsed.spotifyUrl,
                isPlayable = parsed.isPlayable
            )
        }

        val isPlaying = root.optBoolean("is_playing", false)
        if (!isPlaying && track == null && device == null) return null

        val duration = track?.durationMs ?: 0L
        val progress = root.optLong("progress_ms", 0L).coerceAtLeast(0L)
            .let { if (duration > 0L) it.coerceAtMost(duration) else it }

        return SpotifyRemotePlaybackState(
            isPlaying = isPlaying,
            progressMs = progress,
            track = track,
            device = device,
            shuffleEnabled = root.optBoolean("shuffle_state", false),
            repeatMode = root.optNonBlankString("repeat_state") ?: "off"
        )
    }

    fun parseConnectDevices(jsonText: String): List<SpotifyConnectDevice> {
        val values = runCatching { JSONObject(jsonText).optJSONArray("devices") }.getOrNull()
            ?: return emptyList()
        return buildList {
            for (index in 0 until values.length()) {
                val item = values.optJSONObject(index) ?: continue
                val id = item.optNonBlankString("id") ?: continue
                add(
                    SpotifyConnectDevice(
                        id = id,
                        name = item.optNonBlankString("name") ?: "Spotify device",
                        type = item.optNonBlankString("type") ?: "Устройство",
                        isActive = item.optBoolean("is_active", false),
                        isRestricted = item.optBoolean("is_restricted", false),
                        volumePercent = item.optIntOrNull("volume_percent")?.coerceIn(0, 100)
                    )
                )
            }
        }
    }

    private fun parseTrack(
        item: JSONObject,
        fallbackAlbum: String = "",
        fallbackArtwork: String? = null
    ): SpotifyPlaylistTrack? {
        val id = item.optNonBlankString("id")
        val uri = item.optNonBlankString("uri")
            ?: id?.let { "spotify:track:$it" }
            ?: return null
        val title = item.optNonBlankString("name") ?: return null
        val albumJson = item.optJSONObject("album")
        val album = albumJson?.optNonBlankString("name") ?: fallbackAlbum
        return SpotifyPlaylistTrack(
            id = id,
            title = title,
            artists = item.artistNames(),
            album = album,
            durationMs = item.optLong("duration_ms").coerceAtLeast(0L),
            artworkUrl = albumJson?.firstImageUrl() ?: fallbackArtwork,
            spotifyUri = uri,
            spotifyUrl = item.spotifyExternalUrl(),
            isPlayable = item.optBoolean("is_playable", true) && uri.startsWith("spotify:track:")
        )
    }

    private fun JSONObject.artistNames(): String {
        val artists = optJSONArray("artists") ?: return ""
        return buildList {
            for (index in 0 until artists.length()) {
                val name = artists.optJSONObject(index)?.optNonBlankString("name")
                if (name != null) add(name)
            }
        }.joinToString(", ")
    }

    private fun JSONObject.firstImageUrl(): String? =
        optJSONArray("images")?.optJSONObject(0)?.optNonBlankString("url")
            ?.takeIf { it.startsWith("https://") }

    private fun JSONObject.spotifyExternalUrl(): String? =
        optJSONObject("external_urls")?.optNonBlankString("spotify")
            ?.takeIf { it.startsWith("https://open.spotify.com/") }

    private fun JSONObject.optNonBlankString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf(String::isNotBlank)

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)
    
    private fun String?.nullableUrl(): String? =
        this?.takeIf { it.isNotBlank() && it != "null" && it.startsWith("https://api.spotify.com/") }
}
