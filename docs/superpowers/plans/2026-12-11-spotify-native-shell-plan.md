# Spotify-native Shell Implementation Plan

> **For agentic workers:** Execute task-by-task in the current branch; each task ends with focused tests and a commit.

**Goal:** Deliver a real Spotify-style Android experience whose library, current-track state and controls are driven by Spotify OAuth/Web API while preserving the existing local Media3 player and other providers.

**Architecture:** Keep the existing encrypted Authorization Code + PKCE flow. Add a typed, testable Spotify Web API boundary for library and Connect playback; expose real models/state to a new responsive Compose shell. Keep Spotify audio inside the official Spotify Connect device; keep local playback inside Media3.

**Tech Stack:** Kotlin, Android, Jetpack Compose, Coroutines/Flow, HttpURLConnection (wrapped behind an injectable transport), org.json, Android Keystore AES-GCM, JUnit 4.

**Spec:** docs/superpowers/specs/2026-12-11-spotify-native-shell-design.md

## Global Constraints

- Keep all changes on agent/spotify-shell-oauth-fix; do not merge or retarget PR #26 to main without explicit approval.
- Do not clear or rewrite existing Spotify tokens, saved app themes, local files, playlists, queue, history or provider settings.
- No fake tracks/playlists/artwork. Empty, loading, authorization-required, no-device, HTTP 403, HTTP 429 and no-active-playback states must be distinct.
- Use only actual Spotify metadata and link each Spotify item to its Spotify destination. Never download/extract Spotify audio or route Spotify content into AI Hub.
- Spotify preset uses #121212 / #181818 / #282828 / #FFFFFF / #B3B3B3 / #1DB954. Green is an accent, not a card/background fill. Other presets remain unchanged.
- streaming is a Web Playback SDK scope and is not requested by this Kotlin app. app-remote-control is only added if the Android App Remote SDK is actually introduced. Use Web API scopes documented in the design.
- Spotify player state must never be written into or inferred from Media3's Player; local playback and queue remain intact.
- Network calls use finite connect/read timeouts, parse error bodies and retry one 401 only after a successful refresh. Paginated loops must stop on null/empty next pages and must not duplicate records.

## Review Focus

- OAuth callback arrives when the connection Activity is absent, already on the task stack, or receives onNewIntent; callback is consumed once and state is checked.
- Refresh token response omits a replacement refresh token; existing refresh token must be retained. Failed refresh must not silently erase the encrypted account.
- Spotify returns 204/no active session, null track, restricted device, unknown playback item type, or Premium-only 403; UI must not invent a current track.
- Playlist item endpoint returns 403 when the user is neither playlist owner nor collaborator; show a useful message without losing the playlist list.
- Narrow portrait and 16:9 landscape layouts; long artist/album names and missing artwork; no horizontal overflow or overlapping system bars.

---

### Task 1: OAuth regression coverage and API transport

**Files:**
- Create: app/src/main/java/com/glitchik/app/integration/SpotifyHttpTransport.kt
- Modify: app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt
- Modify: app/src/main/java/com/glitchik/app/integration/SpotifyConnectActivity.kt
- Test: app/src/test/java/com/glitchik/app/integration/SpotifyOAuthClientTest.kt
- Test: app/src/test/java/com/glitchik/app/integration/SpotifyRedirectPolicyTest.kt

**Interfaces:**
- SpotifyHttpTransport.execute(request: SpotifyHttpRequest): SpotifyHttpResponse
- Request includes method, URL, headers, optional body and timeout; response includes status, body and Retry-After.
- Existing beginAuthorization, completeAuthorization, getStoredAccount and encrypted token/pending state contract remain compatible.

- [ ] Write failing tests for PKCE authorization request parameters and the exact callback URI.
- [ ] Write failing tests for state mismatch, callback error, missing pending verifier, code exchange success and duplicate callback consumption.
- [ ] Write failing tests for refresh-token rotation/retention, early refresh, 401 retry exactly once, and refresh failure preserving an explicit re-login error.
- [ ] Run focused OAuth/redirect tests and confirm they fail for the expected missing behavior.
- [ ] Implement the injectable transport and central token-aware request helper with finite timeouts and typed errors.
- [ ] Verify OAuth tests, then all :app:testDebugUnitTest.

### Task 2: Real Spotify library models and paginated API

**Files:**
- Create: app/src/main/java/com/glitchik/app/integration/SpotifyLibraryModels.kt
- Modify: app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt
- Modify: app/src/main/java/com/glitchik/app/integration/ProviderLibraryStore.kt
- Test: app/src/test/java/com/glitchik/app/integration/SpotifyLibraryParserTest.kt

**Interfaces:**
- Models: SpotifySavedTrack (durationMs, artwork URL, external URL), SpotifySavedAlbum, SpotifyUserPlaylist, SpotifyPlaylistTrack.
- API: getSavedTracks, getSavedAlbums, getCurrentUserPlaylists, getPlaylistItems(playlistId), getAlbumTracks(albumId), getRecentlyPlayed.
- All page fetches use the shared authenticated request boundary; returned objects preserve IDs and attribution URLs.

