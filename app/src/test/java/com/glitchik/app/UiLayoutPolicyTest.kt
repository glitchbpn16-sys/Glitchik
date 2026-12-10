package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLayoutPolicyTest {
    @Test
    fun portraitPhonesKeepVerticalNowPlayingLayout() {
        assertEquals(
            PlayerLayoutMode.PORTRAIT,
            resolvePlayerLayoutMode(widthDp = 393, heightDp = 873)
        )
    }

    @Test
    fun landscapePhonesUseCompactSplitLayout() {
        assertEquals(
            PlayerLayoutMode.COMPACT_LANDSCAPE,
            resolvePlayerLayoutMode(widthDp = 640, heightDp = 360)
        )
    }

    @Test
    fun wideLandscapeDisplaysUseExpandedSplitLayout() {
        assertEquals(
            PlayerLayoutMode.EXPANDED_LANDSCAPE,
            resolvePlayerLayoutMode(widthDp = 1024, heightDp = 768)
        )
    }

    @Test
    fun brightnessIsDerivedFromTheActualBackgroundNotThePresetName() {
        assertTrue(isLightSurface(0xFFE9ECF1L))
        assertTrue(isLightSurface(0xFFF4EEDCL))
        assertFalse(isLightSurface(0xFF080C16L))
        assertFalse(isLightSurface(0xFF000000L))
    }

    @Test
    fun spotifyNowPlayingUsesDedicatedShellOnlyForSpotifyPreset() {
        assertTrue(
            shouldUseSpotifyNowPlayingShell(
                DesignVisualPreset.SPOTIFY,
                isNowPlaying = true
            )
        )
        assertFalse(
            shouldUseSpotifyNowPlayingShell(
                DesignVisualPreset.SPOTIFY,
                isNowPlaying = false
            )
        )
        assertFalse(
            shouldUseSpotifyNowPlayingShell(
                DesignVisualPreset.MATERIAL3_EXPRESSIVE,
                isNowPlaying = true
            )
        )
    }
}
