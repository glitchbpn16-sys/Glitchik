# Integration status — Glitchik 0.27.2

This status reflects code and policy in the `agent/glitchik-0.27.2-player-restoration` branch. Provider credentials and user-side server configuration are still required where noted.

## Local player
- MediaStore and SAF local audio import, local library, Media3 playback service, queue, shuffle/repeat, playlists, listening history, device-backed Android EQ, imported LRC and bounded cache.
- Playback speed and independent pitch controls through Media3 PlaybackParameters, each bounded to 0.5x–2.0x.
- Sleep timer runs in PlaybackService and stores an absolute deadline so it continues while the Activity is backgrounded and can be restored if the service is recreated.
- M3U/M3U8 export for local playlists; import accepts only readable local `content://` and `file://` URIs, with size and entry limits.
- "Часто слушаю" smart mix is computed from on-device playback history for a 30-day window; no history is sent to a server.

## NewPipe-backed public catalogues
- NewPipe Extractor v0.27.1 (GPL-3.0-or-later) is restored.
- Public YouTube/YouTube Music metadata search fallback only; playback stays in the official visible YouTube player.
- Public PeerTube, Bandcamp and media.ccc.de catalogues. A stream is requested only after the user selects an item.
- PeerTube downloads require creator-enabled downloads, a supported open licence and a direct progressive HTTPS audio file.
- Bandcamp and media.ccc.de are playback-only; no generic download claim.

## Spotify
- OAuth Authorization Code + PKCE, profile and permitted library metadata sync.
- Official Web API catalogue search and Spotify Connect remote controls on an active Spotify device.
- Shuffle/repeat controls are restored in the Spotify-style player; shuffle state can be controlled by the user.
- Glitchik does not receive protected Spotify audio bytes or store Spotify offline copies.

## YouTube / YouTube Music
- Search metadata with the official YouTube Data API v3 when a key is configured; NewPipe public-search metadata fallback when no key is configured.
- Results open in the official visible YouTube IFrame player.
- No detached audio extraction, hidden player, background audio conversion, offline copy or ad suppression.
- Personal YouTube Music library, subscriptions and account-specific recommendations are not synchronized.

## SoundCloud
- OAuth 2.1 + PKCE and configured HTTPS gateway.
- Metadata, likes and playable streams only through permitted registered-app API responses.
- Downloads only when the official API marks the track `downloadable=true` and supplies `download_url`.
- NewPipe is not used as a backup stream route.
- The server-side client secret remains in the gateway's secret store, never in the Android APK or Git.

## AI Hub
- OpenAI-compatible, Anthropic Messages and Gemini generateContent protocol clients; local Ollama/LM Studio endpoint support.
- API keys are encrypted with an Android Keystore-backed key.
- Provider-specific age or account restrictions are not bypassed. A generic endpoint field is not an authorization mechanism for a restricted provider.

## Ads, telemetry and privacy
- No ad SDK, ad slots, advertising ID, sponsored results or Glitchik-owned analytics SDK.
- Local library, smart mixes, playback history and M3U import/export remain on-device.
- Ads in official third-party player surfaces are not modified.

## Backlog — not yet claimed as shipped
- Navidrome/Subsonic/Jellyfin server adapters and remote-library downloads.
- Dedicated Artists/Albums/Genres/Folders library tabs, per-tab sort and excluded folders.
- Favorites and richer smart playlists, tag editor, multi-select and backup/restore.
- Gapless/crossfade, parametric EQ/ReplayGain, A-B repeat and real-device thermal/battery validation.

## Verification boundaries
- CI must pass Android unit tests, Android lint and `:app:assembleDebug` before APK delivery.
- Emulator boot/screenshot tests and physical Android 15/ARM64 device QA are separate checks.
- OAuth flows require genuine developer app configuration and credentials; a clean build does not imply connected provider accounts.
