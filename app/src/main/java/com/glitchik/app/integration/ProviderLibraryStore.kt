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
            artworkUrl = item.optString("artworkUrl").takeIf { it.startsWith("https://") }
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
        })
    }

    @Synchronized
    fun clearSpotifyTracks() {
        spotifyFile.delete()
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
