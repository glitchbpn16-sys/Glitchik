package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyRecentlyPlayedRateLimitTest {
    @Test
    fun identifiesQuotaExceededInSpotifyErrorReason() {
        assertTrue(
            spotifyIsQuotaExceeded(
                """{"error":{"status":429,"message":"Quota exceeded","reason":"QUOTA_EXCEEDED"}}"""
            )
        )
    }

    @Test
    fun recognizesTopLevelQuotaReason() {
        assertTrue(spotifyIsQuotaExceeded("""{"reason":"QUOTA_EXCEEDED"}"""))
    }

    @Test
    fun doesNotTreatOrdinaryRateLimitsAsQuotaExhaustion() {
        assertFalse(
            spotifyIsQuotaExceeded(
                """{"error":{"status":429,"message":"Slow down","reason":"RATE_LIMITED"}}"""
            )
        )
        assertFalse(spotifyIsQuotaExceeded("""{"error":{"status":429}}"""))
        assertFalse(spotifyIsQuotaExceeded("not-json"))
    }
}

    @Test
    fun usesShortAutomaticRetryDelayWhenServerHeaderIsMissing() {
        assertEquals(2L, spotifyAutomaticRetryDelaySeconds(null))
    }

    @Test
    fun respectsReasonableRetryAfterValues() {
        assertEquals(8L, spotifyAutomaticRetryDelaySeconds(8L))
    }

    @Test
    fun refusesToHoldTheScreenForLongRetryAfterValues() {
        assertEquals(null, spotifyAutomaticRetryDelaySeconds(3_600L))
    }

    @Test
    fun clampsInvalidRetryAfterValuesToOneSecond() {
        assertEquals(1L, spotifyAutomaticRetryDelaySeconds(0L))
        assertEquals(1L, spotifyAutomaticRetryDelaySeconds(-5L))
    }
}
