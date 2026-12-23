package com.glitchik.app.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQueueMathTest {

    @Test
    fun `all persisted keeps the raw index`() {
        assertEquals(2, PlaybackQueueMath.persistedCurrentIndex(2, listOf(true, true, true)))
    }

    @Test
    fun `excluded item before current shifts the persisted index`() {
        // Full queue: [local, soundcloud, local], currently on the second local track.
        // Persisted queue is [local, local], so the restored index must be 1, not 2.
        assertEquals(1, PlaybackQueueMath.persistedCurrentIndex(2, listOf(true, false, true)))
    }

    @Test
    fun `currently playing excluded item lands on the next persisted track`() {
        assertEquals(1, PlaybackQueueMath.persistedCurrentIndex(1, listOf(true, false, true)))
        assertEquals(0, PlaybackQueueMath.persistedCurrentIndex(0, listOf(false, true)))
    }

    @Test
    fun `excluded current track at the end lands on the last persisted track`() {
        assertEquals(0, PlaybackQueueMath.persistedCurrentIndex(1, listOf(true, false)))
    }

    @Test
    fun `nothing persisted or empty queue yields zero`() {
        assertEquals(0, PlaybackQueueMath.persistedCurrentIndex(0, emptyList()))
        assertEquals(0, PlaybackQueueMath.persistedCurrentIndex(1, listOf(false, false)))
    }

    @Test
    fun `out of range current index is clamped`() {
        assertEquals(1, PlaybackQueueMath.persistedCurrentIndex(9, listOf(true, true)))
        assertEquals(0, PlaybackQueueMath.persistedCurrentIndex(-3, listOf(true, true)))
    }

    @Test
    fun `position is kept only for persisted tracks`() {
        assertEquals(5_000L, PlaybackQueueMath.persistedPositionMs(5_000L, currentPersisted = true))
        assertEquals(0L, PlaybackQueueMath.persistedPositionMs(5_000L, currentPersisted = false))
        assertEquals(0L, PlaybackQueueMath.persistedPositionMs(-10L, currentPersisted = true))
    }
}
