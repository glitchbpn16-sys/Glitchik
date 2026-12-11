package com.glitchik.app.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTuningPolicyTest {
    @Test
    fun keepsValidPlaybackSpeedAndPitchValues() {
        assertEquals(1.25f, PlaybackTuningPolicy.normalizeSpeed(1.25f), 0.0001f)
        assertEquals(0.8f, PlaybackTuningPolicy.normalizePitch(0.8f), 0.0001f)
    }

    @Test
    fun clampsValuesToMedia3SafeUiBounds() {
        assertEquals(0.5f, PlaybackTuningPolicy.normalizeSpeed(0.1f), 0.0001f)
        assertEquals(2.0f, PlaybackTuningPolicy.normalizeSpeed(4.0f), 0.0001f)
        assertEquals(0.5f, PlaybackTuningPolicy.normalizePitch(0.1f), 0.0001f)
        assertEquals(2.0f, PlaybackTuningPolicy.normalizePitch(4.0f), 0.0001f)
    }

    @Test
    fun exposesDistinctSpeedAndPitchPresets() {
        assertEquals(1.0f, PlaybackTuningPolicy.speedPresets[2], 0.0001f)
        assertEquals(1.0f, PlaybackTuningPolicy.pitchPresets[2], 0.0001f)
        assertEquals(1.25f, PlaybackTuningPolicy.speedPresets[3], 0.0001f)
        assertEquals(1.1f, PlaybackTuningPolicy.pitchPresets[3], 0.0001f)
    }

    @Test
    fun fallsBackToNeutralPlaybackForNonFiniteValues() {
        assertEquals(1.0f, PlaybackTuningPolicy.normalizeSpeed(Float.NaN), 0.0001f)
        assertEquals(1.0f, PlaybackTuningPolicy.normalizeSpeed(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(1.0f, PlaybackTuningPolicy.normalizePitch(Float.NEGATIVE_INFINITY), 0.0001f)
    }
}
