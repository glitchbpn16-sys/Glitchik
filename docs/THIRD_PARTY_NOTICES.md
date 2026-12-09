# Third-party notices

## NewPipe Extractor

- Project: https://github.com/TeamNewPipe/NewPipeExtractor
- Version pinned by Glitchik: v0.27.1
- License: GNU General Public License v3.0 or later (GPL-3.0-or-later)
- Used for: public YouTube search metadata fallback when the user has not configured a YouTube Data API v3 key. The active UI does not use NewPipe to resolve YouTube or SoundCloud audio streams.
- Android adapter: `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt`
- The dependency is not modified in this project.

## Metrolist

- Project: https://github.com/MetrolistGroup/Metrolist
- License: GNU General Public License v3.0 (GPL-3.0)
- Adapted source files:
  - `androidApp/src/main/kotlin/com/metrolist/android/ui/component/FloatingTopAppBar.kt`
  - `androidApp/src/main/kotlin/com/metrolist/android/ui/component/Material3CardsGroup.kt`
- Glitchik adaptation: `app/src/main/java/com/glitchik/app/ui/design/MetrolistMaterialComponents.kt`
- Reused material: floating Material 3 title/action bar, tonal icon buttons, grouped cards with connected rounded-corner geometry and Material 3 typography.
- No Metrolist logos, trademarks or artwork are included.

## Project design system

- `DesignPresets22.kt` and `design-system/tokens.json` are project-owned theme presets and tokens, not copied third-party artwork.
- 22 palettes, surface families and per-theme component corner-radius tokens are shipped in the app.

Glitchik is distributed under GPL-3.0. Keep this notice and upstream license notices when redistributing builds. NewPipe Extractor is used only as a public YouTube metadata-search fallback; it is not an authentication, playback or download adapter in the active app flow.

Provider restrictions remain in force: Spotify audio remains within Spotify; YouTube results open in the official YouTube player; SoundCloud catalogue search and stream resolution require the configured HTTPS gateway. SoundCloud downloads are routed only through the official API when the track is explicitly marked `downloadable=true` and supplies a `download_url`. The direct-file downloader remains available for other HTTPS files the user is authorized to save.
