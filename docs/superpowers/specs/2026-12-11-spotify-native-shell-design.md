# Spotify-native Glitchik — Design

**Date:** 2026-12-11  
**Repository:** `glitchbpn16-sys/Glitchik`  
**Implementation branch:** `agent/spotify-shell-oauth-fix` (stacked on `feature/floating-expressive-provider-sync`)

## Intent

Turn the existing Spotify preset into a coherent, usable Spotify-style experience across Home, Search, Library, playlist/album detail and Now Playing. Keep the existing Android app and its non-Spotify sources. Restore one authoritative Spotify remote-player state so the UI controls and reports the real Spotify Connect session rather than treating it as a Media3 track.

## Goals

- Preserve Authorization Code with PKCE, encrypted access/refresh tokens and encrypted pending verifier/state.
- Verify the custom redirect route, consume callbacks exactly once, validate OAuth state, exchange the code, refresh on expiry and recover from API 401 once.
- Request only scopes needed by the native Web API integration:
  `user-read-private user-read-email user-library-read playlist-read-private playlist-read-collaborative user-read-playback-state user-modify-playback-state user-read-recently-played`.
- Fetch real profile, saved tracks, saved albums, current user's playlists and playlist items with pagination, typed parsing and explicit error states.
- Read the Spotify Connect playback state and active device; support play, pause, next, previous, seek, shuffle, repeat, transfer device and volume when the account/device supports it.
- Render a Spotify-inspired shell: dark neutral palette, navigation/sidebar, real playlist list, main content, album/playlist track table and fixed player dock.
- Preserve the local Media3 queue, local library, downloads, lyrics, SoundCloud/YouTube integrations, Bloobby and all saved visual presets.
- Keep cached Spotify metadata local and attributable; never present sample content as the user's data.

## Non-goals and policy boundaries

- Do not extract Spotify audio, pipe Spotify audio into ExoPlayer, or create Spotify offline downloads. Spotify playback stays in the official Spotify client/Connect device.
- Do not route Spotify metadata, artwork or listening history into Glitchik AI Hub, model prompts, embeddings or training.
- Keep Spotify artwork intact and link each Spotify item to its Spotify destination. Do not crop/overlay/alter Spotify-provided artwork.
- Do not request `streaming` in this Android Web API app: Spotify documents it for Web Playback SDK and requires Premium. Do not request `app-remote-control` unless the Android App Remote SDK is actually added; that permission is for Spotify's iOS/Android SDKs.
- No fake playlists, mock tracks, placeholder covers, artificial success states or fake playback position.
- No destructive change to existing preferences, token storage, local tracks, queues, playlists or history.

## Approaches considered

1. **OAuth PKCE + Spotify Web API / Connect API (selected).** Reuses the existing encrypted PKCE client and documented Web API. A single remote-state model drives the Spotify UI; audio remains on the user's Spotify Connect device. This is the lowest-risk route and keeps the existing Media3 player independent.
2. **Spotify Android App Remote SDK.** Can provide a closer real-time bridge to the installed Spotify app, but adds a second SDK/connection lifecycle and app-registration/package-signature requirements. Defer unless Connect polling proves insufficient or the user later asks for native App Remote.
3. **Web Playback SDK.** Not appropriate for this native Kotlin app; it is a browser SDK and its `streaming` scope is not a generic Android playback permission.

## Architecture

- `SpotifyOAuthClient`: one typed HTTP/API boundary for OAuth, token refresh, profile, library, playlist detail, playback state and playback commands. Network transport is injectable in JVM tests. Every request has bounded timeouts, status-aware errors and at most one 401 refresh retry.
- `SpotifyLibraryStore`: atomically persists actual Spotify metadata snapshots (tracks/albums/playlists) and schema version; no generated/demo content.
- `SpotifyRemotePlaybackState`: nullable remote session state (track, artist, album/artwork, duration, progress, playing, shuffle/repeat, device and device volume). A null/204 response means no active Spotify session, not a fake track.
- `SpotifyPlaybackCoordinator`: polls while the Spotify shell is visible, stops on sign-out/background, translates UI actions to Web API Connect commands, applies optimistic UI only to transient busy state, then confirms by re-reading playback state.
- `SpotifyShell`: Compose UI with 16:9 desktop-like split layout in landscape/wide windows and responsive mobile navigation in portrait. The same real models drive Home, Search, Library, Playlist/Album details and the fixed player dock.
- Existing Media3 controller and `PlaybackService` remain the source of truth for local and supported non-Spotify audio. Spotify remote is never represented as a Media3 `MediaItem`.

## Visual specification

- Spotify mode only: background `#121212`, surfaces `#181818`, hover/raised surfaces `#282828`, primary text `#FFFFFF`, secondary text `#B3B3B3`, accent `#1DB954`.
- Accent green is limited to primary play/action controls, active navigation indicators and progress. No large green cards, glowing effects, saturated gradients or tinted green background panels.
- Landscape/wide: left navigation and scrollable real playlist list; content pane; fixed player dock across the bottom.
- Portrait: compact top navigation, main content and fixed bottom player above bottom navigation. No horizontal overflow; track rows truncate safely.
- Track listing columns: index/play affordance, artwork + title/artist, album, duration. At narrow widths, hide lower-priority columns rather than forcing horizontal scrolling.
- Other visual presets remain untouched. Existing user-selected preset remains selected; Spotify preset changes only when the user explicitly chooses it or on fresh install where no preference exists.

## Success criteria

- Automated tests cover PKCE verifier/state persistence, callback route validation, token exchange/refresh, 401 retry, 403/429 handling, pagination, empty/null payloads, device/player-state parsing, seek bounds and volume bounds.
- Current user can load actual profile, Liked Songs, saved albums, playlists and an owned/collaborative playlist's items.
- Spotify player dock is driven only by real `/me/player` state; controls call actual Connect endpoints and visibly report unsupported/no-device/no-Premium failures.
- Existing local Media3 playback and queue operations still work.
- Build, unit tests, lint and emulator visual QA pass. Real Spotify consent/Connect playback must be separately marked unverified unless completed with an authorized account/device.

