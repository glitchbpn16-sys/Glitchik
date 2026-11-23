# Third-party notices

## NewPipe Extractor

- Project: https://github.com/TeamNewPipe/NewPipeExtractor
- Version pinned by Glitchik: v0.27.1
- License: GNU General Public License v3.0 or later (GPL-3.0-or-later)
- Used for: public YouTube Music, YouTube and SoundCloud catalogue metadata and provider-returned audio stream resolution.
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

## Music.axs (PGAxis MusicPlayer)

- Project: https://github.com/PGAxis/MusicPlayer
- License: GNU General Public License v3.0 (GPL-3.0)
- Adapted source files:
  - `app/src/main/java/com/glitchik/app/theme/MusicAxsColors.kt`
  - `app/src/main/java/com/glitchik/app/theme/MusicAxsColorSchemes.kt`
- Reused material: source color tokens and Material 3 color schemes (Cyan, Grayscale, Ember, Aether, Phosphor, Chalk, Soleil, Bordo, Void).
- No Music.axs logo or proprietary assets are included.

Glitchik is distributed under GPL-3.0. Keep this notice and the upstream license notices when redistributing builds. NewPipe Extractor is used for public catalogue lookup and provider-issued streams; it is not a login adapter.

Provider restrictions remain in force: Spotify's official API does not expose raw audio files; YouTube and SoundCloud stream URLs are used only for in-app playback here, not offline downloading. The existing direct-file downloader remains available for HTTPS files the user is authorized to save.
