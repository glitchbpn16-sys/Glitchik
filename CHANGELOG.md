# Changelog

## 0.9.4 — Configurable mini-player dock

- Added top, bottom, left and right mini-player positions.
- Added a dedicated vertical side dock for left/right placement with Blobby, play/pause, search and progress.
- Reserved the selected dock edge so screen content remains readable and scrollable.
- Persisted the selected position in Preferences DataStore and theme JSON import/export; older themes continue to default to bottom.
- Added an Android instrumentation test for side-dock placement.
- Bumped app version to 0.9.4 (versionCode 16).

## 0.9.3 — Component-level UI builder

- Added independent Liquid Glass / Material 3 Expressive overrides for the full-screen player, mini-player, bottom navigation, and content cards/panels.
- Each component can follow the selected base preset or use either engine explicitly; the base presets remain separate and are not blended automatically.
- Persisted all four component overrides in Preferences DataStore and added backward-compatible theme JSON import/export fields.
- Moved debug APK artifact upload directly after APK assembly so later lint or emulator-test failures do not discard a successfully built APK.
- Bumped app version to 0.9.3 (versionCode 15).

## 0.9.2 — Expanded player styles and useful actions

- Expanded Design Studio from 28 to 45 original profiles, adding Yuma Player, Kitchen Player, Convx, Namida Player, Simple Music, Music, Raazi Music Player, Note, ProNote, Clean ROM, Blazify, Stash, YMA, SPOTUI, Musify, MusicPS 26 and Lyra.
- Renamed existing profiles so Koda, Square, MySpoti, SoundCloud, Spotify, PixelPlayer and Meld are visible by the names the user recognises.
- Added a sleep timer with 15/30/45/60/90/120-minute presets and a disable action.
- Added the native Android share sheet for the current track title and artist; it does not share the audio file or create proprietary Spotify Codes.
- Kept app-inspired profiles independent: no copied logos, source, fonts, assets or exact screen layouts.

## 0.9.1 — Expanded Design Studio

- Expanded the built-in theme library from 13 to 28 independent profiles.
- Added app-inspired styles for ChatGPT, Gmail, Google Calendar, Canva, Adobe, AI Voice Generator, OpenArt, Picsart, Code, Test Android Apps, Mobile App Builder, Ramus, GitHub, Figma and OpenAI Platform; the existing Spotify-inspired profile remains available.
- Added distinct light and dark Material color schemes with correct surface contrast for light themes.
- Added dedicated panel treatments, geometry, border language, navigation shape, artwork composition and player layout tokens to the new profiles.
- Added search/filter to Design Studio so the larger profile collection remains usable on a phone.
- Made ambient Liquid Glass / Expressive colour glows follow the selected profile's own accent palette.
- Added the original Glitchik launcher icon and explicit Android data-extraction rules.
- Replaced Kotlin's opt-in marker with AndroidX @OptIn for Media3 unstable APIs after the previous Android Lint report identified 10 opt-in errors.
- Bumped app version to 0.9.1 (versionCode 13).

## 0.9.0 — Online + local playback

- Added a dedicated Online destination with an open-media catalogue based on Internet Archive search and item metadata.
- Added online audio playback in the same Media3 queue as local audio; seek, next/previous, shuffle, repeat, speed, background audio and system media controls use the existing player session.
- Added an in-app Media3 video player for supported Internet Archive files.
- Added downloads for direct Internet Archive media files only, limited to recognised Creative Commons / Public Domain licence metadata, with an explicit rights confirmation and Android DownloadManager. Wi-Fi-only is enabled by default.
- Added a read-only SponsorBlock companion with SHA-256-prefix lookup, segment categories/timestamps/votes and official YouTube timestamp handoff.
- Added attribution for SponsorBlock contributors and documented CC BY-NC-SA 4.0 requirements.
- Improved the Home screen to expose online and local-library playback as first-class destinations.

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
