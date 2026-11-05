package com.glitchik.app.history

import android.content.Context
import androidx.room.withTransaction
import com.glitchik.app.storage.GlitchikDatabase
import com.glitchik.app.storage.HistoryEntity

data class PlayedTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUri: String? = null,
    val playedAt: Long
)

/**
 * Room-backed device-local listening history.
 * The list is bounded and consecutive duplicate callbacks are coalesced.
 */
class ListeningHistoryStore(context: Context) {
    private val database = GlitchikDatabase.get(context)

    suspend fun loadRecent(limit: Int = DEFAULT_LIMIT): List<PlayedTrack> =
        database.history().loadRecent(limit.coerceIn(1, MAX_ENTRIES)).map { row ->
            PlayedTrack(
                uri = row.uri,
                title = row.title,
                artist = row.artist,
                album = row.album,
                artworkUri = row.artworkUri,
                playedAt = row.playedAtMs
            )
        }

    suspend fun record(track: PlayedTrack): Boolean {
        if (track.uri.isBlank()) return false
        return database.withTransaction {
            val newest = database.history().findNewestForUri(track.uri)
            if (newest != null &&
                track.playedAt >= newest.playedAtMs &&
                track.playedAt - newest.playedAtMs < DUPLICATE_WINDOW_MS
            ) {
                false
            } else {
                database.history().insert(
                    HistoryEntity(
                        uri = track.uri,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        artworkUri = track.artworkUri,
                        playedAtMs = track.playedAt
                    )
                )
                database.history().trimTo(MAX_ENTRIES)
                true
            }
        }
    }

    suspend fun clear() {
        database.history().clear()
    }

    private companion object {
        const val MAX_ENTRIES = 500
        const val DEFAULT_LIMIT = 200
        const val DUPLICATE_WINDOW_MS = 5_000L
    }
}
