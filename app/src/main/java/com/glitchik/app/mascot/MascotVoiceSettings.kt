package com.glitchik.app.mascot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Настройки запасного (процедурного) голоса Блобби.
 * Общие для главной, плеера и мини-плеера, поэтому маскот звучит одинаково везде.
 */
object MascotVoiceSettings {
    var preset by mutableStateOf(VoicePreset.GLITCH)
    var volume by mutableFloatStateOf(GlitchikVoiceEngine.DEFAULT_VOLUME)

    fun load(presetId: String?, volumeValue: Float) {
        preset = VoicePreset.byId(presetId)
        volume = volumeValue.coerceIn(MIN_VOLUME, MAX_VOLUME)
    }

    const val MIN_VOLUME = 0.1f
    const val MAX_VOLUME = 1.0f
}
