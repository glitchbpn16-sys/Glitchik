package com.glitchik.app.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import com.glitchik.app.AudioMoodFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

@OptIn(UnstableApi::class)
class MoodAudioProcessorTest {

    @Test
    fun pcmPassThroughIsByteIdenticalAndEmitsSpectralFeatures() {
        val features = mutableListOf<AudioMoodFeatures>()
        val processor = MoodAudioProcessor { features += it }
        val sampleRate = 48_000
        val frameCount = sampleRate * 2
        val input = ByteBuffer.allocate(frameCount * 2 * Short.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())

        repeat(frameCount) { frame ->
            val value = (sin(2.0 * PI * 440.0 * frame / sampleRate) * 12_000.0)
                .toInt()
                .toShort()
            input.putShort(value)
            input.putShort(value)
        }

        val expectedBytes = input.array().clone()
        input.flip()

        val format = AudioProcessor.AudioFormat(
            sampleRate,
            /* channelCount = */ 2,
            C.ENCODING_PCM_16BIT
        )
        assertEquals(format, processor.configure(format))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)

        processor.queueInput(input)

        val output = processor.output
        val actualBytes = ByteArray(output.remaining())
        output.get(actualBytes)

        assertTrue("PCM output must remain byte-identical", expectedBytes.contentEquals(actualBytes))
        assertTrue("A two-second input should emit several feature windows", features.size >= 3)

        val rmsValues = features.mapNotNull { it.rmsEnergy }
        assertTrue("RMS must be positive for a sine wave", rmsValues.all { it in 0.20f..0.40f })

        val spectralCentroids = features.mapNotNull { it.spectralCentroidHz }.filter { it > 0f }
        assertTrue("A 440 Hz sine wave should produce spectral centroid data", spectralCentroids.isNotEmpty())
        val median = spectralCentroids.sorted()[spectralCentroids.size / 2]
        assertTrue("Centroid should be close to the generated 440 Hz tone: $median", median in 300f..600f)
    }
}
