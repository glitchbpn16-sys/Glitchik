package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignPresetCatalogTest {
    @Test
    fun keepsAtLeastSeventyIndependentPresets() {
        assertTrue(
            "Expected the full multi-style catalogue, found ${DesignVisualPreset.entries.size}",
            DesignVisualPreset.entries.size >= 70
        )
    }

    @Test
    fun everyPresetHasAUniqueReadableNameAndDescription() {
        val presets = DesignVisualPreset.entries
        assertEquals(presets.size, presets.map { it.title }.distinct().size)
        assertTrue(presets.all { it.title.isNotBlank() && it.description.isNotBlank() })
    }

    @Test
    fun expressiveAndGlassRemainSeparatePresets() {
        assertTrue(DesignVisualPreset.MATERIAL3_EXPRESSIVE.isExpressive)
        assertTrue(DesignVisualPreset.LIQUID_GLASS.isGlass)
        assertTrue(DesignVisualPreset.MATERIAL3_EXPRESSIVE != DesignVisualPreset.LIQUID_GLASS)
    }
}
