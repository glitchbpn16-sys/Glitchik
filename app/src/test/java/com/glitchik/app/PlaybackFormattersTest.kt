package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackFormattersTest {
    @Test
    fun formatTimeHandlesBoundariesAndNegativeValues() {
        assertEquals("0:00", formatTime(0f))
        assertEquals("0:00", formatTime(-2_500f))
        assertEquals("0:59", formatTime(59_999f))
        assertEquals("1:00", formatTime(60_000f))
        assertEquals("61:01", formatTime(3_661_000f))
    }

    @Test
    fun trackWordUsesCorrectRussianPluralForms() {
        assertEquals("трек", trackWord(1))
        assertEquals("трека", trackWord(2))
        assertEquals("трека", trackWord(4))
        assertEquals("треков", trackWord(5))
        assertEquals("треков", trackWord(11))
        assertEquals("треков", trackWord(14))
        assertEquals("трек", trackWord(21))
        assertEquals("трека", trackWord(24))
        assertEquals("треков", trackWord(25))
        assertEquals("трек", trackWord(101))
        assertEquals("треков", trackWord(112))
    }
}
