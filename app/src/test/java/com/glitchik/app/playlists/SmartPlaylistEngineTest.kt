package com.glitchik.app.playlists

import com.glitchik.app.history.PlayedTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPlaylistEngineTest {
    @Test
    fun groupsRepeatedTracksAndRanksByPlayCount() {
        val history = listOf(
            PlayedTrack("content://media/1", "Track A", "Artist", playedAt = 90_000L),
            PlayedTrack("content://media/2", "Track B", "Artist", playedAt = 80_000L),
            PlayedTrack("content://media/1", "Track A", "Artist", playedAt = 70_000L),
            PlayedTrack("content://media/1", "Track A", "Artist", playedAt = 60_000L)
        )

        val result = SmartPlaylistEngine.mostPlayed(history, nowMillis = 100_000L, windowDays = 1)

        assertEquals(2, result.size)
        assertEquals("content://media/1", result.first().uri)
        assertEquals(3, result.first().playCount)
        assertEquals("content://media/2", result.last().uri)
        assertEquals(1, result.last().playCount)
    }

    @Test
    fun excludesHistoryOutsideSelectedWindow() {
        val history = listOf(
            PlayedTrack("content://media/old", "Old", "Artist", playedAt = 1L),
            PlayedTrack("content://media/new", "New", "Artist", playedAt = 90_000_000L)
        )

        val result = SmartPlaylistEngine.mostPlayed(
            history,
            nowMillis = 100_000_000L,
            windowDays = 1
        )

        assertEquals(listOf("content://media/new"), result.map { it.uri })
    }

    @Test
    fun appliesLimitAndIgnoresInvalidArguments() {
        val history = (1..5).map { index ->
            PlayedTrack("content://media/$index", "Track $index", "Artist", playedAt = 100_000L - index)
        }

        val result = SmartPlaylistEngine.mostPlayed(history, nowMillis = 100_000L, limit = 2)
        assertEquals(2, result.size)
        assertTrue(result.all { it.playCount == 1 })
    }
}
