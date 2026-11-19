# Glitchik Design System 22

Version: 1.0.0  
Presets: 22  
Implementation source: `app/src/main/java/com/glitchik/app/DesignSystem.kt`  
Portable tokens: `design-system/tokens.json`

## Contents

- 22 independently named theme presets.
- Per-theme background, surface, elevated surface, primary, on-primary, secondary, text, muted and outline colours.
- Per-theme corner-radius token and surface-family token.
- Android Compose palette adapter: `VisualPreset`, `ThemeColors`, `GlitchPalette`, `paletteFor()`.
- UI surface treatment patterns used in Glitchik: glass, expressive, brutal, matte, neon, holographic, neumorphic, aurora, gradient, outline, paper, flat, pixel, industrial and pastel.

## Add to an Android Jetpack Compose app

Copy these source files into your app's design-system package:

- `DesignSystem.kt`
- Your own app-specific theme wrapper, adapting `GlitchPalette` to your Material 3 ColorScheme.

Example:

```kotlin
var preset by remember { mutableStateOf(VisualPreset.LIQUID_GLASS) }
val palette = remember(preset) { paletteFor(preset) }

MaterialTheme(
    colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        secondary = palette.secondary,
        background = palette.backgroundBottom,
        surface = palette.surfaceStrong,
        onSurface = palette.text,
        onSurfaceVariant = palette.muted
    )
) {
    // Your app content
}
```

## Use the JSON tokens

`tokens.json` is the portable source for design tools, web apps, native apps and generators. Each theme contains the same field names and ARGB hex notation. The Kotlin module remains the canonical Android Compose adapter.

## Quality notes

The presets are design foundations, not 22 separate full application layouts. Components should consume the token palette, corner radius and surface family rather than hard-code their own colors. Verify text contrast, touch targets, content overflow, accessibility, RTL and reduced-motion behavior in the host application. Themes do not grant permission to copy another company's logos, proprietary artwork or exact interface layouts.
