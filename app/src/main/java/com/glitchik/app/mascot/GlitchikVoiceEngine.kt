package com.glitchik.app.mascot

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Режимы голоса Глитчика. Параметры задают высоту, смещение формант и яркость,
 * а не выбирают готовый сэмпл: звук синтезируется процедурно.
 */
enum class VoicePreset(
    val id: String,
    val title: String,
    val pitch: Float,
    val formant: Float,
    val brightness: Float
) {
    GLITCH("glitch", "Glitch Voice", 1.15f, 1.00f, 0.70f),
    BUBBLE("bubble", "Bubble", 1.35f, 1.20f, 0.55f),
    ANIME("anime", "Anime", 1.50f, 1.35f, 0.80f),
    PIXEL("pixel", "Pixel", 0.90f, 0.85f, 0.90f),
    RETRO("retro", "Retro", 0.80f, 0.75f, 0.60f),
    SYNTH("synth", "Synth", 1.00f, 1.00f, 1.00f),
    ROBOT("robot", "Robot", 0.65f, 0.60f, 0.90f),
    SOFT("soft", "Soft", 1.25f, 1.15f, 0.40f),
    WHISPER("whisper", "Whisper", 1.30f, 1.05f, 0.25f),
    SPEECH("speech", "Speech", 1.05f, 1.00f, 0.65f),
    SILENT("silent", "Silent", 1.00f, 1.00f, 0.00f);

    companion object {
        fun byId(id: String?): VoicePreset = entries.firstOrNull { it.id == id } ?: GLITCH
    }
}

/**
 * Собственный голосовой движок Глитчика.
 *
 * Использует AudioTrack и процедурный синтез PCM: гласные собираются из
 * гармоник через две формантные огибающие, добавляются вибрато, мягкая
 * огибающая и небольшая случайная вариативность. Это оригинальный
 * синтезированный голос, а не копия чужих записей.
 *
 * Движок не запрашивает аудиофокус и не перебивает музыку: воспроизведение
 * идёт короткими тихими всплесками с независимой громкостью.
 */
