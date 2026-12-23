Glitchik 0.21.0

## YouTube

The YouTube tab only passes a search or home URL to the official YouTube app when available, otherwise to the system browser. It does not embed or alter the player, suppress ads, extract media, enable background playback, or download YouTube content. The mascot is a separate original UI element and does not cover or replace YouTube's player controls.

## Visual identity

The current UI uses a neutral Material 3 layout with original Glitchik tokens and a simple play-symbol launcher icon. No third-party logos, artwork, fonts, or mascot characters are used in the interface.

## Third-party service boundaries

Service adapters must use documented, authorized APIs. Each adapter must expose only the operations allowed by that service and the user's access level. A unified UI does not imply permission to stream, download, or manipulate every provider's content.

## Downloads

The current implementation accepts user-provided direct HTTPS media-file URLs from non-streaming hosts and submits them to Android DownloadManager. It does not resolve web pages, playlists, HLS/DASH manifests, DRM, or streaming platform URLs. Users must have the rights to save the file. This is not yet the planned full download manager with a persistent queue and advanced pause/resume controls.
