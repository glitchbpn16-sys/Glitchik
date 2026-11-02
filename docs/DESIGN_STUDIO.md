# Design Studio: style profiles and customization

## Purpose

Glitchik offers a selection of original theme kits for users who prefer different visual moods. Names below identify the requested public reference category only; no third-party app source, screen geometry, logos, artwork, typefaces, icons, text, animations, or assets are copied.

## Included style kits

- Glitchik: original translucent-glass identity.
- Calm Drift: calm, muted, minimal palette.
- Mono Grid: geometric, high-contrast monochrome.
- Night Pulse: dark musical palette with a soft green accent.
- Amber Wave: warm graphite with an orange accent.
- Coral Stage: dark stage with coral accents.
- Pulse Green: deep graphite with a fresh green accent.
- Blue Forge: cool blue-steel palette.
- Violet Hub: slate tones with lavender accents.
- Ocean Blue: cool blue surfaces.
- Skyline: airy cyan and deep blue.
- Soft Pixel: softened Material You-inspired colors.
- Plum Mint: dark plum with mint accents.

The neutral names are the labels shown in the app. They are original Glitchik theme names and do not suggest affiliation with the services whose general visual moods informed the requirements.

These are independent design systems. Each profile changes more than colors: panel treatment, card geometry, player artwork size and shape, player composition, navigation silhouette, and library density. The profile cards show a compact original preview. No source, logo, proprietary layout, artwork, or assets are copied.

## Customization available

- Choose the visual rendering engine: Liquid Glass or Material 3 Expressive.
- Choose any style kit above.
- Choose a separate accent pair and surface material: glass, soft matte, or solid.
- Override the accent, background, and panel colors with HEX values (#RRGGBB or #AARRGGBB).
- Set a custom corner radius from 1 to 36 dp, or return to the selected profile's default geometry.
- Settings are stored locally in Preferences DataStore.
- Import/export of a versioned Glitchik theme JSON file through Android's system document picker, containing appearance settings and independent component overrides, including the optional corner-radius override.

Future theme-editor work may add freeform drag-and-drop component rearrangement, typography controls, per-screen layout editing, more shape and spacing parameters, and a browsable theme gallery. Those are not claimed as implemented in this milestone.

## Playback, advertising and downloads

Glitchik does not inject ads or add promotional blocks into its local music player. Its Gradle dependencies contain no advertising SDK. Local files can play without an account, paid subscription, or network connection; playback is designed to continue outside the Activity through AndroidX Media3 MediaSessionService.

This does not remove ads from third-party apps or websites that Glitchik opens. The terms, ads, subscription requirements, and background/offline capabilities of each provider remain controlled by that provider.

Downloads currently use Android DownloadManager for direct HTTPS links to supported audio/video files where the user has the right to save the file. Glitchik does not extract media from streaming-service pages, download protected streams, bypass DRM, or replace a provider's official offline feature.

## Clean-room and provenance

All style token values, preview cards, and rendering code are independently authored for Glitchik. The named products are behavior/mood references only. See [CLEAN_ROOM_AND_OPEN_SOURCE.md](CLEAN_ROOM_AND_OPEN_SOURCE.md) for the clean-room workflow, licensing notes, and legal limitations.
