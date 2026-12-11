package com.glitchik.app.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyLibraryParserTest {

    @Test
    fun parsesSavedTracksWithDurationArtworkAndAttribution() {
        val page = SpotifyLibraryParser.parseSavedTracksPage(
            """
            {
              "total": 1,
              "next": null,
              "items": [{
                "added_at": "2026-12-10T18:20:00Z",
                "track": {
                  "id": "track123456789",
                  "name": "Northern Lights",
                  "uri": "spotify:track:track123456789",
                  "duration_ms": 213456,
                  "artists": [{"name": "Example Artist"}],
                  "album": {
                    "name": "Night Drive",
                    "images": [{"url": "https://i.scdn.co/image/cover"}]
                  },
                  "external_urls": {"spotify": "https://open.spotify.com/track/track123456789"}
                }
              }]
            }
            """.trimIndent()
        )

        assertEquals(1, page.total)
        assertNull(page.next)
        assertEquals(1, page.items.size)
        val track = page.items.single()
        assertEquals("Northern Lights", track.title)
        assertEquals("Example Artist", track.artists)
        assertEquals("Night Drive", track.album)
        assertEquals(213456L, track.durationMs)
        assertEquals("https://i.scdn.co/image/cover", track.artworkUrl)
        assertEquals("spotify:track:track123456789", track.spotifyUri)
        assertEquals("https://open.spotify.com/track/track123456789", track.spotifyUrl)
    }

    @Test
    fun parsesSavedAlbumsAndPagination() {
        val page = SpotifyLibraryParser.parseSavedAlbumsPage(
            """
            {
              "total": 21,
              "next": "https://api.spotify.com/v1/me/albums?offset=20&limit=1",
              "items": [{
                "added_at": "2026-11-01T10:00:00Z",
                "album": {
                  "id": "album123456789",
                  "name": "Quiet City",
                  "album_type": "album",
                  "release_date": "2024-06-14",
                  "total_tracks": 11,
                  "artists": [{"name": "Night Ensemble"}],
                  "images": [{"url": "https://i.scdn.co/image/album"}],
                  "external_urls": {"spotify": "https://open.spotify.com/album/album123456789"}
                }
              }]
            }
            """.trimIndent()
        )

        assertEquals(21, page.total)
        assertEquals("https://api.spotify.com/v1/me/albums?offset=20&limit=1", page.next)
        val album = page.items.single()
        assertEquals("Quiet City", album.name)
        assertEquals("Night Ensemble", album.artists)
        assertEquals("album", album.albumType)
        assertEquals(11, album.totalTracks)
        assertEquals("2024-06-14", album.releaseDate)
        assertEquals("https://i.scdn.co/image/album", album.artworkUrl)
        assertEquals("https://open.spotify.com/album/album123456789", album.spotifyUrl)
    }

    @Test
    fun parsesRealUserPlaylistsAndCollaborativeMetadata() {
        val page = SpotifyLibraryParser.parsePlaylistsPage(
            """
            {
              "total": 1,
              "next": null,
              "items": [{
                "id": "playlist123456",
                "name": "Late Night",
                "description": "A real saved playlist",
                "collaborative": true,
                "public": false,
                "owner": {"display_name": "Account Owner"},
                "images": [{"url": "https://i.scdn.co/image/playlist"}],
                "tracks": {"total": 42},
                "external_urls": {"spotify": "https://open.spotify.com/playlist/playlist123456"}
              }]
            }
            """.trimIndent()
        )

        val playlist = page.items.single()
        assertEquals("playlist123456", playlist.id)
        assertEquals("Late Night", playlist.name)
        assertEquals("Account Owner", playlist.ownerName)
        assertEquals(42, playlist.trackCount)
        assertTrue(playlist.isCollaborative)
        assertEquals(false, playlist.isPublic)
        assertEquals("https://i.scdn.co/image/playlist", playlist.artworkUrl)
        assertEquals("https://open.spotify.com/playlist/playlist123456", playlist.spotifyUrl)
    }

    @Test
    fun parsesPlaylistItemsAndSkipsUnsupportedRowsWithoutInventingTracks() {
        val page = SpotifyLibraryParser.parsePlaylistItemsPage(
            """
            {
              "total": 3,
              "next": null,
              "items": [
                {
                  "item": {
                    "id": "track123456789",
                    "type": "track",
                    "name": "Real Track",
                    "uri": "spotify:track:track123456789",
                    "duration_ms": 99000,
                    "artists": [{"name": "Real Artist"}],
                    "album": {
                      "name": "Real Album",
                      "images": [{"url": "https://i.scdn.co/image/real"}]
                    },
                    "external_urls": {"spotify": "https://open.spotify.com/track/track123456789"}
                  }
                },
                {"item": null},
                {"item": {"id": "episode123456", "type": "episode", "name": "Podcast"}}
              ]
            }
            """.trimIndent()
        )

        assertEquals(3, page.total)
        assertEquals(1, page.items.size)
        assertEquals("Real Track", page.items.single().title)
        assertEquals(99000L, page.items.single().durationMs)
        assertEquals("spotify:track:track123456789", page.items.single().spotifyUri)
    }

    @Test
    fun parsesRecentlyPlayedTracksWithActualPlayedAtTimestamps() {
        val recent = SpotifyLibraryParser.parseRecentlyPlayed(
            """
            {
              "items": [{
                "played_at": "2026-12-11T04:20:00.000Z",
                "track": {
                  "id": "track123456789",
                  "type": "track",
                  "name": "Northern Lights",
                  "uri": "spotify:track:track123456789",
                  "duration_ms": 213456,
                  "artists": [{"name": "Example Artist"}],
                  "album": {
                    "name": "Night Drive",
                    "images": [{"url": "https://i.scdn.co/image/recent-cover"}]
                  },
                  "external_urls": {"spotify": "https://open.spotify.com/track/track123456789"}
                }
              }, {"played_at": "missing-track"}],
              "cursors": {"after": "cursor-next"}
            }
            """.trimIndent()
        )

        assertEquals(1, recent.size)
        assertEquals("Northern Lights", recent.single().track.title)
        assertEquals("2026-12-11T04:20:00.000Z", recent.single().playedAt)
        assertEquals("spotify:track:track123456789", recent.single().track.spotifyUri)
    }

    @Test
    fun excludesPodcastEpisodesFromRecentlyPlayedMusicHistory() {
        val recent = SpotifyLibraryParser.parseRecentlyPlayed(
            """
            {
              "items": [
                {
                  "played_at": "2026-12-11T04:20:00.000Z",
                  "track": {
                    "id": "track123456789",
                    "type": "track",
                    "name": "Real Music Track",
                    "uri": "spotify:track:track123456789",
                    "duration_ms": 180000,
                    "artists": [{"name": "Artist"}],
                    "album": {"name": "Album"}
                  }
                },
                {
                  "played_at": "2026-12-11T04:25:00.000Z",
                  "track": {
                    "id": "episode123456",
                    "type": "episode",
                    "name": "Podcast Episode"
                  }
                },
                {"played_at": "2026-12-11T04:30:00.000Z"}
              ]
            }
            """.trimIndent()
        )

        assertEquals(1, recent.size)
        assertEquals("Real Music Track", recent.single().track.title)
    }

    @Test
    fun marksTracksUnavailableWhenSpotifySetsIsPlayableFalse() {
        val page = SpotifyLibraryParser.parseSavedTracksPage(
            """
            {
              "total": 1,
              "next": null,
              "items": [{
                "track": {
                  "id": "track123456789",
                  "name": "Region Locked Track",
                  "is_playable": false,
                  "uri": "spotify:track:track123456789",
                  "duration_ms": 120000,
                  "artists": [{"name": "Artist"}],
                  "album": {"name": "Album"}
                }
              }]
            }
            """.trimIndent()
        )

        assertEquals(1, page.items.size)
        assertFalse(page.items.single().isPlayable)
    }

    @Test
    fun keepsUnavailablePlaylistItemsVisibleButNotPlayable() {
        val page = SpotifyLibraryParser.parsePlaylistItemsPage(
            """
            {
              "total": 1,
              "next": null,
              "items": [{
                "item": {
                  "id": "track123456789",
                  "type": "track",
                  "name": "Region Locked Track",
                  "is_playable": false,
                  "uri": "spotify:track:track123456789",
                  "duration_ms": 120000,
                  "artists": [{"name": "Artist"}],
                  "album": {"name": "Album"}
                }
              }]
            }
            """.trimIndent()
        )

        assertEquals(1, page.items.size)
        assertFalse(page.items.single().isPlayable)
    }

    @Test
    fun returnsEmptyPagesForEmptyLibraryRatherThanSampleContent() {
        val page = SpotifyLibraryParser.parseSavedTracksPage(
            """{"total":0,"next":null,"items":[]}"""
        )

        assertEquals(0, page.total)
        assertTrue(page.items.isEmpty())
        assertNull(page.next)
    }

    @Test
    fun skipsMalformedRowsAndRejectsNonSpotifyArtworkAndExternalUrls() {
        val page = SpotifyLibraryParser.parseSavedTracksPage(
            """
            {
              "total": 2,
              "next": null,
              "items": [
                {"track": {"name": "Missing identity"}},
                {
                  "track": {
                    "id": "track123456789",
                    "name": "Track",
                    "duration_ms": 0,
                    "artists": [],
                    "album": {"name": "Album", "images": [{"url": "http://not-secure.invalid/image"}]},
                    "external_urls": {"spotify": "https://example.invalid/track"}
                  }
                }
              ]
            }
            """.trimIndent()
        )

        assertEquals(1, page.items.size)
        assertNull(page.items.single().artworkUrl)
        assertNull(page.items.single().spotifyUrl)
    }

    @Test
    fun parsesTopTracksAndSkipsUnsupportedItems() {
        val tracks = SpotifyLibraryParser.parseTopTracks(
            """
            {
              "items": [
                {
                  "id": "track123456789",
                  "type": "track",
                  "name": "Top Song",
                  "uri": "spotify:track:track123456789",
                  "duration_ms": 190000,
                  "artists": [{"name": "Top Artist"}],
                  "album": {
                    "name": "Top Album",
                    "images": [{"url": "https://i.scdn.co/image/top"}]
                  },
                  "external_urls": {"spotify": "https://open.spotify.com/track/track123456789"}
                },
                {"id": "episode123456", "type": "episode", "name": "Podcast"},
                {"type": "track", "name": "Missing identity"}
              ]
            }
            """.trimIndent()
        )

        assertEquals(1, tracks.size)
        assertEquals("Top Song", tracks.single().title)
        assertEquals("Top Artist", tracks.single().artists)
        assertEquals("Top Album", tracks.single().album)
        assertEquals("https://i.scdn.co/image/top", tracks.single().artworkUrl)
        assertEquals("spotify:track:track123456789", tracks.single().spotifyUri)
    }

    @Test
    fun parsesCreatedPlaylistResponseWithSpotifyAttributionUrl() {
        val playlist = SpotifyLibraryParser.parseCreatedPlaylist(
            """
            {
              "id": "playlist123456789",
              "name": "My Top Tracks",
              "description": "Generated in Glitchik",
              "public": false,
              "collaborative": false,
              "owner": {"display_name": "Account Owner"},
              "items": {"total": 20},
              "external_urls": {"spotify": "https://open.spotify.com/playlist/playlist123456789"},
              "images": []
            }
            """.trimIndent()
        )

        assertEquals("playlist123456789", playlist?.id)
        assertEquals("My Top Tracks", playlist?.name)
        assertEquals(20, playlist?.trackCount)
        assertEquals(false, playlist?.isPublic)
        assertEquals("https://open.spotify.com/playlist/playlist123456789", playlist?.spotifyUrl)
    }
}

