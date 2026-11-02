# Design Studio: style profiles and customization

## Purpose

Glitchik provides 28 independent theme profiles. App and product names identify the visual reference requested by the user; each profile is an original Glitchik design system. No third-party source code, logos, proprietary fonts, artwork, icons, text, screenshots, or exact screen layouts are copied.

## Included style profiles

### Original and music-oriented profiles

- Glitchik — original translucent-glass identity.
- Calm Drift — muted minimal palette.
- Mono Grid — geometric monochrome.
- Night Pulse — dark green musical palette.
- Amber Wave — warm graphite with amber accents.
- Coral Stage — dark poster-inspired presentation.
- Pulse Green — dark green playlist mood.
- Blue Forge — cool blue-steel surfaces.
- Violet Hub — slate and lavender accents.
- Ocean Blue — cool blue surfaces.
- Skyline — airy cyan and deep blue.
- Soft Pixel — softened Material You-inspired colours.
- Plum Mint — plum surfaces and mint highlights.

### App-inspired profiles requested for the Design Studio

- ChatGPT — calm neutral conversation mood; light surfaces and green accent.
- Gmail — clean light surfaces, blue accent, compact list geometry.
- Google Calendar — event-grid mood, coloured markers, crisp cards.
- Canva — violet/blue creative canvas with gradient surfaces.
- Adobe — dark graphite editing workspace with restrained red accent.
- AI Voice Generator — waveform-inspired audio surfaces and teal/blue highlights.
- OpenArt — dark art-gallery palette with vibrant accent gradients.
- Picsart — expressive pink/violet creative palette.
- Code — terminal-inspired graphite, compact geometry and green status accents.
- Test Android Apps — technical testing-panel palette and compact device-oriented composition.
- Mobile App Builder — light blue component-builder palette and modular card geometry.
- Ramus — dark emulator/device-lab palette with violet and green accents.
- Spotify — existing dark green playlist-oriented profile.
- GitHub — light repository workspace with blue link and green state accents.
- Figma — light canvas/editor palette with multicolour visual markers.
- OpenAI Platform — dark developer-console palette with mint highlights.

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
- Choose any of the 28 style profiles.
- Choose a separate accent pair and surface material: glass, soft matte, or solid.
- Override the accent, background, and panel colours with HEX values (#RRGGBB or #AARRGGBB).
- Set a custom corner radius from 1 to 36 dp, or return to the selected profile's default geometry.
- Override navigation, player composition, artwork shape, and library density independently.
- Import/export the appearance configuration through Android's system document picker.

Freeform drag-and-drop editing of every UI element and a typography editor remain future work; they are not claimed as implemented.

## Playback, advertising and downloads

Glitchik does not inject ads or add promotional blocks into its local music player. Local files can play without an account, paid subscription, or network connection. Playback is designed to continue outside the Activity through AndroidX Media3 MediaSessionService.

This does not remove ads from third-party apps or websites that Glitchik opens. Provider terms, ads, subscriptions, and background/offline capabilities remain controlled by each provider.

Online catalogue downloads are restricted to supported direct Internet Archive files with recognised open-licence metadata and a rights confirmation. Glitchik does not extract media from streaming-service pages, download protected streams, bypass DRM, or replace a provider's official offline feature.

## Clean-room and provenance

All style tokens, preview cards, colours, shapes and rendering code are independently authored for Glitchik. Names indicate broad visual references only, not affiliation or endorsement. See [CLEAN_ROOM_AND_OPEN_SOURCE.md](CLEAN_ROOM_AND_OPEN_SOURCE.md) for the clean-room workflow, licence notes and legal limitations.
