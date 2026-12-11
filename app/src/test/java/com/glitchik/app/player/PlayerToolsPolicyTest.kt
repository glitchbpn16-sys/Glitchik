package com.glitchik.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlayerToolsPolicyTest {
    @Test
    fun playbackSpeedCyclesThroughSupportedPresets() {
        assertEquals(1.25f, PlayerToolsPolicy.nextPlaybackSpeed(1.0f), 0.001f)
        assertEquals(1.5f, PlayerToolsPolicy.nextPlaybackSpeed(1.25f), 0.001f)
        assertEquals(0.75f, PlayerToolsPolicy.nextPlaybackSpeed(2.0f), 0.001f)
    }

    @Test
    fun unknownPlaybackSpeedStartsAtFirstPreset() {
        assertEquals(0.75f, PlayerToolsPolicy.nextPlaybackSpeed(1.1f), 0.001f)
    }

    @Test
    fun sleepTimerCyclesFromOffToPresetsAndBackOff() {
        assertEquals(15, PlayerToolsPolicy.nextSleepTimerMinutes(0))
        assertEquals(30, PlayerToolsPolicy.nextSleepTimerMinutes(15))
        assertEquals(0, PlayerToolsPolicy.nextSleepTimerMinutes(60))
    }

    @Test
    fun sleepTimerDurationRejectsUnsupportedPresets() {
        assertEquals(900_000L, PlayerToolsPolicy.sleepTimerDurationMs(15))
        assertThrows(IllegalArgumentException::class.java) {
            PlayerToolsPolicy.sleepTimerDurationMs(10)
        }
    }
}
