# Bloobbyfy Theme Catalog

Bloobbyfy includes **53 independent theme presets**. The names describe original Bloobbyfy themes, not official theme packs or endorsed designs from other products.

The UI code and components are shared. Each preset supplies its own background, surface, foreground, accent, border and artwork palette through `paletteFor(VisualPreset)`. This avoids shipping 53 separate sets of screens.

## Signature

| Preset | Character |
|---|---|
| Material 3 Expressive | Dynamic, rounded, responsive |
| Liquid Glass | Translucent layers and restrained depth |
| One UI concept | Large type and reach-friendly hierarchy |
| Music Bloom | Album-first pink and plum music scene |
| Cinema Red | High-contrast media red |
| Evergreen | Deep green music palette |
| MySpoti | Personal violet and rose |
| Amber Wave | Graphite with warm orange |
| Windows Fluent | Cool layered blue-gray |
| Adwaita | Neutral graphite and system-like clarity |
| Pure OLED · Mint | True black and mint accent |
| Soft Blue | Calm blue |
| Edge Cyan | Cold graphite and cyan |
| Retro Ember | Warm vintage coral/amber |
| Symphony Violet | Night violet |
| Carbon Indigo | Carbon and indigo |
| Pixel Lavender | Pixel geometry and lavender |
| Mono Type | Black/white typography |
| Teal Minimal | Compact teal |
| Neon Coral | Coral on dark surfaces |
| Square Amber | Angular amber/charcoal |
| Matrix Green | Terminal green |

## Light & Paper

| Preset | Character |
|---|---|
| Porcelain Day | Porcelain white and lavender |
| Sakura Paper | Paper pink and wine |
| Cream Paper | Warm paper, charcoal text and honey |
| Arctic Light | Cool daylight blue |
| Mist Blue | Soft blue-gray daylight |
| Chalk White | Chalk white and monochrome |

## Nature & Calm

| Preset | Character |
|---|---|
| Matcha Garden | Matcha and sage |
| Forest Canopy | Deep woodland greens |
| Deep Forest | Pine and jade |
| Sea Glass | Seafoam and turquoise |
| Ocean Depth | Deep marine blue and cyan |
| Desert Sage | Sandstone, sage and ochre |

## Audio Studio

| Preset | Character |
|---|---|
| Studio Graphite | Neutral mixing-room graphite |
| Hi-Fi Copper | Copper and warm metal |
| Waveform Azure | Signal blue and clear grids |
| Vinyl Warm | Warm black and cream |
| Cassette Chrome | Cool chrome and industrial detail |
| Mixer Amber | Amber control-room accents |

## Retro & Terminal

| Preset | Character |
|---|---|
| Phono Burgundy | Burgundy analogue room |
| CRT Phosphor | Phosphor green |
| DOS Amber | Amber terminal |
| Terminal Violet | Violet monochrome night |
| Pixel Arcade | Arcade violet, blue and lime |
| Synthwave | Pink and electric blue |

## Color Stages

| Preset | Character |
|---|---|
| Vapor Dusk | Dusty lilac and muted neon |
| Electric Lime | Lime signal on dark neutral |
| Ruby Night | Ruby on deep dark surfaces |
| Lavender Fog | Gray-lilac mist |
| Aurora Polar | Northern teal and blue |
| Sunset Peach | Peach, coral and plum |
| Cobalt Noir | Near-black and cobalt |

## Runtime behavior

The active theme is persisted using the existing visual-preset setting. The mascot receives `StyleApplied` and changes its small accessory/aura to match the theme family. The user can still independently change accent color and surface treatment in Design Studio; the selected preset remains a separate base theme.
