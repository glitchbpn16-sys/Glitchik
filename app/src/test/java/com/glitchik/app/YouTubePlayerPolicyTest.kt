package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubePlayerPolicyTest {
    @Test
    fun acceptsOfficialYouTubeAndYouTubeMusicWatchUrls() {
        assertEquals(
            "abcdefghijk",
            extractYouTubeVideoId("https://www.youtube.com/watch?v=abcdefghijk")
        )
        assertEquals(
            "abcdefghijk",
            extractYouTubeVideoId("https://music.youtube.com/watch?v=abcdefghijk&list=RDabcdefghijk")
        )
    }

    @Test
    fun acceptsShortAndEmbedUrls() {
        assertEquals("abcdefghijk", extractYouTubeVideoId("https://youtu.be/abcdefghijk"))
        assertEquals("abcdefghijk", extractYouTubeVideoId("https://www.youtube.com/embed/abcdefghijk"))
        assertEquals("abcdefghijk", extractYouTubeVideoId("https://www.youtube.com/shorts/abcdefghijk"))
    }

    @Test
    fun acceptsBareDataApiIdentifiers() {
        assertEquals("abcdefghijk", extractYouTubeVideoId("abcdefghijk"))
    }

    @Test
    fun rejectsNonYouTubeHostsAndMalformedIds() {
        assertNull(extractYouTubeVideoId("https://evil.example/watch?v=abcdefghijk"))
        assertNull(extractYouTubeVideoId("https://www.youtube.com/watch?v=short"))
        assertNull(extractYouTubeVideoId("http://www.youtube.com/watch?v=abcdefghijk"))
        assertNull(extractYouTubeVideoId("https://www.youtube.com.evil.example/watch?v=abcdefghijk"))
    }
}
