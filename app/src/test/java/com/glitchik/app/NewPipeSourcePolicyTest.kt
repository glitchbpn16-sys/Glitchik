package com.glitchik.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewPipeSourcePolicyTest {
    @Test
    fun allowsAudioExtractionOnlyForTheConfiguredOpenProviders() {
        assertTrue(isNewPipeAudioExtractionAllowed(CatalogSource.PEERTUBE))
        assertTrue(isNewPipeAudioExtractionAllowed(CatalogSource.BANDCAMP))
        assertTrue(isNewPipeAudioExtractionAllowed(CatalogSource.MEDIA_CCC))
    }

    @Test
    fun keepsYouTubeAndSoundCloudOnTheirSeparatePlaybackRoutes() {
        assertFalse(isNewPipeAudioExtractionAllowed(CatalogSource.YOUTUBE))
        assertFalse(isNewPipeAudioExtractionAllowed(CatalogSource.YOUTUBE_MUSIC))
        assertFalse(isNewPipeAudioExtractionAllowed(CatalogSource.SOUNDCLOUD))
        assertFalse(isNewPipeAudioExtractionAllowed(CatalogSource.SPOTIFY))
    }
}
