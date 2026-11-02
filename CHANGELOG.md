# Changelog

## 0.9.0 — Online + local playback

- Added a dedicated Online destination with an open-media catalogue based on Internet Archive search and item metadata.
- Added online audio playback in the same Media3 queue as local audio; seek, next/previous, shuffle, repeat, speed, background audio and system media controls use the existing player session.
- Added an in-app Media3 video player for supported Internet Archive files.
- Added downloads for direct Internet Archive media files only, limited to recognised Creative Commons / Public Domain licence metadata, with an explicit rights confirmation and Android DownloadManager. Wi-Fi-only is enabled by default.
- Added a read-only SponsorBlock companion with SHA-256-prefix lookup, segment categories/timestamps/votes and official YouTube timestamp handoff.
- Added attribution for SponsorBlock contributors and documented CC BY-NC-SA 4.0 requirements.
- Improved the Home screen to expose online and local-library playback as first-class destinations.
- Bumped app version to 0.9.0 (versionCode 12).

## 0.8.2
- Added a quick-access launcher section for external services; shortcuts are not account connections.
- Added Android Lint to the CI verification pipeline.
- Improved external-volume music scanning and import error handling.
- Added persistent DataStore appearance settings and local playback resumption.
- Removed the generic arbitrary-URL downloader; 0.9.0 adds only a narrow open-licence archive download flow.

## Earlier development
- Rebuilt the full-screen player, queue, repeat and speed controls.
- Added Room-backed local library, MediaStore scan and document picker.
- Added Preferences DataStore, Energy Saver, Material 3 Expressive and Liquid Glass design presets.
- Added provider boundaries for Spotify, YouTube, SoundCloud, VK and other third-party services.
