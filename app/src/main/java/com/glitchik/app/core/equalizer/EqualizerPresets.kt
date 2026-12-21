package com.glitchik.app.core.equalizer

import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Стандартные центральные частоты десятиполосного эквалайзера (Гц).
 * Используются только как целевой профиль пресета: реальное число полос
 * и их частоты всегда запрашиваются у системного аудиоэффекта Android.
 */
val STANDARD_TEN_BAND_FREQUENCIES_HZ = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

/** Режим отображения полос: пятиполосный или десятиполосный. */
enum class EqualizerBandMode(val title: String) {
    FIVE("5 полос"),
    TEN("10 полос")
}

enum class EqualizerPreset(
    val id: String,
    val title: String,
    val gainsDb: List<Float>
) {
    FLAT("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("bass_boost", "Bass Boost", listOf(5f, 4.5f, 3.5f, 2f, 1f, 0f, 0f, 0f, 0f, 0f)),
    DEEP_BASS("deep_bass", "Deep Bass", listOf(7f, 6.5f, 5.5f, 3.5f, 1.5f, 0f, 0f, 0f, 0f, 0f)),
    ROCK("rock", "Rock", listOf(4f, 3f, 1.5f, -1f, -1.5f, 1f, 3f, 4.5f, 5f, 5f)),
    METAL("metal", "Metal", listOf(6f, 5f, 2f, -1f, -2.5f, 0f, 2.5f, 5f, 6.5f, 6f)),
    POP("pop", "Pop", listOf(-1f, 0.5f, 2.5f, 4f, 3f, 1f, 0f, -1f, -1.5f, -1.5f)),
    JAZZ("jazz", "Jazz", listOf(3f, 2f, 1f, 2f, -1.5f, -1.5f, 0f, 1f, 2.5f, 3.5f)),
    VOCAL("vocal", "Vocal", listOf(-3f, -3.5f, -3f, -1.5f, 1.5f, 4f, 4.5f, 3.5f, 2f, 1f)),
    CLASSICAL("classical", "Classical", listOf(4f, 3f, 1f, 1.5f, 0f, 0f, 0f, 2f, 3.5f, 4.5f)),
    ELECTRONIC("electronic", "Electronic", listOf(6f, 5f, 3f, 1f, -0.5f, 1.5f, 1f, 3f, 5.5f, 6.5f)),
    HIP_HOP("hip_hop", "Hip-Hop", listOf(6.5f, 5.5f, 3f, 1f, -1.5f, -1f, 0.5f, 1.5f, 3f, 4f)),
    LO_FI("lo_fi", "Lo-Fi", listOf(3.5f, 2.5f, 1f, -1f, -2f, -2.5f, -1f, 0f, 1.5f, 2.5f)),
    GAMING("gaming", "Gaming", listOf(5f, 4f, 2.5f, 1f, 0.5f, 2f, 3.5f, 5f, 6f, 6f)),
    PODCAST("podcast", "Podcast", listOf(-2.5f, -2f, 0f, 2f, 3.5f, 4.5f, 4f, 2.5f, 0f, -2f)),
    CUSTOM("custom", "Custom", emptyList());

    companion object {
        fun byId(id: String?): EqualizerPreset? = entries.firstOrNull { it.id == id }
    }
}

object EqualizerPresetEngine {

    /** Переводит дБ в milliBel — единицу, которую требует системный эффект. */
    fun toMilliBel(db: Float): Int = (db * 100f).roundToInt()

    /**
     * Проецирует профиль пресета на реальные полосы устройства.
     * Интерполяция идёт по логарифмической шкале частоты, поэтому на пятиполосном
     * и десятиполосном эффекте пресет звучит одинаково по форме.
     */
    fun mapGains(
        centerFrequenciesHz: List<Int>,
        preset: EqualizerPreset
    ): List<Int> {
        if (centerFrequenciesHz.isEmpty()) return emptyList()
        val profile = preset.gainsDb
        if (profile.isEmpty()) return List(centerFrequenciesHz.size) { 0 }

        return centerFrequenciesHz.map { frequencyHz ->
            val gainDb = interpolateGain(frequencyHz.toFloat(), STANDARD_TEN_BAND_FREQUENCIES_HZ, profile)
            toMilliBel(gainDb)
        }
    }

    /** Усредняет профиль до пяти полос для режима 5 полос. */
    fun mapGainsFiveBand(centerFrequenciesHz: List<Int>, preset: EqualizerPreset): List<Int> {
        if (centerFrequenciesHz.size >= 10) {
            val groups = listOf(0..1, 2..3, 4..5, 6..7, 8..9)
            val gains = groups.map { range ->
                preset.gainsDb.slice(range).average().toFloat()
            }
            return interpolateToBands(centerFrequenciesHz, FIVE_BAND_FREQUENCIES_HZ, gains)
        }
        return mapGains(centerFrequenciesHz, preset)
    }

    /** Ограничивает уровень диапазоном, который поддерживает устройство. */
    fun clamp(levelsMb: List<Int>, minMb: Int, maxMb: Int): List<Int> =
        levelsMb.map { it.coerceIn(minMb, maxMb) }

    /** Защита от цифрового клиппинга: предусиление не превышает +6 дБ. */
    fun preampMb(preset: EqualizerPreset, minMb: Int, maxMb: Int): Int {
        val peakDb = preset.gainsDb.maxOrZero()
        val preampDb = (peakDb - 6f).coerceAtLeast(0f)
        return toMilliBel(preampDb).coerceIn(minMb, maxMb)
    }

    fun isFlat(levelsMb: List<Int>, toleranceMb: Int = 25): Boolean =
        levelsMb.all { kotlin.math.abs(it) <= toleranceMb }

    private val FIVE_BAND_FREQUENCIES_HZ = listOf(62, 250, 1000, 4000, 16000)

    private fun List<Float>.maxOrZero(): Float = if (isEmpty()) 0f else max()

    private fun interpolateGain(
        frequencyHz: Float,
        profileFrequenciesHz: List<Int>,
        profileGainsDb: List<Float>
    ): Float {
        if (frequencyHz <= 0f) return profileGainsDb.first()
        val target = log2(frequencyHz)
        val points = profileFrequenciesHz.indices.map { index ->
            log2(profileFrequenciesHz[index].toFloat()) to profileGainsDb[index]
        }
        val first = points.first()
        val last = points.last()
        if (target <= first.first) return first.second
        if (target >= last.first) return last.second
        for (index in 0 until points.size - 1) {
            val (f0, g0) = points[index]
            val (f1, g1) = points[index + 1]
            if (target in f0..f1) {
                val span = (f1 - f0).takeIf { it > 1e-6f } ?: 1e-6f
                val fraction = (target - f0) / span
                return g0 + (g1 - g0) * fraction
            }
        }
        return profileGainsDb.last()
    }

    private fun interpolateToBands(
        centerFrequenciesHz: List<Int>,
        sourceFrequenciesHz: List<Int>,
        sourceGainsDb: List<Float>
    ): List<Int> = centerFrequenciesHz.map { frequencyHz ->
        toMilliBel(interpolateGain(frequencyHz.toFloat(), sourceFrequenciesHz, sourceGainsDb))
    }

    private fun log2(value: Float): Float = (ln(value.toDouble()) / ln(2.0)).toFloat()

    /** Применяет пресет к уже известным полосам устройства. */
    fun applyTo(
        centerFrequenciesHz: List<Int>,
        preset: EqualizerPreset,
        mode: EqualizerBandMode,
        minMb: Int,
        maxMb: Int
    ): List<Int> {
        val raw = when (mode) {
            EqualizerBandMode.FIVE -> mapGainsFiveBand(centerFrequenciesHz, preset)
            EqualizerBandMode.TEN -> mapGains(centerFrequenciesHz, preset)
        }
        return clamp(raw, minMb, maxMb)
    }

    /** Плавный переход между пресетами для избежания щелчков. */
    fun crossfadeGains(fromMb: List<Int>, toMb: List<Int>, fraction: Float): List<Int> {
        if (fromMb.size != toMb.size) return toMb
        val t = fraction.coerceIn(0f, 1f)
        return fromMb.indices.map { index ->
            (fromMb[index] + (toMb[index] - fromMb[index]) * t).roundToInt()
        }
    }
}
