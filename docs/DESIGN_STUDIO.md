# Design Studio: style profiles and customization

## Purpose

Glitchik provides 45 independently authored theme profiles. Product names identify requested visual references only; the selected profile is an original Glitchik design system. No third-party source code, logos, proprietary fonts, artwork, icons, screenshots, copy, or exact screen compositions are included.

## Included style profiles

### Music-player references

- Glitchik — original translucent-glass identity.
- Koda · Calm Drift — muted minimal palette.
- Square · Mono Grid — geometric monochrome.
- MySpoti · Night Pulse — dark green musical palette.
- SoundCloud · Amber Wave — warm graphite and orange accent.
- YouTube Music · Coral Stage — dark poster-inspired presentation.
- Spotify · Pulse Green — deep graphite and green accent.
- Blue Forge — cool blue-steel surfaces.
- Violet Hub — slate and lavender accents.
- Ocean Blue — cool blue surfaces.
- Skyline — airy cyan and deep blue.
- PixelPlayer · Soft Pixel — softened Material You palette.
- Meld · Plum Mint — plum surfaces and mint highlights.
- Yuma Player — glass-like layered panels and full-cover composition.
- Kitchen Player — warm home-audio palette and accessible, larger controls.
- Convx — cool blue-violet glass surfaces.
- Namida Player — green/teal waveform-inspired palette and compact library.
- Simple Music — restrained local-player palette and compact lists.
- Music — neutral system music palette.
- Raazi Music Player — warm copper and amber accents.
- Blazify — vivid blue musical stage.
- Stash — dark library with violet accents.
- YMA — neutral dark palette with gold accents.
- SPOTUI — compact green music-library palette.
- Musify — soft violet/blue gradients.
- MusicPS 26 — dark library with icy blue accent.
- Lyra — soft indigo and cyan surfaces.

### Other app / product references

- ChatGPT — calm neutral conversation mood and light surfaces.
- Gmail — clean light surfaces, blue accent and compact list geometry.
- Google Calendar — event-grid mood and coloured markers.
- Canva — violet/blue creative canvas with gradient surfaces.
- Adobe — dark graphite editor mood with restrained red accent.
- AI Voice Generator — waveform-inspired audio surfaces and teal/blue highlights.
- OpenArt — dark art-gallery palette with vibrant gradients.
- Picsart — expressive pink/violet creative palette.
- Code — terminal-inspired graphite, compact geometry and green status accents.
- Test Android Apps — technical test-panel palette and device-oriented composition.
- Mobile App Builder — light blue component-builder palette and modular cards.
- Ramus — dark emulator/device-lab palette with violet and green accents.
- GitHub — light repository workspace with blue and green state accents.
- Figma — light canvas/editor palette with multicolour markers.
- OpenAI Platform — dark developer-console palette with mint highlights.
- Note — warm paper-like light palette and simple lists.
- ProNote — light work-panel palette with crisp separation.
- Clean ROM — generic AOSP-inspired system palette. This is a theme only, not a firmware image, ROM port, or installation tool.

Names such as Kitchen Player, YMA, and ProNote may refer to different products in different contexts. Their profiles are visual mood boards, not claims of exact product compatibility or official affiliation.

## How profiles affect the UI

Each style changes more than a background colour. Profiles supply their own:
- light or dark Material colour scheme;
- panel gradient/treatment and border contrast;
- corner geometry and component shape language;
- player artwork shape and composition;
- navigation silhouette and media-list density;
- ambient accent glows used by Liquid Glass and Material 3 Expressive.

Design Studio includes a searchable profile list and previews. The active profile is stored in Preferences DataStore and is included in the versioned appearance JSON export/import.

## Customization available

- Choose the visual rendering engine: Liquid Glass or Material 3 Expressive.
- Choose any of the 45 style profiles.
- Choose a separate accent pair and surface material: glass, soft matte, or solid.
- Override accent, background, and panel colours with HEX values (#RRGGBB or #AARRGGBB).
- Set a custom corner radius from 1 to 36 dp, or return to the selected profile's default geometry.
- Override navigation, player composition, artwork shape, and library density independently.
- Import/export the appearance configuration through Android's system document picker.

Freeform drag-and-drop editing of every UI element and a typography editor remain future work.

## Player actions

The player currently includes a sleep timer with 15/30/45/60/90/120-minute presets and an Android share sheet for track title/artist metadata. Sharing metadata does not upload or copy the audio file and is not the proprietary Spotify Codes format.

Features such as synchronized lyrics, waveform extraction from audio, crossfade/automix, a full parametric equalizer, and a networked multi-room receiver are not claimed as implemented. They require separate implementations and compatibility/licensing checks.

## Playback, advertising and downloads

Glitchik does not inject ads or add promotional blocks into its local music player. Local files can play without an account, paid subscription, or network connection. Playback is designed to continue outside the Activity through AndroidX Media3 MediaSessionService.

This does not remove ads from third-party apps or websites that Glitchik opens. Provider terms, ads, subscriptions, and background/offline capabilities remain controlled by each provider.

Online catalogue downloads are restricted to supported direct Internet Archive files with recognised open-licence metadata and a rights confirmation. Glitchik does not extract media from streaming-service pages, download protected streams, bypass DRM, or replace a provider's official offline feature.

## Clean-room and provenance

All style tokens, preview cards, colours, shapes and rendering code are independently authored for Glitchik. Names indicate broad visual references only, not affiliation or endorsement. See [CLEAN_ROOM_AND_OPEN_SOURCE.md](CLEAN_ROOM_AND_OPEN_SOURCE.md) for the clean-room workflow, licence notes and legal limitations.
