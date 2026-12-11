package com.glitchik.app.player

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackConfigurationPolicyTest {
    @Test
    fun alwaysDisablesLegacyShuffleState() {
        assertFalse(PlaybackConfigurationPolicy.restore(Player.REPEAT_MODE_ALL).shuffleEnabled)
        assertFalse(PlaybackConfigurationPolicy.restore(Player.REPEAT_MODE_OFF).shuffleEnabled)
    }

    @Test
    fun preservesValidRepeatModes() {
        listOf(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL).forEach { mode ->
            assertEquals(mode, PlaybackConfigurationPolicy.restore(mode).repeatMode)
        }
    }

    @Test
    fun rejectsInvalidRepeatModesByFallingBackToOff() {
        assertEquals(Player.REPEAT_MODE_OFF, PlaybackConfigurationPolicy.restore(-100).repeatMode)
        assertEquals(Player.REPEAT_MODE_OFF, PlaybackConfigurationPolicy.restore(100).repeatMode)
    }
}
