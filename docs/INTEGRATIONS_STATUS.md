# Integration status — Glitchik 0.27.2

This status reflects code paths in the current branch. A provider must never be shown as connected or playable unless the adapter reports the relevant capability and required credentials are configured.

## Local playback
- Local MediaStore and SAF document picker; Media3 ExoPlayer and MediaSessionService.
- Queue, repeat, playlists, history, device-backed equalizer, imported LRC, bounded cache and direct-file download manager.
- Sequential playback only. Shuffle UI has been removed; legacy preference is discarded and system shuffle requests are reverted.
- Playback speed: 0.75× / 1× / 1.25× / 1.5× / 2×, shared across player visual skins.
- Sleep timer: 15 / 30 / 45 / 60 minutes; runs in the app process while the Activity is backgrounded, pauses the service player at the deadline, and clears when the playback service is destroyed.
- Local playback remains independent of network and online provider availability.

## Spotify
- OAuth Authorization Code + PKCE, profile and permitted library metadata sync.
- Official Web API catalogue search and Spotify Connect remote controls on an active Spotify device.
- Glitchik does not receive protected Spotify audio bytes or store Spotify offline copies.

## YouTube / YouTube Music
- Official YouTube Data API v3 metadata search when a key is configured; NewPipe is a public metadata-only fallback when no key is configured.
- Results open in the official visible YouTube IFrame player.
- No page-to-audio extraction, detached audio, hidden player, background audio, offline copies or ad suppression.
- Personal YouTube Music library, subscriptions and account-specific recommendations are not synchronized.

## NewPipe public sources
- PeerTube: public federation search and selected public audio streams.
- Bandcamp: public search and selected streams subject to the source's preview/full-stream availability.
- media.ccc.de: public lecture/media search and selected audio streams.
- PeerTube download requires creator-enabled download flag, accepted licence and a progressive direct audio file.
- No Bandcamp/media.ccc.de download is exposed without a separate provider-authorized download route.

## SoundCloud
- OAuth 2.1 + PKCE and configured HTTPS gateway.
- Metadata, likes and playable streams only through permitted registered-app API responses.
- Downloads only when the official API marks the track `downloadable=true` and supplies `download_url`.
- The server-side client secret must remain in the gateway's secret store, never in the Android APK or Git.

## AI Hub
- Protocol adapters include OpenAI-compatible, Anthropic Messages and Gemini generateContent; local Ollama/LM Studio endpoints are supported where the Android network policy allows them.
- API keys are encrypted with an Android Keystore-backed key.
- Glitchik is an API client, not a bundled model; provider plan, quota, pricing and model availability are controlled by each provider.
- Age-gated provider eligibility is not bypassed.

## Advertising and telemetry
- No ad SDK, ad slots, advertising ID, sponsored results or Glitchik-owned analytics SDK are included.
- Ads in official third-party player surfaces are not modified.

## Verification boundaries
- GitHub Actions must pass gateway tests, Android unit tests, Android lint and APK build.
- Emulator boot is an independent CI environment check; the previous failure occurred before an ADB emulator device appeared (`Timeout waiting for emulator to boot`), not after Glitchik launched.
- Physical-device checks for Android 15/ARM64 playback, Bluetooth routing, thermal load and battery drain remain separate.
