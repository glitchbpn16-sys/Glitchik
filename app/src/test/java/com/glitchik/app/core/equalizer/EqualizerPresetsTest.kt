package com.glitchik.app.core.equalizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerPresetsTest {

    private val tenBands = STANDARD_TEN_BAND_FREQUENCIES_HZ

    @Test
    fun flatPresetKeepsAllBandsAtZero() {
        val levels = EqualizerPresetEngine.mapGains(tenBands, EqualizerPreset.FLAT)
        assertEquals(tenBands.size, levels.size)
        assertTrue(levels.all { it == 0 })
    }

    @Test
    fun bassBoostRaisesLowBandsOnly() {
        val levels = EqualizerPresetEngine.mapGains(tenBands, EqualizerPreset.BASS_BOOST)
        assertTrue(levels.first() > 0)
        assertTrue(levels.last() <= 0)
    }

    @Test
    fun gainsAreClampedToDeviceRange() {
        val levels = EqualizerPresetEngine.clamp(
            levelsMb = listOf(-99_999, 0, 99_999),
            minMb = -1500,
            maxMb = 1500
        )
        assertEquals(listOf(-1500, 0, 1500), levels)
    }

    @Test
    fun fiveBandModeMapsToDeviceBandCount() {
        val tenBandLevels = EqualizerPresetEngine.mapGainsFiveBand(tenBands, EqualizerPreset.ROCK)
        assertEquals(tenBands.size, tenBandLevels.size)

        val fiveBandLevels = EqualizerPresetEngine.mapGainsFiveBand(
            listOf(62, 250, 1000, 4000, 16000),
            EqualizerPreset.ROCK
        )
        assertEquals(5, fiveBandLevels.size)
    }

    @Test
    fun applyToProducesOneLevelPerBand() {
        val levels = EqualizerPresetEngine.applyTo(
            centerFrequenciesHz = tenBands,
            preset = EqualizerPreset.VOCAL,
            mode = EqualizerBandMode.TEN,
            minMb = -1500,
            maxMb = 1500
        )
        assertEquals(tenBands.size, levels.size)
    }

    @Test
    fun crossfadeStaysInsideRange() {
        val from = listOf(0, 1000, -1000)
        val to = listOf(1000, -1000, 500)
        val middle = EqualizerPresetEngine.crossfadeGains(from, to, 0.5f)
        assertEquals(listOf(500, 0, -250), middle)
    }

    @Test
    fun preampProtectsAgainstClipping() {
        val preamp = EqualizerPresetEngine.preampMb(
            preset = EqualizerPreset.DEEP_BASS,
            minMb = -1500,
            maxMb = 1500
        )
        assertTrue(preamp in -1500..1500)
        assertTrue(preamp >= 0)
    }

    @Test
    fun customPresetHasNoProfile() {
        assertTrue(EqualizerPreset.CUSTOM.gainsDb.isEmpty())
    }

    @Test
    fun presetByIdResolvesKnownId() {
        assertEquals(EqualizerPreset.LO_FI, EqualizerPreset.byId("lo_fi"))
    }
}
