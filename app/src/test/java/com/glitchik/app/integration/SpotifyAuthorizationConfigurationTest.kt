package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyAuthorizationConfigurationTest {
    @Test
    fun requestsTheLeastPrivilegeScopesForTheNativeSpotifyWebApiClient() {
        val expected = setOf(
            "user-read-private",
            "user-read-email",
            "user-library-read",
            "playlist-read-private",
            "playlist-read-collaborative",
            "playlist-modify-private",
            "playlist-modify-public",
            "user-read-playback-state",
            "user-modify-playback-state",
            "user-read-recently-played",
            "user-top-read"
        )
        val scopes = SPOTIFY_REQUESTED_SCOPES.split(Regex("\\s+")).toSet()
        assertEquals(expected, scopes)
        assertEquals(expected, SPOTIFY_REQUIRED_SCOPES)
        assertTrue("The native Connect app must not request the Web Playback SDK scope.", "streaming" !in scopes)
    }

    @Test
    fun configuredRedirectUriMatchesTheAcceptedCallbackRoute() {
        val payload = parseSpotifyRedirectPayload(
            "${SpotifyOAuthClient.REDIRECT_URI}?code=authorization-code&state=expected-state"
        )

        assertEquals("authorization-code", payload?.code)
        assertEquals("expected-state", payload?.state)
    }
}
