# Integration status — Glitchik 0.27.1

This status reflects code paths in the current branch. A provider must never be shown as connected or playable unless the adapter reports the relevant capability and required credentials are configured.

## Local playback
- Local MediaStore and SAF document picker.
- Media3 ExoPlayer and MediaSessionService for background playback.
- Local queue, repeat, playlists, history, device-backed equalizer, imported LRC, bounded cache and direct-file download manager.
- Sequential playback only. Shuffle controls are removed; legacy shuffle state is discarded and system shuffle requests are reverted.
- Local playback remains independent of network and online provider availability.

## Spotify
- OAuth Authorization Code + PKCE, profile and permitted library metadata sync.
- Official Web API catalogue search and Spotify Connect remote controls on an active Spotify device.
- Glitchik does not receive protected Spotify audio bytes or store Spotify offline copies.
- Actual app availability, scopes, account plan and Spotify Developer app approval determine which operations are available.

## YouTube / YouTube Music
- Official YouTube Data API v3 metadata search only. A configured API key is required.
- Results open in the official visible YouTube IFrame player.
- No page extractor, audio extraction, hidden player, background audio, offline copy or ad suppression.
- Personal YouTube Music library, subscriptions and account-specific recommendations are not synchronized.

## SoundCloud
- OAuth 2.1 + PKCE and configured HTTPS gateway.
- Metadata, likes and playable streams only through permitted registered-app API responses.
- Downloads only when the official API marks the track `downloadable=true` and supplies `download_url`.
- The server-side client secret must remain in the gateway's secret store, never in the Android APK or Git.

## AI Hub
- Protocol adapters include OpenAI-compatible, Anthropic Messages and Gemini generateContent; local Ollama/LM Studio endpoints are supported where the Android network policy allows them.
- API keys are encrypted with an Android Keystore-backed key.
- OpenRouter is disabled in this build; the preset is removed and `openrouter.ai` plus its subdomains are rejected by endpoint validation.
- Glitchik is an API client, not a bundled model; provider plan, quota, pricing and model availability are controlled by each provider.

## Advertising and telemetry
- No ad SDK, ad slots, advertising ID, sponsored results or Glitchik-owned analytics SDK are included.
- Ads in official third-party player surfaces are not modified.

## Verification boundaries
- GitHub Actions must pass gateway tests (when configured), Android unit tests, Android lint, APK build and emulator launch smoke tests.
- A CI build does not replace physical-device checks for Android 15/ARM64 playback, Bluetooth routing, thermal load and battery drain.
- Provider OAuth flows require real developer app configuration and credentials; they are not marked connected in a clean install.
