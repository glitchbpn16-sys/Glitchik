# Third-party notices

## NewPipe Extractor
- Project: https://github.com/TeamNewPipe/NewPipeExtractor
- Version: v0.27.1
- License: GNU General Public License v3.0 or later (GPL-3.0-or-later).
- Used for public YouTube search metadata fallback and public PeerTube, Bandcamp and media.ccc.de catalogue/audio routes.
- It is not used to extract YouTube audio, Spotify audio or SoundCloud streams. SoundCloud stays on its separate official API gateway.
- Adapter: `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt`.

## Metrolist
- Project: https://github.com/MetrolistGroup/Metrolist
- License: GNU General Public License v3.0 (GPL-3.0).
- Selected Material 3 component patterns were adapted in the Glitchik UI; no Metrolist logos, brand assets or artwork are bundled.

## Project design system
- `DesignPresets22.kt` and `design-system/tokens.json` contain Glitchik-owned visual presets and design tokens.
- Presets are independent Glitchik styles; they do not bundle third-party service logos, proprietary artwork, fonts or voice recordings.

Glitchik is distributed under GPL-3.0. Keep upstream license notices and comply with GPL-3.0-or-later obligations for NewPipe Extractor when redistributing builds.
