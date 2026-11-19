package com.glitchik.app.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.glitchik.app.AudioMoodFeatures
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Passive, in-line PCM observer. It copies audio bytes unchanged to ExoPlayer's sink
 * and keeps only short-lived aggregate features (RMS + spectral centroid).
 *
 * It never stores samples, records microphone input, or uploads audio.
 */
@UnstableApi
class MoodAudioProcessor(
    private val onFeatures: (AudioMoodFeatures) -> Unit
) : BaseAudioProcessor() {
    private var sampleRateHz = 0
    private var channelCount = 0
    private var encoding = C.ENCODING_INVALID

    private val window = FloatArray(FFT_SIZE)
    private val real = FloatArray(FFT_SIZE)
    private val imaginary = FloatArray(FFT_SIZE)
    private var windowPosition = 0
    private var decimationCounter = 0
    private var squareSum = 0.0
    private var sampleCount = 0L
    private var samplesSincePublish = 0L
    private var centroidSum = 0.0
    private var centroidFrames = 0
    private var lastPublishNanos = System.nanoTime()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        sampleRateHz = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding
        return if (
            encoding == C.ENCODING_PCM_16BIT &&
            sampleRateHz > 0 &&
            channelCount > 0
        ) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (encoding == C.ENCODING_PCM_16BIT && channelCount > 0) {
            val sampleView = inputBuffer.duplicate()
                .order(ByteOrder.nativeOrder())
                .asShortBuffer()

            while (sampleView.remaining() >= channelCount) {
                var mono = 0f
                repeat(channelCount) {
                    mono += sampleView.get().toFloat() / 32768f
                }
                analyseSample((mono / channelCount).coerceIn(-1f, 1f))
            }
        }

        // Pass the original PCM through unchanged.
        val output = replaceOutputBuffer(inputBuffer.remaining())
        output.put(inputBuffer)
        output.flip()
    }

    private fun analyseSample(sample: Float) {
        squareSum += sample.toDouble() * sample.toDouble()
        sampleCount++
        samplesSincePublish++
        if (decimationCounter == 0) {
            window[windowPosition++] = sample
            if (windowPosition == FFT_SIZE) {
                centroidSum += calculateSpectralCentroid()
                centroidFrames++
                windowPosition = 0
            }
        }
        decimationCounter = (decimationCounter + 1) % FFT_DECIMATION

        val publishIntervalSamples = (sampleRateHz / 2).coerceAtLeast(1)
        if (samplesSincePublish >= publishIntervalSamples && sampleCount > 0L) {
            val rms = sqrt(squareSum / sampleCount).toFloat().coerceIn(0f, 1f)
            val centroid = if (centroidFrames > 0) {
                (centroidSum / centroidFrames).toFloat().coerceAtLeast(0f)
            } else {
                0f
            }
            onFeatures(
                AudioMoodFeatures(
                    tempoBpm = null,
                    rmsEnergy = rms,
                    spectralCentroidHz = centroid,
                    vocalPresence = null
                )
            )
            squareSum = 0.0
            sampleCount = 0L
            centroidSum = 0.0
            centroidFrames = 0
            samplesSincePublish = 0L
        }
    }

    /** Hann-windowed radix-2 FFT. Only aggregate spectral brightness is retained. */
    private fun calculateSpectralCentroid(): Double {
        for (i in 0 until FFT_SIZE) {
            val hann = 0.5f - 0.5f * cos((2.0 * PI * i / (FFT_SIZE - 1)).toFloat())
            real[i] = window[i] * hann
            imaginary[i] = 0f
        }

        var j = 0
        for (i in 1 until FFT_SIZE) {
            var bit = FFT_SIZE shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val r = real[i]; real[i] = real[j]; real[j] = r
                val im = imaginary[i]; imaginary[i] = imaginary[j]; imaginary[j] = im
            }
        }

        var blockSize = 2
        while (blockSize <= FFT_SIZE) {
            val angle = -2.0 * PI / blockSize
            val stepReal = cos(angle).toFloat()
            val stepImaginary = sin(angle).toFloat()
            val half = blockSize shr 1
            var blockStart = 0
            while (blockStart < FFT_SIZE) {
                var twiddleReal = 1f
                var twiddleImaginary = 0f
                for (offset in 0 until half) {
                    val even = blockStart + offset
                    val odd = even + half
                    val oddReal = real[odd] * twiddleReal - imaginary[odd] * twiddleImaginary
                    val oddImaginary = real[odd] * twiddleImaginary + imaginary[odd] * twiddleReal

                    real[odd] = real[even] - oddReal
                    imaginary[odd] = imaginary[even] - oddImaginary
                    real[even] += oddReal
                    imaginary[even] += oddImaginary

                    val nextReal = twiddleReal * stepReal - twiddleImaginary * stepImaginary
                    twiddleImaginary = twiddleReal * stepImaginary + twiddleImaginary * stepReal
                    twiddleReal = nextReal
                }
                blockStart += blockSize
            }
            blockSize = blockSize shl 1
        }

        var magnitudeSum = 0.0
        var weightedMagnitude = 0.0
        for (bin in 1 until FFT_SIZE / 2) {
            val magnitude = sqrt(
                real[bin].toDouble() * real[bin].toDouble() +
                    imaginary[bin].toDouble() * imaginary[bin].toDouble()
            )
            val frequencyHz = bin.toDouble() * (sampleRateHz / FFT_DECIMATION) / FFT_SIZE
            magnitudeSum += magnitude
            weightedMagnitude += frequencyHz * magnitude
        }
        return if (magnitudeSum > 1e-9) weightedMagnitude / magnitudeSum else 0.0
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        resetWindow()
    }

    override fun onReset() {
        resetWindow()
        sampleRateHz = 0
        channelCount = 0
        encoding = C.ENCODING_INVALID
    }

    private fun resetWindow() {
        windowPosition = 0
        decimationCounter = 0
        squareSum = 0.0
        sampleCount = 0L
        samplesSincePublish = 0L
        centroidSum = 0.0
        centroidFrames = 0
        lastPublishNanos = System.nanoTime()
    }

    private companion object {
        const val FFT_SIZE = 256
        const val FFT_DECIMATION = 4
    }
}
