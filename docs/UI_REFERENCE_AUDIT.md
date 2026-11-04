# Glitchik UI reference and clean-room audit

**Review date:** 2026-11-04  
**Purpose:** document inspiration sources and reuse boundaries for Glitchik's independent UI system.

## Review method and limits

This is a source-and-documentation audit, not a legal opinion and not a claim that every application was installed and inspected screen-by-screen. Public README files, repository license files, official project pages and store listings were checked where available. A few names are ambiguous or have no verifiable public source. The connected browser could list the user's Notion, CodeLazr and SpawnDroid tabs, but the extension did not grant permission to read their contents.

Glitchik uses independent Kotlin/Compose components and its own tokens. No source code, logos, fonts, icon sets, screenshots, artwork, or other assets from the reference apps were copied into the UI Builder changes in this branch.

## Reference inventory

| Reference | Public source / license status | Useful high-level design or product ideas | Glitchik decision |
|---|---|---|---|
| Stash | [rawnaldclark/Stash](https://github.com/rawnaldclark/Stash) — GPL-3.0 | Home/library organization, daily discovery areas, player, synchronized lyrics and listening recap. | Consider modular home sections and a readable player/library hierarchy. No source or artwork reuse. |
| Koda | [Ivorisnoob/Koda](https://github.com/Ivorisnoob/Koda) — GPL-3.0. The name is ambiguous: a separate store app called Koda - Offline Music Player also exists. | Material 3 Expressive approach, multiple player styles and separate music/video workflows in the source project. | Use the general idea of selectable player layouts, not its exact screens. Confirm the intended Koda app before making a more specific comparison. |
| Raazi Music Player | [israrxy/Raazi](https://github.com/israrxy/Raazi) — GPL-3.0 | Privacy-first framing, local playlists, Material 3 and a simple playback path. | Keep local playback first-class and settings transparent. |
| Blazify | [rajendra7169/blazify](https://github.com/rajendra7169/blazify) — GPL-3.0 | Multiple player styles, lyrics, equalizer and a broad feature set across device sizes. | Use configurable component slots and player-layout presets as product concepts. |
| Square | [Lelonio/Square](https://github.com/Lelonio/Square) — GPL-3.0 | Distinct player, lyrics, effects, artist, album and glass-settings areas. | Make player sub-screens and sound settings separate composable modules; do not mirror its Spotify-like trade dress. |
| Outify | [iTomKo/Outify](https://github.com/iTomKo/Outify) — GPL-3.0 | Material 3 presentation and separation of the Android UI from a Rust playback implementation. | Consider clear separation between UI and provider/audio adapters. Do not import source code. |
| SoundCrowd | [soundcrowd/soundcrowd](https://github.com/soundcrowd/soundcrowd) — GPL-3.0 | Waveform seeking and cue markers for long mixes, live sets and audiobooks. | Potential future waveform/cue component for local audio. |
| Rustify | [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) — GPL-3.0 | Native audio-core architecture. | Treat native processing as a separate optional module; no code reuse. |
| Sipmusic | No unambiguous official project/repository/license verified during this review. | Not enough reliable evidence to make a design claim. | Leave unimplemented as a named reference until an official URL or screenshot is supplied. |
| Namida | [namidaco/namida](https://github.com/namidaco/namida) — source-available repository with a restrictive project EULA. It limits use to personal purposes and restricts code reuse, redistribution and rebranding. | Waveform seekbar, visual thumbnails, mini-player motion and broad media-library organization. | Visual research only. Do not copy code, package, branding or assets. |
| NØTE / Note | [SJbuilds04/NOTE](https://github.com/SJbuilds04/NOTE) — GPL-3.0-or-later. | Straightforward search → queue → playback, background controls, local playlists/history. | Favor direct, low-friction interaction and an obvious queue. |
| Convx | [cosmictaserdev-creator/Convx](https://github.com/cosmictaserdev-creator/Convx) — GPL-3.0. | Calm glass-inspired surfaces and a component-oriented player presentation. | Keep glass as an optional material, not a universal card treatment. |
| Spotufi | [fr0stb1rd/Spotufi](https://github.com/fr0stb1rd/Spotufi) — GPL-3.0; repository was reported archived in the review sources. | Queue, crossfade and DJ-style controls. | Treat advanced playback controls as independent optional modules; no source reuse. |
| Spotilol | [lyssadev/Spotilol](https://github.com/lyssadev/Spotilol) — no LICENSE file found in the repository. | Public site describes a WebView wrapper and features including ad filtering and media acquisition. | No source, branding or assets reused. Do not implement ad/DRM circumvention or extraction of protected service streams. |
| Spotui | [Spotui/Spotui](https://github.com/Spotui/Spotui) — GPL-3.0; README explicitly describes a Spotify-like clone and credits other projects. | Useful as an example of how a single player can expose lyrics and queue state. | Do not replicate Spotify's screen composition, logos, colours or iconography. |
| Spotify | Proprietary service. Official design/branding rules are published by Spotify for Developers. | Familiar media controls, library navigation and provider-authorized account/playback flows. | Use official APIs/SDKs only within their current permissions. No clone-like UI or Spotify marks. |
| Musify | [gokadzev/Musify](https://github.com/gokadzev/Musify) — LICENSE file is GPL-3.0. Its README also contains additional wording about commercial redistribution, so any direct code use would require careful license review. | Material You colors, offline/local library, lyrics, equalizer, playlist import/export. | Use high-level feature ideas only; no code reuse. |
| PixelPlayer | [PixelPlayerHQ/PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer) — proprietary license permits personal, non-commercial study and restricts redistribution/derivatives/commercial use without permission. A separate PixelPlayerOSS project is not the same license. | Dynamic colour, rounded-corner and navigation customization, player interactions. | UI configuration is an independent Glitchik implementation; no source or assets reused. |
| MusicOS 26 | [Google Play listing](https://play.google.com/store/apps/details?id=com.frostedglass.musicos) is public; no public source repository or reuse license was verified. | Liquid-glass surfaces, album-art backgrounds and lyric-oriented presentation. | Use only broad material/lighting principles, not the distinctive interface or assets. |
| Yuma Player | [MuwMx/YumaPlayer](https://github.com/MuwMx/YumaPlayer) — GPL-3.0. | Its README describes a custom design system, floating surfaces, morphing headers, dual sheets for lyrics/queue and gesture-based player progress. | Consider independent swipeable queue/lyrics sheets and responsive headers; no GPL code copied. |
| Meld | [unrayed/Meld](https://github.com/unrayed/Meld) — GPL-3.0. | Separate discovery/library sources and recommendation-driven home content. | Provider adapters remain isolated; never blend provider content where terms disallow it. |
| MySpoti | [kota-zo/myspoti](https://github.com/kota-zo/myspoti) — GPL-3.0. | Distinct home/player presentation modes and artist/library views. | Use only the idea of user-selectable layouts. Do not adopt ad-blocking or source-extension behavior that conflicts with provider terms. |
| YouTube Music | Proprietary Google service. | Search, playlists, video/music switching and service-native account flows. | Keep playback, account and offline features inside official supported surfaces/API permissions. |
| YouTube Music ReVanced | Unofficial modified client/patch ecosystem; no source or assets are used by Glitchik. | No design/code dependency. | Do not copy patches, extract protected media, bypass ads or reproduce unofficial modifications. |

## Clean-room implementation rules

1. Observe high-level user needs and generic interaction patterns; write a neutral feature specification before implementation.
2. Implement independently with Glitchik's own Compose components, tokens, naming, artwork and motion. Do not paste third-party code, screenshots, vectors, fonts, or extracted assets.
3. Maintain per-dependency license records and keep third-party libraries separate from app UI. Review notices and source-disclosure duties before adding any dependency.
4. Treat provider APIs, branding and media rights separately from UI design. A visual redesign does not grant permission to access, copy, download or redistribute provider content.
5. Keep a dated record of decisions and test that the result is recognizably Glitchik rather than a pixel-level reproduction of any one app.

A clean-room process can reduce copying risk, but it is not a guarantee against legal claims. Before public distribution, review the final product's assets, branding, dependency notices, provider terms and applicable law with a qualified adviser.

## UI Builder delivered on the feature branch

The initial builder in this branch provides persistent controls for:
- global component corner radius;
- layout density;
- navigation presentation (bar, floating dock, minimal);
- album-art shape;
- compact mini-player;
- Blobby mascot visibility;
- live preview, reset and JSON export.

Preferences are stored locally in the existing Glitchik preferences file. These controls are original Glitchik configuration options, not downloadable copies of reference-app themes.
