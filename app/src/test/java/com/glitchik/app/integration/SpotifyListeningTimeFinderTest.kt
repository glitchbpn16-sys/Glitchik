package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SpotifyListeningTimeFinderTest {
    private fun play(id: String, playedAt: String) = SpotifyRecentlyPlayedTrack(
        track = SpotifyPlaylistTrack(
            id = id,
            title = "Track $id",
            artists = "Artist",
            album = "Album",
            durationMs = 180_000L,
            artworkUrl = null,
            spotifyUri = "spotify:track:$id",
            spotifyUrl = "https://open.spotify.com/track/$id",
            isPlayable = true
        ),
        playedAt = playedAt
    )

    @Test
    fun returnsEmptyWhenSpotifyHasNoRecentlyPlayedTracks() {
        assertTrue(
            SpotifyListeningTimeFinder.findClosest(
                emptyList(),
                Instant.parse("2026-12-11T11:00:00Z").toEpochMilli()
            ) is SpotifyTimeFinderResult.Empty
        )
    }

    @Test
    fun reportsOldestPlayInsteadOfReturningAnEmptyResultForEarlierTime() {
        val history = listOf(
            play("newer", "2026-12-11T14:00:00Z"),
            play("oldest", "2026-12-11T12:15:00Z")
        )
        val target = Instant.parse("2026-12-11T11:00:00Z").toEpochMilli()

        val result = SpotifyListeningTimeFinder.findClosest(history, target)
        assertTrue(result is SpotifyTimeFinderResult.TooFarBack)
        assertEquals(
            "2026-12-11T12:15:00Z",
            (result as SpotifyTimeFinderResult.TooFarBack).oldestPlayedAt
        )
    }

    @Test
    fun returnsFiveClosestPlaysInChronologicalOrder() {
        val history = listOf(
            play("one", "2026-12-11T14:00:00Z"),
            play("two", "2026-12-11T14:27:00Z"),
            play("three", "2026-12-11T14:28:00Z"),
            play("four", "2026-12-11T14:29:00Z"),
            play("five", "2026-12-11T14:31:00Z"),
            play("six", "2026-12-11T14:32:00Z"),
            play("seven", "2026-12-11T14:35:00Z")
        )
        val target = Instant.parse("2026-12-11T14:30:00Z").toEpochMilli()
        val result = SpotifyListeningTimeFinder.findClosest(history, target) as SpotifyTimeFinderResult.Found
        assertEquals(listOf("two", "three", "four", "five", "six"), result.plays.map { it.track.id })
    }

    @Test
    fun ignoresInvalidTimestampsAndUsesUtcOffsetsCorrectly() {
        val history = listOf(
            play("invalid", "not-a-date"),
            play("offset", "2026-12-11T16:30:00+02:00"),
            play("valid", "2026-12-11T14:31:00Z")
        )
        val result = SpotifyListeningTimeFinder.findClosest(
            history,
            Instant.parse("2026-12-11T14:30:00Z").toEpochMilli()
        ) as SpotifyTimeFinderResult.Found
        assertEquals(listOf("offset", "valid"), result.plays.map { it.track.id })
    }
}
