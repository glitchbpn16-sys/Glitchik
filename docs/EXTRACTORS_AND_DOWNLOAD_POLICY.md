# Playback, provider and download policy

## Provider boundary

Glitchik does not scrape service pages, resolve private endpoints, or use media extractors to turn catalogue pages into audio streams. Online results are not automatically playable or downloadable.

- **Spotify:** official Web API metadata and remote playback control on an active Spotify Connect device. Spotify audio stays in Spotify and is not downloaded into Glitchik.
- **YouTube / YouTube Music:** official YouTube Data API v3 metadata search, then the official visible YouTube IFrame player. Search requires a configured API key. No detached audio, hidden playback, background audio, offline copies, page extraction or ad suppression.
- **SoundCloud:** registered OAuth/API route through the configured HTTPS gateway. Media3 playback is enabled only for provider-authorized stream URLs; downloads require the official API to return `downloadable=true` and a provider-issued `download_url`.
- **Local files:** Media3 plays files selected by the user or indexed from Android MediaStore. Direct HTTPS downloads require the user to confirm they have the right to save that file.

## Offline behavior

Local music, local playlists, queue state, listening history, imported LRC files and local settings remain available without a network connection. Media3 cache is bounded and stores playback cache entries; it is not an exported offline copy of a protected streaming catalogue. A stream URL or an artwork URL does not imply a right to save the underlying work.

## Download safeguards

- No downloads from Spotify, YouTube, YouTube Music pages, SoundCloud pages or DRM-protected manifests.
- No HLS/DASH stream-to-file conversion, private API scraping or hidden page extraction.
- Direct-file downloads require HTTPS, a recognized media-file format, and in-app user confirmation of download rights.
- SoundCloud downloads require both `downloadable=true` and the provider-issued `download_url` from the official API route.
- A download action is visible only when the relevant provider actually supports it.

## Advertisements

The Glitchik APK includes no ad SDK, ad slots, advertising identifier, sponsored placement or ad analytics. Ads and subscription rules belonging to third-party services remain inside their official player surfaces and are not blocked, skipped or altered by Glitchik.
