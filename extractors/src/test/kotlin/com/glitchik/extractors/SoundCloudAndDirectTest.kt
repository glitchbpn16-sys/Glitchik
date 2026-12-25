package com.glitchik.extractors

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SoundCloudAndDirectTest {
    @Test
    fun parsesGatewaySearch() {
        val json = """
            {"items":[
              {"id":"soundcloud:tracks:123","title":"Rain","artist":"Tri Dnya","artwork_url":"https://example.org/a.jpg","duration_ms":180000,"permalink_url":"https://soundcloud.com/x/rain","playable":true},
              {"id":"soundcloud:tracks:124","title":"Locked","artist":"Someone","permalink_url":"https://soundcloud.com/x/locked","playable":false}
            ]}
        """.trimIndent()

        val tracks = SoundCloudGatewayParser.parseSearch(json)
        assertEquals(2, tracks.size)
        assertEquals("soundcloud", tracks[0].source)
        assertTrue(tracks[0].playable)
        assertEquals(180_000L, tracks[0].durationMs)
        assertFalse(tracks[1].playable)
        assertFalse(tracks[1].downloadable)
    }

    @Test
    fun parsesGatewayStream() {
        val parsed = SoundCloudGatewayParser.parseStream(
            """{"stream_url":"https://example.org/master.m3u8","mime_type":"audio/x-mpegURL"}"""
        )
        assertNotNull(parsed)
        assertEquals("https://example.org/master.m3u8", parsed!!.first)
        assertEquals("audio/x-mpegURL", parsed.second)
        assertNull(SoundCloudGatewayParser.parseStream("""{"stream_url":"http://insecure.example.org/x.mp3"}"""))
        assertNull(SoundCloudGatewayParser.parseStream("""{"other":1}"""))
    }

    @Test
    fun classifiesDirectMedia() {
        assertEquals(DirectMediaKind.AUDIO, DirectMedia.classify("https://cdn.example.org/song.mp3?dl=1")?.kind)
        assertEquals("audio/mpeg", DirectMedia.classify("https://cdn.example.org/song.mp3")?.mimeType)
        assertEquals(DirectMediaKind.HLS, DirectMedia.classify("https://example.org/live/master.m3u8")?.kind)
        assertEquals(DirectMediaKind.VIDEO, DirectMedia.classify("https://example.org/clip.WEBM")?.kind)
        assertEquals(DirectMediaKind.DASH, DirectMedia.classify("https://example.org/manifest.mpd")?.kind)
        assertTrue(DirectMedia.isHls("https://example.org/a/b.M3U8"))
        assertFalse(DirectMedia.isHls("https://example.org/song.flac"))
    }

    @Test
    fun rejectsNonMediaUrls() {
        assertNull(DirectMedia.classify("https://soundcloud.com/artist/track"))
        assertNull(DirectMedia.classify("ftp://example.org/song.mp3"))
        assertNull(DirectMedia.classify("not a url"))
        assertNull(DirectMedia.classify("https://example.org/page.html"))
    }
}
