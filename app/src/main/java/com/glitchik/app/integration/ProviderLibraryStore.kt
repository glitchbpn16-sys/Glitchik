package com.glitchik.app.integration

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Stores only provider metadata, never audio bytes or OAuth credentials.
 * Each provider cache is an atomic private app file and is replaced only after
 * a complete successful sync.
 */
class ProviderLibraryStore(context: Context) {
    private val appContext = context.applicationContext
    private val spotifyFile = AtomicFile(File(appContext.filesDir, "spotify-library-v1.json"))
    private val spotifyAlbumsFile = AtomicFile(File(appContext.filesDir, "spotify-albums-v1.json"))
    private val spotifyPlaylistsFile = AtomicFile(File(appContext.filesDir, "spotify-playlists-v1.json"))
    private val soundCloudFile = AtomicFile(File(appContext.filesDir, "soundcloud-library-v1.json"))

    @Synchronized
    fun loadSpotifyTracks(): List<SpotifySavedTrack> = readArray(spotifyFile) { item ->
        val id = item.optString("id")
        val title = item.optString("title")
        if (id.isBlank() || title.isBlank()) return@readArray null
        SpotifySavedTrack(
            id = id,
            title = title,
            artists = item.optString("artists"),
            album = item.optString("album"),
            spotifyUrl = item.optString("spotifyUrl"),
            addedAt = item.optString("addedAt").takeIf(String::isNotBlank),
            artworkUrl = item.optString("artworkUrl").takeIf { it.startsWith("https://") },
            durationMs = item.optLong("durationMs").coerceAtLeast(0L),
            spotifyUri = item.optString("spotifyUri").takeIf { it.startsWith("spotify:track:") } ?: "spotify:track:$id",
            isPlayable = item.optBoolean("isPlayable", true)
        )
    }

    @Synchronized
    fun saveSpotifyTracks(tracks: List<SpotifySavedTrack>) {
        writeArray(spotifyFile, tracks.map { track ->
            JSONObject()
                .put("id", track.id)
                .put("title", track.title)
                .put("artists", track.artists)
                .put("album", track.album)
                .put("spotifyUrl", track.spotifyUrl)
                .put("addedAt", track.addedAt)
                .put("artworkUrl", track.artworkUrl)
                .put("durationMs", track.durationMs)
                .put("spotifyUri", track.spotifyUri)
                .put("isPlayable", track.isPlayable)
        })
    }

    @Synchronized
    fun clearSpotifyTracks() {
        spotifyFile.delete()
    }

    @Synchronized
    fun loadSpotifyAlbums(): List<SpotifySavedAlbum> = readArray(spotifyAlbumsFile) { item ->
        val id = item.optString("id")
        val name = item.optString("name")
        if (id.isBlank() || name.isBlank()) return@readArray null
        SpotifySavedAlbum(
            id = id,
            name = name,
            artists = item.optString("artists"),
            albumType = item.optString("albumType"),
            releaseDate = item.optString("releaseDate"),
            totalTracks = item.optInt("totalTracks").coerceAtLeast(0),
            addedAt = item.optString("addedAt").takeIf(String::isNotBlank),
            artworkUrl = item.optString("artworkUrl").takeIf { it.startsWith("https://") },
            spotifyUrl = item.optString("spotifyUrl").takeIf { it.startsWith("https://open.spotify.com/") }
        )
    }

    @Synchronized
    fun saveSpotifyAlbums(albums: List<SpotifySavedAlbum>) {
        writeArray(spotifyAlbumsFile, albums.map { album ->
            JSONObject()
                .put("id", album.id)
                .put("name", album.name)
                .put("artists", album.artists)
                .put("albumType", album.albumType)
                .put("releaseDate", album.releaseDate)
                .put("totalTracks", album.totalTracks)
                .put("addedAt", album.addedAt)
                .put("artworkUrl", album.artworkUrl)
                .put("spotifyUrl", album.spotifyUrl)
        })
    }

