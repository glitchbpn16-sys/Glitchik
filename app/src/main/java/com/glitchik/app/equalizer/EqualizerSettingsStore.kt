package com.glitchik.app.equalizer

import android.content.Context
import org.json.JSONArray

data class EqualizerBandState(
    val index: Int,
    val centerFrequencyHz: Int,
    val levelMb: Int
)

data class EqualizerUiState(
    val enabled: Boolean = false,
    val available: Boolean = false,
    val status: String = "Запусти музыку, чтобы проверить поддержку эквалайзера",
    val bands: List<EqualizerBandState> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500
)

/**
 * Stores only device-reported Equalizer capabilities and user-selected levels.
 * Band count, center frequencies and level limits are read from Android's
 * active audio effect; the UI never invents a fixed number of bands.
 */
class EqualizerSettingsStore(context: Context) {
    val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun readUiState(): EqualizerUiState {
        val bandCount = preferences.getInt(KEY_BAND_COUNT, 0).coerceIn(0, MAX_BANDS)
        val centers = readIntArray(KEY_CENTER_FREQUENCIES)
        val levels = readIntArray(KEY_BAND_LEVELS)
        val min = preferences.getInt(KEY_MIN_LEVEL_MB, -1500)
        val max = preferences.getInt(KEY_MAX_LEVEL_MB, 1500)
        val count = minOf(bandCount, centers.size, levels.size)
        val bands = (0 until count).map { index ->
            EqualizerBandState(
                index = index,
                centerFrequencyHz = centers[index],
                levelMb = levels[index].coerceIn(min, max)
            )
        }
        return EqualizerUiState(
            enabled = preferences.getBoolean(KEY_ENABLED, false),
            available = preferences.getBoolean(KEY_AVAILABLE, false) && bands.isNotEmpty(),
            status = preferences.getString(KEY_STATUS, "Запусти музыку, чтобы проверить поддержку эквалайзера")
                ?: "Запусти музыку, чтобы проверить поддержку эквалайзера",
            bands = bands,
            minLevelMb = min,
            maxLevelMb = max
        )
    }

    fun isEnabled(): Boolean = preferences.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun readBandLevels(defaults: List<Int>): List<Int> {
        val stored = readIntArray(KEY_BAND_LEVELS)
        return if (stored.size == defaults.size) {
            stored
        } else {
            defaults
        }
    }

    fun ensureBandLevels(defaults: List<Int>) {
        if (readIntArray(KEY_BAND_LEVELS).size != defaults.size) {
            writeBandLevels(defaults)
        }
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        val current = readIntArray(KEY_BAND_LEVELS).toMutableList()
        if (index !in current.indices) return
        current[index] = levelMb
        writeBandLevels(current)
    }

    fun publishCapabilities(
        centerFrequenciesHz: List<Int>,
        minLevelMb: Int,
        maxLevelMb: Int
    ) {
        val centers = JSONArray()
        centerFrequenciesHz.forEach(centers::put)
        preferences.edit()
            .putInt(KEY_BAND_COUNT, centerFrequenciesHz.size.coerceAtMost(MAX_BANDS))
            .putString(KEY_CENTER_FREQUENCIES, centers.toString())
            .putInt(KEY_MIN_LEVEL_MB, minLevelMb)
            .putInt(KEY_MAX_LEVEL_MB, maxLevelMb)
            .putBoolean(KEY_AVAILABLE, centerFrequenciesHz.isNotEmpty())
            .apply()
    }

    fun publishStatus(status: String, available: Boolean) {
        preferences.edit()
            .putString(KEY_STATUS, status)
            .putBoolean(KEY_AVAILABLE, available)
            .apply()
    }

    private fun writeBandLevels(levels: List<Int>) {
        val json = JSONArray()
        levels.take(MAX_BANDS).forEach(json::put)
        preferences.edit().putString(KEY_BAND_LEVELS, json.toString()).apply()
    }

    private fun readIntArray(key: String): List<Int> = runCatching {
        val json = JSONArray(preferences.getString(key, "[]") ?: "[]")
        buildList {
            for (index in 0 until minOf(json.length(), MAX_BANDS)) {
                add(json.optInt(index, 0))
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        const val KEY_ENABLED = "equalizer_enabled"
        const val KEY_BAND_LEVELS = "equalizer_band_levels"
        const val KEY_STATUS = "equalizer_status"
        const val KEY_AVAILABLE = "equalizer_available"
        const val KEY_BAND_COUNT = "equalizer_band_count"
        const val KEY_CENTER_FREQUENCIES = "equalizer_center_frequencies"
        const val KEY_MIN_LEVEL_MB = "equalizer_min_level_mb"
        const val KEY_MAX_LEVEL_MB = "equalizer_max_level_mb"

        private const val PREFERENCES_NAME = "glitchik_equalizer"
        private const val MAX_BANDS = 32
    }
}


