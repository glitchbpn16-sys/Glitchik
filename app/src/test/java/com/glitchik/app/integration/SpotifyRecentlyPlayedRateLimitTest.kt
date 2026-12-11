package com.glitchik.app.integration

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
