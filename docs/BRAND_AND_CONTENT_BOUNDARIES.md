Glitchik 0.7.0

## YouTube

The YouTube tab only passes a search or home URL to the official YouTube app when available, otherwise to the system browser. It does not embed or alter the player, suppress ads, extract media, enable background playback, or download YouTube content. The mascot is a separate original UI element and does not cover or replace YouTube's player controls.

## Mascot and voice

Blobby is an original pink translucent drop mascot. Its visual and voice are not copied from Kirby or any other protected character. The mascot's short Russian greeting uses Android TextToSpeech with increased pitch; the actual timbre depends on the speech engine installed on the device.

## Third-party service boundaries

Service adapters must use documented, authorized APIs. Each adapter must expose only the operations allowed by that service and the user's access level. A unified UI does not imply permission to stream, download, or manipulate every provider's content.

## Downloads

The current implementation accepts user-provided direct HTTPS media-file URLs from non-streaming hosts and submits them to Android DownloadManager. It does not resolve web pages, playlists, HLS/DASH manifests, DRM, or streaming platform URLs. Users must have the rights to save the file. This is not yet the planned full download manager with a persistent queue and advanced pause/resume controls.
