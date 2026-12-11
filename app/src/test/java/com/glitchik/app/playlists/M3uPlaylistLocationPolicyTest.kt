package com.glitchik.app.playlists

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistLocationPolicyTest {
    @Test
    fun acceptsOnlyAbsoluteAndroidLocalMediaUris() {
        assertTrue(M3uPlaylistLocationPolicy.isSupportedLocalUri("content://media/external/audio/media/42"))
        assertTrue(M3uPlaylistLocationPolicy.isSupportedLocalUri("file:///storage/emulated/0/Music/song.flac"))
    }

    @Test
    fun rejectsNetworkUrlsAndRelativePathsFromExternalPlaylists() {
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("https://example.test/stream.mp3"))
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("Music/track.mp3"))
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("../Music/track.mp3"))
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("ftp://example.test/track.mp3"))
    }

    @Test
    fun rejectsMalformedOrCredentialBearingUris() {
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("content:///missing-authority"))
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("file://user:pass@localhost/song.mp3"))
        assertFalse(M3uPlaylistLocationPolicy.isSupportedLocalUri("file:///storage/emulated/0/Music/a b.mp3"))
    }
}
