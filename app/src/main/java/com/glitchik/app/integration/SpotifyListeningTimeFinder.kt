package com.glitchik.app.integration

import java.time.Instant

internal sealed interface SpotifyTimeFinderResult {
    data object Empty : SpotifyTimeFinderResult
    data class TooFarBack(val oldestPlayedAt: String) : SpotifyTimeFinderResult
    data class Found(val plays: List<SpotifyRecentlyPlayedTrack>) : SpotifyTimeFinderResult
}

/**
 * Selects up to five Spotify plays nearest to a local-time selection.
 *
 * Spotify supplies ISO-8601 UTC timestamps. The caller converts the selected
 * local date/time to an epoch timestamp; this helper compares absolute instants
 * and returns the selected plays in chronological order.
 */
internal object SpotifyListeningTimeFinder {
    private const val MAX_MATCHES = 5

    fun findClosest(
        recentlyPlayed: List<SpotifyRecentlyPlayedTrack>,
        targetEpochMillis: Long
    ): SpotifyTimeFinderResult {
        val chronological = recentlyPlayed.mapNotNull { item ->
            val timestamp = runCatching { Instant.parse(item.playedAt).toEpochMilli() }.getOrNull()
                ?: return@mapNotNull null
            timestamp to item
        }.sortedBy { it.first }

        if (chronological.isEmpty()) return SpotifyTimeFinderResult.Empty

        val oldest = chronological.first()
        if (targetEpochMillis < oldest.first) {
            return SpotifyTimeFinderResult.TooFarBack(oldest.second.playedAt)
        }

        val closest = chronological
            .sortedWith(
                compareBy<Pair<Long, SpotifyRecentlyPlayedTrack>> {
                    kotlin.math.abs(it.first - targetEpochMillis)
                }.thenBy { it.first }
            )
            .take(MAX_MATCHES)
            .sortedBy { it.first }
            .map { it.second }

        return SpotifyTimeFinderResult.Found(closest)
    }
}
