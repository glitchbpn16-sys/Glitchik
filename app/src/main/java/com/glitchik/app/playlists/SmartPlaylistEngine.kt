package com.glitchik.app.playlists

import com.glitchik.app.history.PlayedTrack

data class SmartPlaylistTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUri: String?,
    val playCount: Int,
    val lastPlayedAt: Long
)

/**
 * Builds deterministic, device-local mixes from the bounded listening history.
 * No play history or track metadata leaves the device.
 */
object SmartPlaylistEngine {
    const val MIN_WINDOW_DAYS = 1
    const val MAX_WINDOW_DAYS = 365
    const val DEFAULT_WINDOW_DAYS = 30
    const val MAX_LIMIT = 500
    private const val DAY_MS = 86_400_000L

    fun mostPlayed(
        history: List<PlayedTrack>,
        nowMillis: Long,
        windowDays: Int = DEFAULT_WINDOW_DAYS,
        limit: Int = 30
    ): List<SmartPlaylistTrack> {
        require(windowDays in MIN_WINDOW_DAYS..MAX_WINDOW_DAYS) {
            "Период smart mix должен быть от 1 до 365 дней."
        }
        require(limit in 1..MAX_LIMIT) { "Некорректный лимит smart mix." }

        val cutoff = (nowMillis - windowDays.toLong() * DAY_MS).coerceAtLeast(0L)
        return history.asSequence()
            .filter { it.uri.isNotBlank() && it.playedAt in cutoff..nowMillis }
            .groupBy { it.uri }
            .map { (uri, events) ->
                val latest = events.maxBy { it.playedAt }
                SmartPlaylistTrack(
                    uri = uri,
                    title = latest.title,
                    artist = latest.artist,
                    album = latest.album,
                    artworkUri = latest.artworkUri,
                    playCount = events.size,
                    lastPlayedAt = latest.playedAt
                )
            }
            .sortedWith(
                compareByDescending<SmartPlaylistTrack> { it.playCount }
                    .thenByDescending { it.lastPlayedAt }
                    .thenBy { it.title.lowercase() }
            )
            .take(limit)
            .toList()
    }
}
