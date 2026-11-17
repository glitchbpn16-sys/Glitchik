# Glitchik — reference app inventory (clean-room)

This catalog records the exact public projects found during research. It is a
product-research index, not a list of dependencies. Do not copy source code,
assets, screen layouts, proprietary endpoints, credentials, or stream resolvers
from these projects. Reimplement only independently specified, lawful product
requirements and documented provider integrations.

## Confirmed candidates

| Name supplied | Public project identified | Publicly described strengths worth studying | License / status notes | Glitchik treatment |
|---|---|---|---|---|
| Meld | [FrancescoGrazioso/Meld](https://github.com/FrancescoGrazioso/Meld) (also several forks, including [nahalewski/Meld](https://github.com/nahalewski/Meld)) | Spotify-powered discovery with YouTube Music catalog, smart matching, queues, lyrics, library and Material 3 | GPL-3.0; multiple forks/branches exist, so confirm which fork is the user's reference | Study product requirements only; no source reuse |
| Yuma / YumaPlayer | [MuwMx/YumaPlayer](https://github.com/MuwMx/YumaPlayer) | Hybrid catalog, glass-like visual language, gesture-driven queue/lyrics sheets, adaptive mini-player, local playback, DSP/EQ | GPL-3.0; early public beta described by its releases | Study interaction requirements and performance; no source/assets reuse |
| Spotilol | [Spotilol project site](https://spotilol.vercel.app/) | Compact Spotify Web Player wrapper, system media controls, Android Auto, AMOLED mode, account switching | Site says source is open, but third-party project directory reports all-rights-reserved/no reuse licence; verify exact repo/licence before any code use | UI/controls research only. Do not reproduce ad blocking or subscription/advertisement circumvention |
| Outify | [iTomKo/Outify](https://github.com/iTomKo/Outify) | Spotify-specific client using a Rust/librespot audio backend, Material 3 UI | GPL-3.0; README states Premium account required and project is early-development | Study modular engine boundaries only; do not promise non-Premium Spotify streaming |
| Rustify | [PabloSoage/Rustify](https://github.com/PabloSoage/Rustify) | Kotlin/Compose front end with native Rust core, backend plug-in chain, diagnostics, local cache and tests | GPL-3.0 | Study modular architecture and test strategy only; independently implement |
| SoundCrowd | [soundcrowd/soundcrowd](https://github.com/soundcrowd/soundcrowd) | Long-form listening, waveforms, gesture seeking, cue points, track identification and provider modules | GPL-3.0; repository includes provider submodules | Study waveform/cue-point requirements; no code reuse |
| MySpoti / My Spoty | [kota-zo/myspoti](https://github.com/kota-zo/myspoti) | Native Compose client, separated provider API contracts, queue/crossfade, Android Auto, tablet/foldable layouts and extension isolation | GPL-3.0; README describes some ad-blocking behavior as contrary to Spotify terms | Study API boundaries, UI and extension security. Do not implement ad blocking or restrictions circumvention |
| Spotufi | [fr0stb1rd/Spotufi](https://github.com/fr0stb1rd/Spotufi) | MVVM, Media3, queue/session persistence, crossfade, quality controls, lyrics and caching | GPL-3.0; repository archived 19 August 2026 | Study queue/persistence and audio UX only; do not reuse stream resolvers or unauthorized extraction |
| Raazy Music Player (possible match: Raazi) | [israrxy/Raazi](https://github.com/israrxy/Raazi) | Compose/Kotlin, local playlists, background playback, privacy-first presentation | GPL-3.0; its actual project name is spelled “Raazi”, not “Raazy”; confirm this is the app intended | Study local-library and privacy requirements only; do not copy extraction-based YouTube playback |

## Provider source: SoundCloud

- Official developer guide: https://developers.soundcloud.com/docs
- Uses OAuth 2.1 with PKCE and registered applications.
- API documents search, user resources, playlists, and playback-related endpoints.
- Custom-player streaming is conditional: a track must expose a permitted stream/transcoding; blocked, paywalled, or geo-restricted tracks are not playable through that path.
- Required attribution for custom playback includes uploader credit, SoundCloud source credit, and a link to the original work.
- Glitchik must use only API access and playback paths explicitly allowed for its registered application. Keep SoundCloud as a dedicated provider adapter; do not treat SoundCloud URLs as arbitrary direct audio files.

## Names still awaiting exact identification

The earlier list also contains: Lira, Spotiwow, Musify, SpotUI, MusicOS 26,
Pixel Player, Youma Player, Stash, Raze Music Player, Blazify, Square, Oltify,
SimpMusic, Namida, Spotofy, Convex and Note. “Mel” may be a shortened or
misspelled “Meld”; “Youma” may or may not mean “Yuma”; “Raze” may or may not
mean “Raazi”. Do not silently conflate similarly named apps. Add exact links
once identified.

## Feature requirements to evaluate independently

1. Unified search across enabled providers, with source labels and source
   permalinks retained on every result.
2. Separate provider capabilities, account state, token renewal, throttling,
   and errors; one provider failure must not stop local playback.
3. Local-first library and queue that remain usable with no network.
4. Full player with queue, lyrics state, audio effects, sleep timer and robust
   restore after process death.
5. Proper waveform seeking and cue markers for long mixes, behind an opt-in
   screen so normal playback stays lightweight.
6. Adaptable layouts for phone, landscape, tablets and resizable windows.
7. Testable extension/provider boundary with explicit host restrictions,
   redirect validation, bounded timeouts and no implicit trust of third-party
   plug-ins.
8. Battery-aware polling, cache quotas, bounded background work and diagnostics.

## Non-goals

- No ad blocking, ad skipping, Premium bypass or subscription evasion.
- No DRM circumvention or scraping private/undocumented endpoints.
- No downloading protected provider streams or extracting audio/video from
  service web pages.
- No copying proprietary UI, exact layouts, artwork, logos, fonts or voices.
- No third-party source reuse until the exact licence and all transitive
  dependency obligations are reviewed and Glitchik's own distribution licence
  is selected.

## Current project integration

The provider-neutral adapter contract is in
`app/src/main/java/com/glitchik/app/providers/`. This catalog informs the
next stages; it does not claim those integrations are implemented yet.