class GlitchikVoiceEngine(
    private val random: Random = Random.Default,
    private val sampleRate: Int = 44_100
) {

    private var activeTrack: AudioTrack? = null

    /** Громкость по умолчанию намеренно низкая: голос не должен мешать музыке. */
    fun speak(
        utterance: String,
        preset: VoicePreset = VoicePreset.GLITCH,
        volume: Float = DEFAULT_VOLUME,
        emotion: Float = 0.5f
    ) {
        if (preset == VoicePreset.SILENT || utterance.isBlank()) return
        val pcm = render(utterance, preset, volume, emotion.coerceIn(0f, 1f))
        if (pcm.isEmpty()) return
        play(pcm)
    }

    fun stop() {
        runCatching {
            activeTrack?.stop()
        }
        release()
    }

    fun release() {
        runCatching { activeTrack?.release() }
        activeTrack = null
    }

    private fun play(pcm: ShortArray) {
        release()
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(pcm.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuffer)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        val written = track.write(pcm, 0, pcm.size)
        if (written > 0) {
            activeTrack = track
            track.play()
        } else {
            runCatching { track.release() }
        }
    }

    /** Длительность звучания фразы — нужна, чтобы анимация рта совпадала с голосом. */
    fun speechDurationMs(utterance: String): Long {
        val syllables = syllableCount(utterance)
        return ((SYLLABLE_SECONDS + SYLLABLE_GAP_SECONDS) * syllables * 1000f).toLong() + 50L
    }

    /** Синтез короткой фразы из нескольких «слогов»-гласных. */
    fun render(utterance: String, preset: VoicePreset, volume: Float, emotion: Float): ShortArray {
        val syllables = syllableCount(utterance)
        val syllableSamples = (sampleRate * SYLLABLE_SECONDS).toInt()
        val gapSamples = (sampleRate * SYLLABLE_GAP_SECONDS).toInt()
        val total = (syllableSamples + gapSamples) * syllables + sampleRate / 20
        val output = ShortArray(total)

        val f0 = BASE_PITCH * preset.pitch * (1f + (emotion - 0.5f) * 0.18f)
        var offset = 0
        for (syllable in 0 until syllables) {
            val vowelShift = VOWEL_SHIFTS[syllable % VOWEL_SHIFTS.size]
            renderSyllable(
                output = output,
                offset = offset,
                count = syllableSamples,
                f0 = f0 * vowelShift,
                preset = preset,
                volume = volume,
                emotion = emotion
            )
            offset += syllableSamples + gapSamples
        }
        return output
    }

    private fun renderSyllable(
        output: ShortArray,
        offset: Int,
        count: Int,
        f0: Float,
        preset: VoicePreset,
        volume: Float,
        emotion: Float
    ) {
        val vibratoRate = 5.5f + emotion * 4f
        val vibratoDepth = 0.012f + emotion * 0.02f
        val formant1 = 620f * preset.formant
        val formant2 = 1450f * preset.formant
        val brightness = preset.brightness

        for (index in 0 until count) {
            val globalIndex = offset + index
            if (globalIndex >= output.size) break
            val t = index.toFloat() / sampleRate
            val envelope = envelope(index.toFloat() / count)
            val vibrato = 1f + vibratoDepth * sin(2f * PI.toFloat() * vibratoRate * t)
            val frequency = f0 * vibrato * (1f + (random.nextFloat() - 0.5f) * 0.004f)

            var sample = 0f
            val harmonics = 18
            for (harmonic in 1..harmonics) {
                val harmonicFrequency = frequency * harmonic
                if (harmonicFrequency > sampleRate / 2f) break
                val formantWeight = formantWeight(harmonicFrequency, formant1, formant2)
                val harmonicAmplitude = (1f / harmonic) * (0.35f + brightness * 0.65f)
                sample += harmonicAmplitude * formantWeight * sin(2f * PI.toFloat() * harmonicFrequency * t)
            }

            // Лёгкий цифровой оттенок: кольцевая модуляция высокой гармоникой.
            if (preset == VoicePreset.GLITCH || preset == VoicePreset.PIXEL || preset == VoicePreset.ROBOT) {
                sample *= 0.78f + 0.22f * sin(2f * PI.toFloat() * 1_700f * t)
            }
            if (preset == VoicePreset.RETRO || preset == VoicePreset.PIXEL) {
                sample = quantize(sample, 24)
            }

            val amplitude = (volume * envelope * 0.9f).coerceIn(0f, 1f)
            output[globalIndex] = (sample * amplitude * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Две формантные огибающие придают гласному характер без использования сэмплов. */
    private fun formantWeight(frequency: Float, formant1: Float, formant2: Float): Float {
        val w1 = resonance(frequency, formant1, 130f)
        val w2 = resonance(frequency, formant2, 190f)
        return (0.65f * w1 + 0.35f * w2).coerceIn(0.05f, 1.4f)
    }

    private fun resonance(frequency: Float, center: Float, bandwidth: Float): Float {
        val normalized = (frequency - center) / bandwidth
        return exp(-normalized * normalized)
    }

    /** Мягкая огибающая слога: короткая атака и плавное затухание без щелчков. */
    private fun envelope(fraction: Float): Float {
        if (fraction <= 0f) return 0f
        if (fraction >= 1f) return 0f
        val attack = (fraction / 0.12f).coerceAtMost(1f)
        val release = ((1f - fraction) / 0.30f).coerceAtMost(1f)
        return min(attack, release).coerceIn(0f, 1f)
    }

    private fun quantize(value: Float, levels: Int): Float {
        val step = 2f / levels
        return (kotlin.math.round(value / step) * step).coerceIn(-1f, 1f)
    }

    private fun syllableCount(utterance: String): Int {
        val vowels = utterance.count { it.lowercaseChar() in "аеёиоуыэюяaeiouy" }
        return (vowels / 2 + 1).coerceIn(1, 12)
    }

    companion object {
        const val DEFAULT_VOLUME = 0.5f
        const val SYLLABLE_SECONDS = 0.16f
        const val SYLLABLE_GAP_SECONDS = 0.03f
        const val BASE_PITCH = 260f
        val VOWEL_SHIFTS = floatArrayOf(1.00f, 1.12f, 0.92f, 1.24f, 0.86f, 1.08f)
    }
}