- [ ] Test parsers for valid records, missing optional fields, removed/unavailable tracks, null pages, malformed JSON and empty pages.
- [ ] Test pagination with multiple pages and ensure no duplicates or infinite loops.
- [ ] Test 401 refresh, 403 permission/ownership, 429 Retry-After and partial failures.
- [ ] Verify focused parser/API tests fail first.
- [ ] Implement paginated saved tracks, albums and playlists; parse real duration, artwork and Spotify links.
- [ ] Implement playlist items using GET /playlists/{playlist_id}/items; album details/tracks use current documented routes.
- [ ] Extend the atomic metadata store with backwards-compatible optional fields and schema version; keep existing Liked Songs cache readable.
- [ ] Verify focused tests and all unit tests.

### Task 3: Authoritative Spotify Connect player state and commands

**Files:**
- Create: app/src/main/java/com/glitchik/app/integration/SpotifyRemotePlayback.kt
- Modify: app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt
- Test: app/src/test/java/com/glitchik/app/integration/SpotifyRemotePlaybackParserTest.kt
- Test: app/src/test/java/com/glitchik/app/integration/SpotifyPlaybackCommandPolicyTest.kt

**Interfaces:**
- SpotifyRemotePlaybackState: actual device, playing flag, progressMs, durationMs, track/artist/album/artwork/URI, shuffle/repeat and volume.
- getPlaybackState(), seekTo(positionMs, deviceId?), setVolume(percent, deviceId?), setShuffle(enabled, deviceId?), setRepeat(mode, deviceId?), playTrack(uri, deviceId?), playContext(uri, offset?, deviceId?).
- null state represents Spotify's no-active-playback response. It is not replaced with the Media3 item.

- [ ] Test 204/no-session, 200/current track, null item, device missing, explicit-duration parsing, unknown item type and malformed response.
- [ ] Test seek bounds, volume bounds, device query encoding, repeat/shuffle payloads and premium-only volume denial.
- [ ] Confirm focused tests fail before implementation.
- [ ] Implement real Connect state and transport calls using user-read-playback-state and user-modify-playback-state.
- [ ] Keep a shared refresh path and re-read remote state after commands rather than pretending the command succeeded before the API accepts it.
- [ ] Verify tests and all unit tests.

### Task 4: Spotify shell UI and application wiring

**Files:**
- Create: app/src/main/java/com/glitchik/app/ui/SpotifyShell.kt
- Modify: app/src/main/java/com/glitchik/app/MainActivity.kt
- Modify: app/src/main/java/com/glitchik/app/ui/SpotifyNowPlayingScreen.kt
- Test: app/src/test/java/com/glitchik/app/ui/SpotifyShellLayoutPolicyTest.kt

**Interfaces:**
- The shell accepts real profile/library/playlist/detail/remote-player state and explicit callbacks for navigation, search, login, refresh, open/play playlist, play track and remote transport.
- MainActivity owns Spotify state and refresh lifecycle; Media3 player state remains independent.

- [ ] Test layout policy for portrait compact navigation, wide/landscape sidebar and track-table column visibility.
- [ ] Test time formatting, duration/progress clamping and responsive sidebar breakpoint.
- [ ] Verify tests fail first.
- [ ] Implement a persistent landscape sidebar with Home/Search/Library and actual playlists, plus a main content region.
- [ ] Implement Spotify Home, Search, Library (Liked Songs/Albums/Playlists), Playlist detail and Album detail using real API data only.
- [ ] Implement a fixed Spotify player dock with artwork, title/artist, previous/play-pause/next, progress/seek and device volume. Disable/report volume when Spotify returns the Premium restriction.
- [ ] Implement equivalent portrait navigation without horizontal scrolling; hide low-priority album/duration columns on narrow screens.
- [ ] Remove oversized green Connect panels and green-tinted playback gradients. Use Spotify dark neutrals, with green limited to actions/active states.
- [ ] Correct the four escaped Kotlin interpolations in the Spotify Home and preserve the Bloobby affordance without turning it into a large green tile.
- [ ] Keep all non-Spotify presets and legacy screens unchanged. Do not reset a user's stored theme.

### Task 5: Integration, emulator QA and delivery

**Files:**
- Modify: .github/workflows/android.yml
- Update: docs/SPOTIFY_CONNECT_SETUP.md
- Test/QA: Android emulator smoke workflow and current PR build artifacts.

- [ ] Run :app:testDebugUnitTest, :app:lintDebug, and :app:assembleDebug on the latest commit.
- [ ] Install the resulting APK in an Android emulator and capture Home, Search, Library/Spotify, playlist detail, Now Playing, Connect state and Settings.
- [ ] Verify local Media3 playback/queue still works in the emulator with a real local test asset supplied by the test environment.
- [ ] Verify no crash, no horizontal overflow and no system inset overlap.
- [ ] Report real-account OAuth/Spotify Connect as unverified unless a user-authorized Spotify account/device completes the full browser consent and playback flow.
- [ ] Deliver the exact latest APK, source ZIP, screenshots and commit/PR links. Do not substitute stale artifacts.
