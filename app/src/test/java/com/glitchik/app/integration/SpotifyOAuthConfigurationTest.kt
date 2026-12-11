package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyOAuthConfigurationTest {
    @Test
    fun requestsEveryRequiredSpotifyPermission() {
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
        assertEquals(expected, SPOTIFY_REQUIRED_SCOPES)
        assertEquals(expected, SPOTIFY_REQUESTED_SCOPES.split(Regex("\\s+")).toSet())
    }

    @Test
    fun reportsOnlyPermissionsThatWereNotGranted() {
        assertTrue(spotifyMissingRequiredScopes(SPOTIFY_REQUESTED_SCOPES).isEmpty())
        assertEquals(
            setOf("user-library-read"),
            spotifyMissingRequiredScopes(
                "user-read-private user-read-email playlist-read-private " +
                    "playlist-read-collaborative playlist-modify-private playlist-modify-public " +
                    "user-read-playback-state user-modify-playback-state user-read-recently-played user-top-read"
            )
        )
    }

    @Test
    fun usesTheRegisteredNativeRedirectUri() {
        assertEquals("com.glitchik.app://spotify/callback", SpotifyOAuthClient.REDIRECT_URI)
    }
}
