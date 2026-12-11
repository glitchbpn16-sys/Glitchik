package com.glitchik.app.player

import kotlin.math.abs

/** Small, deterministic controls shared by every Glitchik player skin. */
object PlayerToolsPolicy {
    val playbackSpeeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val sleepTimerOptionsMinutes = listOf(0, 15, 30, 45, 60)

    fun nextPlaybackSpeed(current: Float): Float {
        val currentIndex = playbackSpeeds.indexOfFirst { abs(it - current) < 0.001f }
        return if (currentIndex < 0) playbackSpeeds.first()
        else playbackSpeeds[(currentIndex + 1) % playbackSpeeds.size]
    }

    fun nextSleepTimerMinutes(current: Int): Int {
        val currentIndex = sleepTimerOptionsMinutes.indexOf(current)
        return if (currentIndex < 0) 15
        else sleepTimerOptionsMinutes[(currentIndex + 1) % sleepTimerOptionsMinutes.size]
    }

    fun sleepTimerDurationMs(minutes: Int): Long {
        require(minutes in sleepTimerOptionsMinutes && minutes > 0) {
            "Sleep timer must be one of the supported positive presets."
        }
        return minutes * 60_000L
    }
}
