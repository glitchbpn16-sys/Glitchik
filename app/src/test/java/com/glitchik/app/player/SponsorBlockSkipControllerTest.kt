package com.glitchik.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SponsorBlockSkipControllerTest {
    @Test
    fun skipsOnlyConfiguredNonMusicSegmentsOnce() {
        val controller = SponsorBlockSkipController()
        controller.setSegments(
            listOf(
                SponsorBlockRange(10_000L, 15_000L, "sponsor"),
                SponsorBlockRange(20_000L, 25_000L, "music_offtopic")
            )
        )
        assertEquals(15_000L, controller.targetAt(11_000L))
        assertNull(controller.targetAt(12_000L))
        assertNull(controller.targetAt(21_000L))
    }
}
