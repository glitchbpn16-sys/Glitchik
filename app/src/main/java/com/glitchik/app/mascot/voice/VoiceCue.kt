package com.glitchik.app.mascot.voice

enum class VoiceCue {
    HELLO,
    HAPPY,
    GRUMPY,
    SIGH,
    WAKE,
    ABSORB,
    OFFLINE,
    POKE_DODGE,
    POKE_PUFF,
    CACHE_SUCCESS
}

data class VoiceCueParameters(
    val startFrequencyHz: Float,
    val endFrequencyHz: Float,
    val durationMs: Int,
    val gain: Float
)
