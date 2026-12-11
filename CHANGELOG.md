## 0.27.2
- Restored NewPipe Extractor v0.27.1 with separate public-source routes for YouTube metadata fallback, PeerTube, Bandcamp and media.ccc.de.
- Restored Media3 playback for selected public PeerTube, Bandcamp and media.ccc.de audio results; YouTube remains visible-player-only and SoundCloud remains on its official API gateway.
- Restored PeerTube download action only when the creator enables downloads, the instance reports an accepted Creative Commons/public-domain licence, and NewPipe resolves a progressive direct audio file.
- Added Media3 playback-speed presets (0.75×, 1×, 1.25×, 1.5×, 2×) and a service-process sleep timer (15/30/45/60 minutes).
- Added unit tests for provider-specific extractor eligibility and the shared playback tools policy.
- Kept sequential playback policy: shuffle controls are removed and legacy/system shuffle state is discarded or reverted.
- VersionCode 31, versionName 0.27.2.

## 0.27.1
- Enforced sequential playback: removed shuffle controls, discard legacy shuffle preference during restore, persist shuffle as false and revert system shuffle requests.
- Spotify play/resume commands issued by Glitchik explicitly set shuffle=false before starting playback.
- Removed NewPipe Extractor and unsupported PeerTube/Bandcamp/media.ccc.de extractor-based search, playback and download routes.
- YouTube and YouTube Music catalogue search now use only the official YouTube Data API v3 and require a configured API key; no page-extraction fallback remains.
- Disabled the OpenRouter preset and reject openrouter.ai plus subdomains in custom AI endpoint validation in this age-restricted build.
- Added sequential playback and endpoint-policy regression tests; updated provider and download boundary documentation.
- VersionCode 30, versionName 0.27.1.

## 0.27.0
- Rebuilt Home around search, local media and independent service entry points; replaced the previous repeated-card layout with source tiles and task-oriented settings sections.
- Reworked Now Playing for portrait and landscape: landscape uses a split artwork / controls / queue composition; portrait keeps a vertical, scrollable player.
- Converted search and theme catalogues to lazy lists; added theme name search and surface-family filters for all 73 presets.
- Added distinct surface treatments for glass, aurora, holographic, gradient, neon, brutal, pixel, outline, industrial and pastel theme families. The visual presets now change geometry, borders, depth and surface treatment in addition to colour.
- Fixed light/dark Material scheme selection using actual ARGB luminance, and aligned theme preferences across main, AI Hub, cache, downloads, lyrics, mascot, Spotify and SoundCloud screens.
- Search requests for Spotify, YouTube and SoundCloud now run concurrently; starting a new query cancels the previous request and stale results cannot overwrite the latest search.
- Search source selection is preserved across recreation; the keyboard Search action works during an active search, and the previous query is identified when the text field changes.
- Use the configured YouTube Data API v3 key for official metadata search; without a key, retain a public metadata-only fallback. YouTube results always open in the official player and are not converted into in-app audio streams.
- Require the configured HTTPS SoundCloud gateway for catalogue search and authorized stream resolution; remove the hidden NewPipe fallback from the in-app SoundCloud path.
- Fix Compose item identity for repeated queue entries and guard MediaController callbacks from a released connection future.
- Added individual queue-item removal from the full queue and Now Playing upcoming list without deleting the local audio file.
- Capped provider catalogue JSON responses at 2 MiB and moved the YouTube API key to the `x-goog-api-key` request header.
- Add confirmation before clearing the queue/history or deleting a playlist/imported LRC file. These actions do not delete underlying music files.
- Add system Back handling, preserve navigation/settings state, and allow retrying a search while the previous request is still running.
- Add unit tests for adaptive layout, light/dark surface classification and stale search request invalidation; run CI for `refactor/**` branches.
- Bump Android version to 0.27.0 (versionCode 29).