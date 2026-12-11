# Playback, extractor and download policy — Glitchik 0.27.2

## Public catalogue and on-selection playback

NewPipe Extractor v0.27.1 is included under GPL-3.0-or-later. It is not a universal page-to-audio converter and it does not bypass login, DRM or private APIs. The app scopes it to provider routes that return public catalogue results:

- **YouTube / YouTube Music:** public metadata search can use the configured YouTube Data API v3 key or NewPipe public search. The result always opens in the official visible YouTube IFrame player. The app does not extract a detached YouTube audio stream, hide the player or remove ads/controls.
- **PeerTube:** public federated search through the Sepia index. Only after the user selects a result does the app ask the relevant PeerTube service for a public audio stream.
- **Bandcamp:** public catalogue search and on-selection playback of a stream returned by the extractor. Preview/limited streams remain limited by the source.
- **media.ccc.de:** public catalogue search and on-selection playback of a stream returned by the extractor.
- **SoundCloud:** independent registered OAuth/API route through the configured HTTPS gateway. NewPipe is not used as a fallback if the official SoundCloud route is not configured or refuses a track.
- **Spotify:** official Web API metadata and remote playback control on an active Spotify Connect device. Spotify audio stays in Spotify and is not extracted or downloaded into Glitchik.

Every provider result is metadata until the user selects it. A catalogue hit does not automatically grant stream, download or offline rights. The extractor must return a source-owned HTTPS stream for the selected public item. No URLs are guessed or constructed from IDs.

## PeerTube download gate

PeerTube audio downloads are available only when all checks pass:
1. The source instance API reports `downloadEnabled=true`.
2. The declared licence ID is one of the explicit supported public-domain / Creative Commons set in `ExtractorDownloadPolicy`.
3. NewPipe returns a direct HTTPS progressive audio file with an allowed audio extension.

HLS/DASH manifests, torrent delivery, disabled downloads and items without an approved licence are not passed to Android DownloadManager. Bandcamp and media.ccc.de are playback-only in this integration; a playable URL alone does not grant download permission.

## Offline and local playlists

Local files, playlists, queue state, listening history, imported LRC and local smart mixes stay on-device and work without a network connection. M3U/M3U8 import is bounded to 1 MiB and 10,000 entries. Only readable `content://` and `file://` media URIs are imported into local playlists; relative paths and remote HTTP(S) stream URLs are reported as skipped rather than treated as local files.

Media3 cache is bounded and stores playback cache entries. It is not an exported offline copy of protected streaming catalogue items.

## Explicit exclusions

- No private API scraping, login/session extraction or DRM bypass.
- No detached YouTube audio, hidden YouTube playback or background-audio conversion.
- No Spotify raw-audio access or Spotify offline downloads.
- No SoundCloud NewPipe fallback or generic download button when the registered API does not explicitly authorize a download.
- No HLS/DASH-to-file conversion or torrent downloading.
- No blocking, skipping or modifying ads inside official third-party players.

Glitchik itself contains no ad SDK, advertising identifier, sponsored placements or in-app ad slots. Third-party player restrictions remain in their provider surfaces.
