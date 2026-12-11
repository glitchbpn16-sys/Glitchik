# Provider playback, extractors and download policy — Glitchik 0.27.2

## Extractor routes

NewPipe Extractor v0.27.1 is included under GPL-3.0-or-later. Glitchik uses it only for these explicit routes:

- **YouTube / YouTube Music:** public search metadata fallback only when no YouTube Data API v3 key is configured. Selected results always open in the official visible YouTube IFrame player. NewPipe is not used to resolve YouTube audio.
- **PeerTube:** public federated search and public audio stream resolution after the user selects a result. PeerTube instances are federated; playback is attempted only for HTTPS audio streams returned by the extractor.
- **Bandcamp:** public search and playback of the public stream returned by the extractor after selection. Preview/limited streams remain limited; the app does not claim that a preview is a full track.
- **media.ccc.de:** public catalogue search and playback of the audio stream returned by the extractor after selection.
- **SoundCloud:** no NewPipe path. OAuth/API catalogue and stream resolution remain on the configured HTTPS gateway.
- **Spotify:** no NewPipe path. Metadata and remote playback use official Web API / Connect; protected audio remains inside Spotify.

Every provider task runs independently. Search results are metadata until the user chooses the item. A stale search response cannot replace a newer query.

## Download policy

PeerTube audio download is exposed only when all checks pass:
1. The PeerTube video details API reports `downloadEnabled=true`.
2. The declared licence ID is one of the accepted Creative Commons/public-domain licences (`1`, `2`, `4`, `5`, `7`). Missing, all-rights-reserved and unknown licences are rejected.
3. NewPipe resolves a direct HTTPS audio stream using progressive HTTP and a supported audio file extension.

An HLS/DASH manifest is playable by Media3 when supported, but it is never passed to DownloadManager as if it were a standalone file. Bandcamp and media.ccc.de are playback-only in this integration; extractor stream availability does not imply download permission. SoundCloud downloads require the official API to return `downloadable=true` and a provider-issued `download_url`.

## Offline behavior

Local music, local playlists, queue state, listening history, imported LRC files and local settings remain available without a network connection. Media3 cache is bounded playback cache, not an exported offline copy of a protected streaming catalogue. Direct-file downloads require a user-confirmed right to save the file.

## YouTube, DRM and advertisements

- No detached YouTube/YouTube Music audio, hidden player, YouTube background audio or YouTube downloads.
- No Spotify extraction or offline file downloads.
- No DRM bypass, private endpoint scraping or hidden SoundCloud fallback.
- No Glitchik ad SDK, ad slots, advertising ID, sponsored placement or Glitchik-owned ad analytics. Ads and controls inside official third-party players remain under their providers' control and are not blocked or altered.