class SpotifyRemotePlaybackParserTest {

    @Test
    fun parsesActualSpotifyPlaybackStateAndDevice() {
        val state = SpotifyLibraryParser.parsePlaybackState(
            """
            {
              "is_playing": true,
              "progress_ms": 125000,
              "shuffle_state": true,
              "repeat_state": "context",
              "device": {
                "id": "device-1",
                "name": "Glitch Phone",
                "type": "Smartphone",
                "is_active": true,
                "is_restricted": false,
                "volume_percent": 67
              },
              "item": {
                "id": "track123456789",
                "type": "track",
                "name": "Northern Lights",
                "uri": "spotify:track:track123456789",
                "duration_ms": 213456,
                "artists": [{"name": "Example Artist"}],
                "album": {
                  "name": "Night Drive",
                  "images": [{"url": "https://i.scdn.co/image/cover"}]
                },
                "external_urls": {"spotify": "https://open.spotify.com/track/track123456789"}
              }
            }
            """.trimIndent()
        )

        assertTrue(state!!.isPlaying)
        assertEquals(125000L, state.progressMs)
        assertEquals("context", state.repeatMode)
        assertTrue(state.shuffleEnabled)
        assertEquals("Glitch Phone", state.device?.name)
        assertEquals(67, state.device?.volumePercent)
        assertEquals("Northern Lights", state.track?.title)
        assertEquals(213456L, state.track?.durationMs)
    }

