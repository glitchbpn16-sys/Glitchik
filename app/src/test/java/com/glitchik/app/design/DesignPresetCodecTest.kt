package com.glitchik.app.design

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DesignPresetCodecTest {
    private val sample = DesignSettingsSnapshot(
        visualPreset = "LIQUID_GLASS",
        accent = "VIOLET",
        surface = "GLASS",
        miniPlacement = "TOP",
        playerStyle = "NEON_TOKYO",
        cornerFactor = 1.35f,
        surfaceAlpha = 0.8f,
        mascotEnabled = true,
        mascotVolume = 0.7f,
        mascotChattiness = 0.4f
    )

    private val fallback = DesignSettingsSnapshot(
        visualPreset = "MATERIAL3_EXPRESSIVE",
        accent = "ROSE",
        surface = "SOFT",
        miniPlacement = "BOTTOM",
        playerStyle = "GLITCHIK",
        cornerFactor = 1f,
        surfaceAlpha = 1f,
        mascotEnabled = true,
        mascotVolume = 0.9f,
        mascotChattiness = 0.6f
    )

    @Test
    fun roundTripPreservesEverything() {
        val encoded = DesignPresetCodec.encode(sample)
        val decoded = DesignPresetCodec.snapshotFrom(DesignPresetCodec.decode(encoded), fallback)
        assertEquals(sample, decoded)
    }

    @Test
    fun garbageFallsBackToDefaults() {
        val decoded = DesignPresetCodec.snapshotFrom(DesignPresetCodec.decode(";;;=="), fallback)
        assertEquals(fallback, decoded)
        val empty = DesignPresetCodec.snapshotFrom(DesignPresetCodec.decode(""), fallback)
        assertEquals(fallback, empty)
    }

    @Test
    fun numericValuesAreClamped() {
        val decoded = DesignPresetCodec.snapshotFrom(
            DesignPresetCodec.decode("corner=99;alpha=0;mascot_vol=5"),
            fallback
        )
        assertEquals(2f, decoded.cornerFactor)
        assertEquals(0.2f, decoded.surfaceAlpha)
        assertEquals(1f, decoded.mascotVolume)
    }

    @Test
    fun partialImportKeepsOtherSettings() {
        val decoded = DesignPresetCodec.snapshotFrom(
            DesignPresetCodec.decode("style=SUNSET;mascot_on=0"),
            sample
        )
        assertEquals("SUNSET", decoded.playerStyle)
        assertEquals(false, decoded.mascotEnabled)
        assertEquals(sample.accent, decoded.accent)
    }
}
