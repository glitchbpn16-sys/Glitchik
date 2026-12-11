package com.glitchik.app.player

import androidx.media3.common.Player

/**
 * Normalizes persisted playback configuration before the player is restored.
 *
 * Glitchik intentionally offers sequential playback only. The legacy shuffle
 * preference is accepted as input solely to make migrations explicit, but it
 * is never restored or enabled.
 */
internal data class PlaybackConfiguration(
    val repeatMode: Int,
    val shuffleEnabled: Boolean
)

internal object PlaybackConfigurationPolicy {
    @Suppress("UNUSED_PARAMETER")
    fun restore(repeatMode: Int, shuffleEnabled: Boolean): PlaybackConfiguration {
        val safeRepeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF,
            Player.REPEAT_MODE_ONE,
            Player.REPEAT_MODE_ALL -> repeatMode
            else -> Player.REPEAT_MODE_OFF
        }

        return PlaybackConfiguration(
            repeatMode = safeRepeatMode,
            shuffleEnabled = false
        )
    }
}
