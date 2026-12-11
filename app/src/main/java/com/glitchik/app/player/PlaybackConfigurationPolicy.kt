package com.glitchik.app.player

import androidx.media3.common.Player

/** Persisted playback settings normalized to Glitchik's sequential-playback policy. */
data class PlaybackConfiguration(val repeatMode: Int, val shuffleEnabled: Boolean)

object PlaybackConfigurationPolicy {
    fun restore(repeatMode: Int): PlaybackConfiguration {
        val safeRepeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL -> repeatMode
            else -> Player.REPEAT_MODE_OFF
        }
        return PlaybackConfiguration(repeatMode = safeRepeatMode, shuffleEnabled = false)
    }
}
