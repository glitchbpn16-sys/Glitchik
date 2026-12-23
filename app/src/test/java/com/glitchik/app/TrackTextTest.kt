package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackTextTest {

    @Test
    fun `normalize removes punctuation spaces and case`() {
        assertEquals("thebeatles", normalizeTrackText("The Beatles!"))
        assertEquals("acdc", normalizeTrackText("AC/DC"))
        assertEquals("кино", normalizeTrackText("Кино "))
    }

    @Test
    fun `exact and substring artist matches`() {
        assertTrue(catalogArtistMatches("The Beatles", listOf("Beatles")))
        assertTrue(catalogArtistMatches("Queen", listOf("King Queen")))
        assertTrue(catalogArtistMatches("Артист", listOf("артист")))
    }

    @Test
    fun `blank local artist never matches`() {
        // Regression: "".contains("") semantics used to match any catalog artist.
        assertFalse(catalogArtistMatches("", listOf("Beatles")))
        assertFalse(catalogArtistMatches("   ", listOf("Beatles")))
    }

    @Test
    fun `blank catalog artists never match`() {
        assertFalse(catalogArtistMatches("Queen", listOf("")))
        assertFalse(catalogArtistMatches("Queen", listOf("  ", ",")))
        assertFalse(catalogArtistMatches("Queen", emptyList()))
    }

    @Test
    fun `unrelated artists do not match`() {
        assertFalse(catalogArtistMatches("Queen", listOf("ABBA")))
    }
}
