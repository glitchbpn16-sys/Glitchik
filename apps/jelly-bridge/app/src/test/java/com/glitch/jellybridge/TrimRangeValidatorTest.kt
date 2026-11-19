package com.glitch.jellybridge

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrimRangeValidatorTest {
    @Test
    fun acceptsAValidFullDurationRange() {
        assertTrue(TrimRangeValidator.isValid(10_000L, 0L, 10_000L))
    }

    @Test
    fun acceptsAValidPartialRange() {
        assertTrue(TrimRangeValidator.isValid(10_000L, 1_000L, 8_000L))
    }

    @Test
    fun rejectsNegativeStart() {
        assertFalse(TrimRangeValidator.isValid(10_000L, -1L, 5_000L))
    }

    @Test
    fun rejectsEmptyOrReversedRange() {
        assertFalse(TrimRangeValidator.isValid(10_000L, 5_000L, 5_000L))
        assertFalse(TrimRangeValidator.isValid(10_000L, 6_000L, 5_000L))
    }

    @Test
    fun rejectsRangeBeyondSourceDuration() {
        assertFalse(TrimRangeValidator.isValid(10_000L, 0L, 10_001L))
    }

    @Test
    fun rejectsUnknownOrZeroDuration() {
        assertFalse(TrimRangeValidator.isValid(0L, 0L, 1L))
        assertFalse(TrimRangeValidator.isValid(-1L, 0L, 1L))
    }
}
