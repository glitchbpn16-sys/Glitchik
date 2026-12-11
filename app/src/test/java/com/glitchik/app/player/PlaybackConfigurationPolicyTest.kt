package com.glitchik.app.player

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackConfigurationPolicyTest {
    @Test
    fun legacyShufflePreferenceIsNeverRestored() {
        val enabledBeforeUpgrade = PlaybackConfigurationPolicy.restore(
            repeatMode = Player.REPEAT_MODE_ALL,
            shuffleEnabled = true
        )
        val disabledBeforeUpgrade = PlaybackConfigurationPolicy.restore(
            repeatMode = Player.REPEAT_MODE_ALL,
            shuffleEnabled = false
        )

        assertFalse(enabledBeforeUpgrade.shuffleEnabled)
        assertFalse(disabledBeforeUpgrade.shuffleEnabled)
    }

    @Test
    fun validRepeatModesArePreserved() {
        listOf(
            Player.REPEAT_MODE_OFF,
            Player.REPEAT_MODE_ONE,
            Player.REPEAT_MODE_ALL
        ).forEach { mode ->
            assertEquals(
                mode,
                PlaybackConfigurationPolicy.restore(mode, shuffleEnabled = true).repeatMode
            )
        }
    }

    @Test
    fun invalidRepeatModeFallsBackToOff() {
        assertEquals(
            Player.REPEAT_MODE_OFF,
            PlaybackConfigurationPolicy.restore(999, shuffleEnabled = true).repeatMode
        )
    }
}
