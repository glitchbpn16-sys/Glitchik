package com.glitchik.app.player

/**
 * Safe bounds for real Media3 playback speed and pitch parameters.
 * Defaults are neutral: 1.0x speed and 1.0 pitch.
 */
object PlaybackTuningPolicy {
    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 2.0f
    const val MIN_PITCH = 0.5f
    const val MAX_PITCH = 2.0f

    val speedPresets: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    val pitchPresets: List<Float> = listOf(0.75f, 0.9f, 1.0f, 1.1f, 1.25f, 1.5f)

    fun normalizeSpeed(value: Float): Float =
        if (value.isFinite()) value.coerceIn(MIN_SPEED, MAX_SPEED) else 1.0f

    fun normalizePitch(value: Float): Float =
        if (value.isFinite()) value.coerceIn(MIN_PITCH, MAX_PITCH) else 1.0f
}
