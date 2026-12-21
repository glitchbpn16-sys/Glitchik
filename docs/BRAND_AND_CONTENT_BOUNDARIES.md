Glitchik 0.7.0

## YouTube

The YouTube client plays videos exclusively through YouTube's **official embedded player** (the same iframe player youtube.com uses) inside a dedicated WebView activity. Playback, seeking, speed and captions are driven through the player's public JavaScript API; SponsorBlock skips community segments through that same public `seekTo()` API. Background audio works by keeping the official player alive with a platform MediaSession — the media itself never leaves the official player.

The client does not extract or scrape media streams, does not interact with DRM, does not download YouTube content, and does not suppress YouTube's own advertising. SponsorBlock segments are a separate community database and are never conflated with YouTube ads. Quality selection is best-effort (YouTube negotiates quality for embeds) and audio-track selection is not exposed by the embed API — the UI states this instead of showing fake controls. The mascot is a separate original UI element and does not cover or replace YouTube's player controls.

## Mascot and voice

Blobby is an original pink translucent drop mascot. Its visual and voice are not copied from Kirby or any other protected character. The mascot's short Russian greeting uses Android TextToSpeech with increased pitch; the actual timbre depends on the speech engine installed on the device.

## Third-party service boundaries

Service adapters must use documented, authorized APIs. Each adapter must expose only the operations allowed by that service and the user's access level. A unified UI does not imply permission to stream, download, or manipulate every provider's content.

## Downloads

The current implementation accepts user-provided direct HTTPS media-file URLs from non-streaming hosts and submits them to Android DownloadManager. It does not resolve web pages, playlists, HLS/DASH manifests, DRM, or streaming platform URLs. Users must have the rights to save the file. This is not yet the planned full download manager with a persistent queue and advanced pause/resume controls.
