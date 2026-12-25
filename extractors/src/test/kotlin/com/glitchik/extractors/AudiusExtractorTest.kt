package com.glitchik.extractors

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AudiusExtractorTest {
    // Trimmed copy of a real discovery-provider trending payload shape.
    private val trendingJson = """
        {"data":[
          {"id":"JNXQ74Z","title":"Club Sounds Vol.17","duration":3529,"play_count":1025,
           "permalink":"/FerBronckers/club-sounds-vol17","is_streamable":true,"is_downloadable":false,"is_delete":false,
           "access":{"stream":true,"download":true},
           "artwork":{"150x150":"https://example.org/150.jpg","480x480":"https://example.org/480.jpg","1000x1000":"https://example.org/1000.jpg"},
           "stream":{"url":"https://content.example.org/track.mp3?signature=x"},
           "user":{"name":"Fer Bronckers","handle":"FerBronckers"}},
          {"id":"ZOWv4G4","title":"Trap Jumpin","duration":164,"play_count":1665,
           "permalink":"https://audius.co/rxphy/trap-jumpin","is_streamable":true,"is_downloadable":true,
           "access":{"stream":true,"download":true},
           "artwork":{"480x480":"https://example.org/trap.jpg"},
           "download":{"url":"https://content.example.org/download.mp3"},
           "user":{"name":"RXPHY","handle":"rxphy"}}
        ]}
    """.trimIndent()

    @Test
    fun parsesTrendingTracks() {
        val tracks = AudiusExtractor.parseTracks(trendingJson)
        assertEquals(2, tracks.size)

        val first = tracks[0]
        assertEquals("audius", first.source)
        assertEquals("JNXQ74Z", first.providerId)
        assertEquals("Club Sounds Vol.17", first.title)
        assertEquals("Fer Bronckers", first.artist)
        assertEquals(3_529_000L, first.durationMs)
        assertEquals("https://example.org/480.jpg", first.artworkUrl)
        assertEquals("https://audius.co/FerBronckers/club-sounds-vol17", first.permalinkUrl)
        assertTrue(first.playable)
        assertFalse(first.downloadable)
        assertEquals("https://content.example.org/track.mp3?signature=x", first.streamUrl)
        assertEquals(1025L, first.playCount)
        assertTrue(first.badge!!.contains("1"))
    }

    @Test
    fun respectsDownloadFlagAndAbsolutePermalink() {
        val tracks = AudiusExtractor.parseTracks(trendingJson)
        val second = tracks[1]
        assertTrue(second.downloadable)
        assertEquals("https://audius.co/rxphy/trap-jumpin", second.permalinkUrl)
        assertEquals(164_000L, second.durationMs)
        assertNull(second.streamUrl)
    }

    @Test
    fun skipsDeletedAndMalformedEntries() {
        val json = """{"data":[{"id":"x","title":"Gone","is_delete":true},{"title":"No id"},42]}"""
        val tracks = AudiusExtractor.parseTracks(json)
        assertEquals(0, tracks.size)
        assertEquals(0, AudiusExtractor.parseTracks("""{"unexpected":true}""").size)
    }

    @Test
    fun parsesPlaylistsDefensively() {
        val json = """
            {"data":[{"id":"pl1","playlist_name":"Hot & New","total_play_count":77,
              "permalink":"/audius/hot-new","artwork":{"480x480":"https://example.org/pl.jpg"},
              "playlist_contents":{"track_ids":[{"track_id":"t1"},{"track_id":"t2"}]},
              "user":{"name":"Audius"}}]}
        """.trimIndent()
        val playlists = AudiusExtractor.parsePlaylists(json)
        assertEquals(1, playlists.size)
        assertEquals("Hot & New", playlists[0].title)
        assertEquals("Audius", playlists[0].owner)
        assertEquals(listOf("t1", "t2"), playlists[0].trackIds)
        assertEquals(77L, playlists[0].playCount)
    }
}