    @Test
    fun clampsPlaybackProgressToTheRealTrackDuration() {
        val state = SpotifyLibraryParser.parsePlaybackState(
            """
            {
              "is_playing": false,
              "progress_ms": 300000,
              "item": {"id":"track123456789","type":"track","name":"Track","uri":"spotify:track:track123456789","duration_ms":100000}
            }
            """.trimIndent()
        )

        assertEquals(100000L, state?.progressMs)
    }

    @Test
    fun returnsNullForNoPlaybackOrInvalidPayload() {
        assertNull(SpotifyLibraryParser.parsePlaybackState(null))
        assertNull(SpotifyLibraryParser.parsePlaybackState(""))
        assertNull(SpotifyLibraryParser.parsePlaybackState("""{"is_playing":false,"item":null}"""))
        assertNull(SpotifyLibraryParser.parsePlaybackState("""not-json"""))
    }

    @Test
    fun doesNotPretendAnEpisodeIsAMusicTrack() {
        val state = SpotifyLibraryParser.parsePlaybackState(
            """
            {
              "is_playing": true,
              "progress_ms": 2000,
              "item": {"id":"episode123456","type":"episode","name":"Podcast","duration_ms":60000}
            }
            """.trimIndent()
        )

        assertTrue(state!!.isPlaying)
        assertNull(state.track)
        assertEquals(2000L, state.progressMs)
    }

    @Test
    fun clampsDeviceVolumeAndTreatsMissingDeviceAsUnavailable() {
        val state = SpotifyLibraryParser.parsePlaybackState(
            """
            {
              "is_playing": true,
              "progress_ms": 500,
              "device": {"id":"d1","name":"Device","type":"Computer","volume_percent":145},
              "item": null
            }
            """.trimIndent()
        )

        assertEquals(100, state?.device?.volumePercent)
        assertEquals(null, SpotifyLibraryParser.parsePlaybackState("""{"is_playing":false,"device":null,"item":null}""")?.device)
    }
}
