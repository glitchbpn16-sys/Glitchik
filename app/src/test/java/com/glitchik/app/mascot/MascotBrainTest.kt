package com.glitchik.app.mascot

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MascotBrainTest {
    @Test
    fun everyEventHasRussianPhrases() {
        for (event in MascotEvent.entries) {
            for (seed in 0..7) {
                val phrase = MascotBrain.phrase(event, seed)
                assertTrue(phrase.isNotBlank(), "empty phrase for $event seed $seed")
                assertTrue(phrase.any { it in 'а'..'я' || it in 'А'..'Я' }, "phrase not Russian: $phrase")
            }
        }
    }

    @Test
    fun zeroChattinessIsSilent() {
        for (event in MascotEvent.entries) {
            assertFalse(MascotBrain.shouldSpeak(event, 0f, 42), "must stay silent at 0: $event")
        }
    }

    @Test
    fun greetingSpeaksEvenWhenQuiet() {
        assertTrue(MascotBrain.shouldSpeak(MascotEvent.GREETING, 0.1f, 0))
        assertTrue(MascotBrain.shouldSpeak(MascotEvent.TAP, 0.1f, 19))
    }

    @Test
    fun moodsFollowPlaybackState() {
        assertEquals(MascotMood.DANCING, MascotBrain.moodFor(isPlaying = true))
        assertEquals(MascotMood.SLEEPY, MascotBrain.moodFor(isPlaying = false))
        assertEquals(MascotMood.THINKING, MascotBrain.moodFor(isPlaying = true, isSearching = true))
        assertEquals(MascotMood.EXCITED, MascotBrain.moodFor(isPlaying = false, isDownloading = true))
    }

    @Test
    fun nameIsBlobby() {
        assertEquals("Блобби", MascotBrain.NAME)
    }
}
