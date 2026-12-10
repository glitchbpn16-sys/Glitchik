package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyRedirectPolicyTest {
    @Test
    fun acceptsOnlyTheRegisteredGlitchikCallbackRoute() {
        assertNull(parseSpotifyRedirectPayload("http://127.0.0.1:5588/login?code=x&state=y"))
        assertNull(parseSpotifyRedirectPayload("com.glitchik.app://soundcloud/callback?code=x&state=y"))
        assertNull(parseSpotifyRedirectPayload("com.glitchik.app://spotify/other?code=x&state=y"))
    }

    @Test
    fun extractsEncodedAuthorizationParameters() {
        val payload = parseSpotifyRedirectPayload(
            "com.glitchik.app://spotify/callback?code=auth%2Bcode&state=random-state"
        )

        assertEquals("auth+code", payload?.code)
        assertEquals("random-state", payload?.state)
        assertNull(payload?.error)
    }

    @Test
    fun extractsProviderDenialWithoutTreatingItAsASuccess() {
        val payload = parseSpotifyRedirectPayload(
            "com.glitchik.app://spotify/callback?error=access_denied&state=random-state"
        )

        assertNull(payload?.code)
        assertEquals("access_denied", payload?.error)
        assertEquals("random-state", payload?.state)
    }

    @Test
    fun rejectsDuplicateAndUnrelatedCallbackParameters() {
        assertNull(parseSpotifyRedirectPayload("com.glitchik.app://spotify/callback?code=a&code=b&state=s"))
        assertNull(parseSpotifyRedirectPayload("com.glitchik.app://spotify/callback?state=only"))
        assertNull(parseSpotifyRedirectPayload("com.glitchik.app://spotify/callback?code=x&state=y#fragment"))
    }

    @Test
    fun comparesOAuthStateWithoutAcceptingEmptyOrMismatchedValues() {
        assertTrue(spotifyOAuthStateMatches("expected", "expected"))
        assertFalse(spotifyOAuthStateMatches("expected", "other"))
        assertFalse(spotifyOAuthStateMatches("", ""))
        assertFalse(spotifyOAuthStateMatches("expected", ""))
    }
}
