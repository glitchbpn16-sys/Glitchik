package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyEmbedLinkTest {
    @Test
    fun convertsSpotifyTrackLinksIntoOfficialEmbedUrls() {
        assertEquals(
            "https://open.spotify.com/embed/track/4iV5W9uYEdYUVa79Axb7Rh",
            spotifyEmbedUrlFromLink("https://open.spotify.com/track/4iV5W9uYEdYUVa79Axb7Rh?si=share-token")
        )
    }

    @Test
    fun convertsSupportedSpotifyUrisIntoOfficialEmbedUrls() {
        assertEquals(
            "https://open.spotify.com/embed/playlist/3cEYpjA9oz9GiPac4AsH4n",
            spotifyEmbedUrlFromLink("spotify:playlist:3cEYpjA9oz9GiPac4AsH4n")
        )
    }

    @Test
    fun rejectsNonSpotifyHostsAndUnsupportedPaths() {
        assertNull(spotifyEmbedUrlFromLink("https://example.com/track/4iV5W9uYEdYUVa79Axb7Rh"))
        assertNull(spotifyEmbedUrlFromLink("http://open.spotify.com/track/4iV5W9uYEdYUVa79Axb7Rh"))
        assertNull(spotifyEmbedUrlFromLink("https://open.spotify.com/user/name"))
        assertNull(spotifyEmbedUrlFromLink("javascript:alert(1)"))
    }
}
