package com.glitchik.app.playlists

import android.content.Context
import com.glitchik.app.storage.GlitchikDatabase
import com.glitchik.app.storage.PlaylistEntity
import com.glitchik.app.storage.PlaylistTrackEntity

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
 * Room-backed local playlist repository.
 *
 * Existing SharedPreferences/JSON playlists are copied into Room by
 * GlitchikDatabase.importLegacyData(). The old file is deliberately retained
 * as a recovery copy and is never cleared by this repository.
 */
class LocalPlaylistStore(context: Context) {
    private val database = GlitchikDatabase.get(context)

    suspend fun loadAll(): List<StoredPlaylist> =
        database.playlists().loadAllWithTracks().map { relation ->
            StoredPlaylist(
                id = relation.playlist.playlistId,
                name = relation.playlist.name,
                tracks = relation.tracks
                    .sortedBy { it.position }
                    .map { track ->
                        StoredPlaylistTrack(
                            uri = track.uri,
                            title = track.title,
                            artist = track.artist,
                            album = track.album,
                            artworkUri = track.artworkUri
                        )
                    }
            )
        }

    suspend fun saveAll(playlists: List<StoredPlaylist>) {
        val playlistRows = playlists.map { playlist ->
            PlaylistEntity(
                playlistId = playlist.id,
                name = playlist.name,
                updatedAtMs = System.currentTimeMillis()
            )
        }
        val trackRows = playlists.flatMap { playlist ->
            playlist.tracks.mapIndexed { index, track ->
                PlaylistTrackEntity(
                    playlistId = playlist.id,
                    position = index,
                    uri = track.uri,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUri = track.artworkUri
                )
            }
        }
        database.playlists().replaceAll(playlistRows, trackRows)
    }
}
