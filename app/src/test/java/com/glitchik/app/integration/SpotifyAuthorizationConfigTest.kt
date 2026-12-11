package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyAuthorizationConfigTest {
    @Test
    fun requestsEveryDeclaredProfileLibraryAndPlaybackScope() {
        val requested = SPOTIFY_REQUESTED_SCOPES.split(Regex("\\s+")).toSet()
        assertTrue(
            requested.containsAll(
                setOf(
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
            )
        )
    }

    @Test
    fun androidManifestCallbackRouteAndOAuthRedirectAreIdentical() {
        assertEquals(
            "com.glitchik.app://spotify/callback",
            SpotifyOAuthClient.REDIRECT_URI
        )
        val payload = parseSpotifyRedirectPayload(
            SpotifyOAuthClient.REDIRECT_URI + "?code=authorization-code&state=state-token"
        )
        assertEquals("authorization-code", payload?.code)
        assertEquals("state-token", payload?.state)
    }
}
