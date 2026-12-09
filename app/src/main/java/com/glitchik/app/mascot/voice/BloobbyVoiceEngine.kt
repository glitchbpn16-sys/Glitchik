package com.glitchik.app.mascot.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import com.glitchik.app.mascot.state.MascotState
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin

/**
 * Original, non-verbal Bloobby cues generated locally as short PCM tones.
 * No third-party voice, character sample, TTS model, microphone or network call is used.
 */
class BloobbyVoiceEngine(
    private val sampleRateHz: Int = DEFAULT_SAMPLE_RATE_HZ,
    initiallyMuted: Boolean = false
) : Closeable {
    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val closed = AtomicBoolean(false)
    @Volatile private var muted = initiallyMuted
    private var activeTrack: AudioTrack? = null
    private var activeRelease: Runnable? = null

    @Volatile
    var pitchScale: Float = 1f
        set(value) { field = value.coerceIn(0.75f, 1.25f) }

    @Volatile
    var tempoScale: Float = 1f
        set(value) { field = value.coerceIn(0.80f, 1.20f) }

    init {
        require(sampleRateHz in 22_050..48_000)
    }

    fun setMuted(value: Boolean) {
        muted = value
        if (value) stop()
    }

    fun isMuted(): Boolean = muted

    fun play(cue: VoiceCue) {
        if (closed.get() || muted) return
        val parameters = VoiceCueMapper.parameters(cue, pitchScale)
        val durationMs = (parameters.durationMs / tempoScale).toInt().coerceIn(60, 360)
        val pcm = synthesize(
            parameters.startFrequencyHz,
            parameters.endFrequencyHz,
            durationMs,
            parameters.gain
        )
        val bytes = pcm.size * Short.SIZE_BYTES
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRateHz)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes)
                .build()
                .also { audio ->
                    val written = audio.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                    check(written == pcm.size) { "Не удалось записать сэмпл Bloobby" }
                    audio.setVolume(parameters.gain.coerceIn(0f, MAX_GAIN))
                }
        }.getOrNull() ?: return

        synchronized(lock) {
            if (closed.get() || muted) {
                runCatching { track.release() }
                return
            }
            stopLocked()
            activeTrack = track
            val release = Runnable {
                synchronized(lock) {
                    if (activeTrack === track) {
                        activeTrack = null
                        activeRelease = null
                        runCatching { track.stop() }
                        runCatching { track.release() }
                    }
                }
            }
            activeRelease = release
            mainHandler.postDelayed(release, durationMs.toLong() + RELEASE_GRACE_MS)
            runCatching { track.play() }.onFailure {
                mainHandler.removeCallbacks(release)
                activeRelease = null
                activeTrack = null
                runCatching { track.release() }
            }
        }
    }

    fun playForState(state: MascotState) {
        VoiceCueMapper.forState(state)?.let(::play)
    }

    fun stop() {
        synchronized(lock) { stopLocked() }
    }

    private fun stopLocked() {
        activeRelease?.let(mainHandler::removeCallbacks)
        activeRelease = null
        activeTrack?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        activeTrack = null
    }

    private fun synthesize(startHz: Float, endHz: Float, durationMs: Int, gain: Float): ShortArray {
        val frameCount = (sampleRateHz.toLong() * durationMs / 1_000L).toInt().coerceAtLeast(1)
        val samples = ShortArray(frameCount)
        val start = startHz.coerceIn(100f, 2_000f)
        val end = endHz.coerceIn(100f, 2_000f)
        val amplitude = gain.coerceIn(0f, MAX_GAIN)
        var phase = 0.0

        for (index in samples.indices) {
            val progress = index.toFloat() / frameCount
            val frequency = start + (end - start) * progress
            phase += 2.0 * PI * frequency / sampleRateHz
            val envelope = minOf(
                (progress / 0.12f).coerceIn(0f, 1f),
                ((1f - progress) / 0.28f).coerceIn(0f, 1f)
            )
            val tone = sin(phase) + sin(phase * 2.01) * 0.13
            samples[index] = (tone * envelope * amplitude * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return samples
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE_HZ = 22_050
        private const val MAX_GAIN = 0.35f
        private const val RELEASE_GRACE_MS = 80L
    }
}
