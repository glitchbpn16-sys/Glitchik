package com.glitchik.app.extractor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TrackMapperTest {
    @Test
    fun ranksSameTrackAboveSimilarTitle() {
        val candidates = listOf(
            TrackMatchCandidate("1", "a", "Night Drive", "The Example", 210_000L),
            TrackMatchCandidate("2", "b", "Night Driver", "Another Artist", 180_000L)
        )
        val match = TrackMapper.bestMatch("Night Drive", "The Example", 211_000L, candidates)
        assertNotNull(match)
        assertEquals("1", match?.candidate?.sourceId)
    }

    @Test
    fun returnsNullBelowThreshold() {
        val candidate = TrackMatchCandidate("1", "a", "Completely Different", "Other", 50_000L)
        assertNull(
            TrackMapper.bestMatch("Night Drive", "The Example", 210_000L, listOf(candidate))
        )
    }
}
