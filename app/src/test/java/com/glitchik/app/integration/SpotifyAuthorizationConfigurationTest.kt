package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyAuthorizationConfigurationTest {
    @Test
    fun requestsEveryRequiredSpotifyPermissionIncludingSdkStreaming() {
        val scopes = SPOTIFY_REQUESTED_SCOPES.split(Regex("\\s+")).toSet()

        val required = setOf(
            "user-read-private",
            "user-read-email",
            "user-library-read",
            "playlist-read-private",
            "playlist-read-collaborative",
            "user-read-playback-state",
            "user-modify-playback-state",
            "user-read-recently-played",
            "streaming"
        )

        assertTrue("Missing scopes: ${required - scopes}", scopes.containsAll(required))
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
