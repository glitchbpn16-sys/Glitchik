package com.glitchik.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyShellLayoutPolicyTest {

    @Test
    fun landscapeDesktopBreakpointUsesPersistentSidebar() {
        assertFalse(SpotifyShellLayoutPolicy.usesDesktopNavigation(839))
        assertTrue(SpotifyShellLayoutPolicy.usesDesktopNavigation(840))
        assertTrue(SpotifyShellLayoutPolicy.usesDesktopNavigation(1280))
    }

    @Test
    fun narrowLayoutHidesAlbumColumnBeforeHorizontalOverflow() {
        assertFalse(SpotifyShellLayoutPolicy.showsAlbumColumn(559))
        assertFalse(SpotifyShellLayoutPolicy.showsAlbumColumn(840))
        assertTrue(SpotifyShellLayoutPolicy.showsAlbumColumn(920))
    }

    @Test
    fun durationColumnIsAvailableOnCompactPhonesWithoutForcingWideTable() {
        assertFalse(SpotifyShellLayoutPolicy.showsDurationColumn(359))
        assertTrue(SpotifyShellLayoutPolicy.showsDurationColumn(360))
    }

    @Test
    fun durationFormattingHandlesMinutesAndHours() {
        assertEquals("0:00", SpotifyShellLayoutPolicy.formatDuration(0L))
        assertEquals("3:05", SpotifyShellLayoutPolicy.formatDuration(185_000L))
        assertEquals("1:02:03", SpotifyShellLayoutPolicy.formatDuration(3_723_000L))
    }

    @Test
    fun localMedia3PlaybackKeepsTheLocalDockUntilSpotifyIsExplicitlySelected() {
        assertFalse(SpotifyShellLayoutPolicy.useRemotePlayerDock(
            remoteSelected = false,
            hasLocalPlayback = true
        ))
    }

    @Test
    fun selectedSpotifyPlaybackUsesConnectDockEvenWhenTheRemoteStateIsTemporarilyEmpty() {
        assertTrue(SpotifyShellLayoutPolicy.useRemotePlayerDock(
            remoteSelected = true,
            hasLocalPlayback = true
        ))
    }

    @Test
    fun connectDockRemainsVisibleWhenThereIsNoLocalMediaItem() {
        assertTrue(SpotifyShellLayoutPolicy.useRemotePlayerDock(
            remoteSelected = false,
            hasLocalPlayback = false
        ))
    }

    @Test
    fun playbackProgressIsClampedToValidTrackBounds() {
        assertEquals(0L, SpotifyShellLayoutPolicy.clampProgress(-10L, 100L))
        assertEquals(50L, SpotifyShellLayoutPolicy.clampProgress(50L, 100L))
        assertEquals(100L, SpotifyShellLayoutPolicy.clampProgress(120L, 100L))
        assertEquals(0L, SpotifyShellLayoutPolicy.clampProgress(120L, 0L))
    }

    @Test
    fun remoteDockIsUsedOnlyForRemotePlaybackOrWhenThereIsNoLocalTrack() {
        assertTrue(SpotifyShellLayoutPolicy.useRemotePlayerDock(remoteSelected = true, hasLocalPlayback = true))
        assertTrue(SpotifyShellLayoutPolicy.useRemotePlayerDock(remoteSelected = false, hasLocalPlayback = false))
        assertFalse(SpotifyShellLayoutPolicy.useRemotePlayerDock(remoteSelected = false, hasLocalPlayback = true))
    }
}
