# Third-party notices

## NewPipe Extractor
- Project: https://github.com/TeamNewPipe/NewPipeExtractor
- Version: v0.27.1 (pinned in `app/build.gradle.kts`)
- License: GNU General Public License v3.0 or later (GPL-3.0-or-later).
- Usage: public metadata search for YouTube/YouTube Music, PeerTube, Bandcamp and media.ccc.de; on-selection audio stream lookup for PeerTube, Bandcamp and media.ccc.de only.
- Adapter: `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt`.
- Download gate: `app/src/main/java/com/glitchik/app/ExtractorDownloadPolicy.kt` plus PeerTube instance API checks in the adapter.
- SoundCloud remains on its separate official API gateway. Spotify protected audio is not extracted. YouTube remains on the official visible player.
- The dependency is not modified in this repository. Preserve its GPL-3.0-or-later notice and upstream license when redistributing.

## Metrolist
- Project: https://github.com/MetrolistGroup/Metrolist
- License: GNU General Public License v3.0 (GPL-3.0).
- Selected Material 3 component patterns were adapted in the Glitchik UI; no Metrolist logos, brand assets or artwork are bundled.

## Player product research
- Sona: https://github.com/LhacenMed/Sona — GPL-3.0. Reviewed for M3U playlist workflow, library organization and sleep-timer ideas. No source files or artwork copied.
- Chocola: https://github.com/sosauce/Chocola — GPL-3.0. Reviewed for speed/pitch and timer product ideas. No source files, images or fonts copied.
- PixelPlayerOSS: https://github.com/PixelPlayerHQ/PixelPlayerOSS — GPL-3.0-or-later. Reviewed for self-hosted music-server architecture and local smart-mix ideas. No source files copied.
- OmniTune: https://github.com/soupashh-ship-it/OmniTune — reviewed for Media3/background playback and synced-lyrics feature patterns. No source files copied.

## Project design system
- `DesignPresets22.kt` and `design-system/tokens.json` contain Glitchik-owned visual presets and design tokens.
- Presets are independent Glitchik styles; they do not bundle third-party service logos, proprietary artwork, fonts or voice recordings.

Glitchik is distributed under GPL-3.0. Keep this notice and upstream license notices when redistributing builds. Do not copy third-party source, images, fonts, audio, logos or exact screen compositions unless the precise licence and all obligations have been reviewed.
