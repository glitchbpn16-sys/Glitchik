# Extractors, playback and downloads

## Extractor adapters

Glitchik uses NewPipe Extractor v0.27.1 for public catalogue metadata and public audio-stream resolution on these non-YouTube sources:

- **PeerTube** — federated public search via Sepia; public audio streams are resolved on selection.
- **Bandcamp** — public search and playback of the stream the page exposes. A preview/limited stream remains limited.
- **media.ccc.de** — public talk/audio catalogue and available audio streams.
- **YouTube / YouTube Music** — metadata search only. The app continues to open the official visible YouTube player.
- **SoundCloud** — the dedicated HTTPS gateway and official API flow remain in use; NewPipe is not used as a second route around that integration.
- **Spotify** — official Web API metadata and Spotify Connect controls only; protected audio is not extracted.

The extractor returns audio stream URLs only after the user selects a result. Media3 plays those URLs through the existing playback service. HLS/DASH streams can be played where Media3 supports the format; they are not treated as ordinary downloadable files.

## Download policy

PeerTube audio download is allowed only when all checks pass:

1. The PeerTube video detail API reports `downloadEnabled=true`.
2. The declared licence ID is one of PeerTube's standard Creative Commons licences or Public Domain Dedication (IDs 1–7).
3. NewPipe resolves a direct HTTPS audio stream using progressive HTTP and a supported audio file format.

If any condition fails, the app refuses the download. A normal HLS/DASH playback manifest is never passed to DownloadManager as though it were a file.

SoundCloud downloads continue to require the official API's `downloadable=true` flag and provider-issued `download_url`. Bandcamp and media.ccc.de currently support playback only in this integration; their extractor output is not assumed to grant offline-download rights.

The existing user-supplied direct HTTPS download flow remains available only after the user confirms they have the right to save that file. It stores the original bytes and does not transcode, strip a soundtrack from a video, bypass DRM or turn a streaming page into a download.

## SponsorBlock

SponsorBlock is a timestamp database/API: it returns segment start/end times for a video ID; it does not provide audio bytes or an extractor. The current YouTube path uses the official visible player, so Glitchik does not detach YouTube audio into Media3, create an offline audio copy, hide the video, or alter the official player to suppress ads. SponsorBlock auto-skipping is therefore not wired into the YouTube player path.

## Explicit exclusions

- No YouTube / YouTube Music audio extraction, background-audio conversion, offline copies or stream downloads.
- No Spotify audio extraction or offline file download.
- No SoundCloud extractor fallback when the official gateway denies a stream or download.
- No generic download button for Bandcamp/media.ccc.de just because a stream URL exists.
- No manifest/torrent URL is sent to DownloadManager as a normal audio file.