    @Synchronized
    fun loadSpotifyPlaylists(): List<SpotifyUserPlaylist> = readArray(spotifyPlaylistsFile) { item ->
        val id = item.optString("id")
        val name = item.optString("name")
        if (id.isBlank() || name.isBlank()) return@readArray null
        SpotifyUserPlaylist(
            id = id,
            name = name,
            description = item.optString("description").takeIf(String::isNotBlank),
            ownerName = item.optString("ownerName").takeIf(String::isNotBlank),
            trackCount = item.optInt("trackCount").coerceAtLeast(0),
            isCollaborative = item.optBoolean("isCollaborative"),
            isPublic = if (item.has("isPublic") && !item.isNull("isPublic")) item.optBoolean("isPublic") else null,
            artworkUrl = item.optString("artworkUrl").takeIf { it.startsWith("https://") },
            spotifyUrl = item.optString("spotifyUrl").takeIf { it.startsWith("https://open.spotify.com/") }
        )
    }

    @Synchronized
    fun saveSpotifyPlaylists(playlists: List<SpotifyUserPlaylist>) {
        writeArray(spotifyPlaylistsFile, playlists.map { playlist ->
            JSONObject()
                .put("id", playlist.id)
                .put("name", playlist.name)
                .put("description", playlist.description)
                .put("ownerName", playlist.ownerName)
                .put("trackCount", playlist.trackCount)
                .put("isCollaborative", playlist.isCollaborative)
                .put("isPublic", playlist.isPublic)
                .put("artworkUrl", playlist.artworkUrl)
                .put("spotifyUrl", playlist.spotifyUrl)
        })
    }

    @Synchronized
    fun clearSpotifyAlbums() {
        spotifyAlbumsFile.delete()
    }

    @Synchronized
    fun clearSpotifyPlaylists() {
        spotifyPlaylistsFile.delete()
    }
    @Synchronized
    fun loadSoundCloudTracks(): List<SoundCloudSavedTrack> = readArray(soundCloudFile) { item ->
        val id = item.optString("id")
        val title = item.optString("title")
        if (id.isBlank() || title.isBlank()) return@readArray null
        SoundCloudSavedTrack(
            id = id,
            title = title,
            artist = item.optString("artist"),
            durationMs = item.optLong("durationMs"),
            artworkUrl = item.optString("artworkUrl").takeIf(String::isNotBlank),
            permalinkUrl = item.optString("permalinkUrl"),
            playable = item.optBoolean("playable"),
            downloadable = item.optBoolean("downloadable")
        )
    }

    @Synchronized
    fun saveSoundCloudTracks(tracks: List<SoundCloudSavedTrack>) {
        writeArray(soundCloudFile, tracks.map { track ->
            JSONObject()
                .put("id", track.id)
                .put("title", track.title)
                .put("artist", track.artist)
                .put("durationMs", track.durationMs)
                .put("artworkUrl", track.artworkUrl)
                .put("permalinkUrl", track.permalinkUrl)
                .put("playable", track.playable)
                .put("downloadable", track.downloadable)
        })
    }

    @Synchronized
    fun clearSoundCloudTracks() {
        soundCloudFile.delete()
    }

    private fun <T> readArray(file: AtomicFile, parse: (JSONObject) -> T?): List<T> {
        return runCatching {
            file.openRead().bufferedReader(StandardCharsets.UTF_8).use { reader ->
                val array = JSONArray(reader.readText())
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        parse(item)?.let(::add)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeArray(file: AtomicFile, values: List<JSONObject>) {
        val payload = JSONArray(values).toString().toByteArray(StandardCharsets.UTF_8)
        val output = file.startWrite()
        try {
            output.write(payload)
            file.finishWrite(output)
        } catch (error: Throwable) {
            file.failWrite(output)
            throw error
        }
    }
}
