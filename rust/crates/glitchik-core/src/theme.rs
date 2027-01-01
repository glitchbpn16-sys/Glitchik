//! Theme engine: six full visual directions with independent configuration for
//! the music player and the YouTube client, plus accents, light/dark, motion
//! and size tokens consumed by native UI layers.

use serde::{Deserialize, Serialize};

/// The six supported visual directions.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum VisualStyle {
    /// Material Design 1 (baseline material components, elevation + FAB).
    Material1,
    /// Material Design 2 (rounded surfaces, tonal color system).
    Material2,
    /// Material Design 3 (tonal palettes, dynamic color roles).
    Material3,
    /// Material You (device wallpaper-derived dynamic color).
    MaterialYou,
    /// Material 3 Expressive (spring motion, playful shapes).
    Material3Expressive,
    /// Liquid Glass (translucent refraction, large radii, fluid motion).
    LiquidGlass,
}

impl VisualStyle {
    pub const ALL: [VisualStyle; 6] = [
        Self::Material1,
        Self::Material2,
        Self::Material3,
        Self::MaterialYou,
        Self::Material3Expressive,
        Self::LiquidGlass,
    ];

    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Material1 => "material1",
            Self::Material2 => "material2",
            Self::Material3 => "material3",
            Self::MaterialYou => "material_you",
            Self::Material3Expressive => "material3_expressive",
            Self::LiquidGlass => "liquid_glass",
        }
    }

    pub fn from_str_loose(s: &str) -> Option<Self> {
        match s.trim().to_ascii_lowercase().replace('-', "_").as_str() {
            "material1" | "material_1" | "md1" => Some(Self::Material1),
            "material2" | "material_2" | "md2" => Some(Self::Material2),
            "material3" | "material_3" | "md3" => Some(Self::Material3),
            "material_you" | "you" | "materialyou" => Some(Self::MaterialYou),
            "material3_expressive" | "expressive" => Some(Self::Material3Expressive),
            "liquid_glass" | "liquid" | "glass" => Some(Self::LiquidGlass),
            _ => None,
        }
    }

    pub fn title(&self) -> &'static str {
        match self {
            Self::Material1 => "Material 1",
            Self::Material2 => "Material 2",
            Self::Material3 => "Material 3",
            Self::MaterialYou => "Material You",
            Self::Material3Expressive => "Material 3 Expressive",
            Self::LiquidGlass => "Liquid Glass",
        }
    }

    /// Shape language: corner radius in dp used for cards / panels.
    pub fn corner_radius_dp(&self) -> f32 {
        match self {
            Self::Material1 => 4.0,
            Self::Material2 => 12.0,
            Self::Material3 => 16.0,
            Self::MaterialYou => 20.0,
            Self::Material3Expressive => 28.0,
            Self::LiquidGlass => 32.0,
        }
    }

    /// Motion character driving animations on the native side.
    pub fn motion(&self) -> MotionTokens {
        match self {
            Self::Material1 => MotionTokens {
                duration_ms: 200,
                stiffness: 400.0,
                damping: 1.0,
                emphasized: false,
            },
            Self::Material2 => MotionTokens {
                duration_ms: 250,
                stiffness: 380.0,
                damping: 0.95,
                emphasized: false,
            },
            Self::Material3 => MotionTokens {
                duration_ms: 300,
                stiffness: 350.0,
                damping: 0.9,
                emphasized: false,
            },
            Self::MaterialYou => MotionTokens {
                duration_ms: 300,
                stiffness: 350.0,
                damping: 0.9,
                emphasized: false,
            },
            Self::Material3Expressive => MotionTokens {
                duration_ms: 420,
                stiffness: 520.0,
                damping: 0.78,
                emphasized: true,
            },
            Self::LiquidGlass => MotionTokens {
                duration_ms: 500,
                stiffness: 300.0,
                damping: 0.85,
                emphasized: true,
            },
        }
    }

    /// Navigation style hint for native shells.
    pub fn navigation(&self) -> NavigationStyle {
        match self {
            Self::Material1 => NavigationStyle::BottomBarElevated,
            Self::Material2 => NavigationStyle::BottomBar,
            Self::Material3 | Self::MaterialYou => NavigationStyle::NavigationBar,
            Self::Material3Expressive => NavigationStyle::NavigationBarPills,
            Self::LiquidGlass => NavigationStyle::FloatingDock,
        }
    }

    /// Whether the style uses translucent/glass surfaces (needs blur support).
    pub fn uses_translucency(&self) -> bool {
        matches!(self, Self::LiquidGlass)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Serialize, Deserialize)]
pub struct MotionTokens {
    pub duration_ms: u32,
    pub stiffness: f32,
    pub damping: f32,
    pub emphasized: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum NavigationStyle {
    BottomBarElevated,
    BottomBar,
    NavigationBar,
    NavigationBarPills,
    FloatingDock,
}

/// Accent palette choices (independent from the base style).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum AccentChoice {
    Aurora,
    Sunset,
    Ocean,
    Lime,
    Mono,
}

impl AccentChoice {
    pub const ALL: [AccentChoice; 5] = [
        Self::Aurora,
        Self::Sunset,
        Self::Ocean,
        Self::Lime,
        Self::Mono,
    ];

    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Aurora => "aurora",
            Self::Sunset => "sunset",
            Self::Ocean => "ocean",
            Self::Lime => "lime",
            Self::Mono => "mono",
        }
    }

    pub fn from_str_loose(s: &str) -> Option<Self> {
        match s.trim().to_ascii_lowercase().as_str() {
            "aurora" => Some(Self::Aurora),
            "sunset" => Some(Self::Sunset),
            "ocean" => Some(Self::Ocean),
            "lime" => Some(Self::Lime),
            "mono" => Some(Self::Mono),
            _ => None,
        }
    }

    /// Primary brand color as #RRGGBB.
    pub fn primary_hex(&self) -> &'static str {
        match self {
            Self::Aurora => "#6750A4",
            Self::Sunset => "#E8590C",
            Self::Ocean => "#1976D2",
            Self::Lime => "#7CB342",
            Self::Mono => "#9E9E9E",
        }
    }

    pub fn secondary_hex(&self) -> &'static str {
        match self {
            Self::Aurora => "#9CE9DC",
            Self::Sunset => "#FFB74D",
            Self::Ocean => "#81D4FA",
            Self::Lime => "#F4FF81",
            Self::Mono => "#EEEEEE",
        }
    }
}

/// Surface treatment overlay (existing Design Studio capability).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum SurfaceTreatment {
    Flat,
    Tonal,
    Glass,
}

/// Fully resolved theme tokens handed to native UI layers.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct ThemeTokens {
    pub style: VisualStyle,
    pub accent: AccentChoice,
    pub dark: bool,
    /// Dynamic color from wallpaper (Material You) is available and applied.
    pub dynamic_color: bool,
    /// Dynamic color seed extracted from wallpaper, #RRGGBB when available.
    pub dynamic_seed: Option<String>,
    /// 0.8 ..= 1.2 scale applied to paddings and control sizes.
    pub scale: f32,
    /// 0.0 ..= 1.0; 0 disables non-essential animation (battery saver).
    pub motion_level: f32,
    pub corner_radius_dp: f32,
    pub motion: MotionTokens,
    pub navigation: NavigationStyle,
    pub translucent: bool,
}

impl Default for ThemeTokens {
    fn default() -> Self {
        Self::from_style(VisualStyle::Material3, AccentChoice::Aurora, false)
    }
}

impl ThemeTokens {
    pub fn from_style(style: VisualStyle, accent: AccentChoice, dark: bool) -> Self {
        let motion = style.motion();
        Self {
            style,
            accent,
            dark,
            dynamic_color: style == VisualStyle::MaterialYou,
            dynamic_seed: None,
            scale: 1.0,
            motion_level: 1.0,
            corner_radius_dp: style.corner_radius_dp(),
            motion,
            navigation: style.navigation(),
            translucent: style.uses_translucency(),
        }
    }

    pub fn with_dark(mut self, dark: bool) -> Self {
        self.dark = dark;
        self
    }

    pub fn with_accent(mut self, accent: AccentChoice) -> Self {
        self.accent = accent;
        self
    }

    pub fn with_scale(mut self, scale: f32) -> Self {
        self.scale = scale.clamp(0.8, 1.2);
        self
    }

    pub fn with_motion_level(mut self, level: f32) -> Self {
        self.motion_level = level.clamp(0.0, 1.0);
        self
    }

    pub fn with_dynamic_seed(mut self, seed: Option<String>) -> Self {
        self.dynamic_seed = seed;
        self
    }

    /// Resolved primary color preferring the dynamic seed (Material You).
    pub fn primary_hex(&self) -> &str {
        if self.dynamic_color {
            if let Some(seed) = &self.dynamic_seed {
                return seed.as_str();
            }
        }
        self.accent.primary_hex()
    }

    /// Effective animation duration after battery-saver scaling.
    pub fn effective_duration_ms(&self) -> u32 {
        let d = self.motion.duration_ms as f32;
        (d * (0.4 + 0.6 * self.motion_level)) as u32
    }
}

/// Per-surface configuration: the app keeps independent styles for the music
/// player and the YouTube client.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct ThemeConfig {
    pub music: ThemeTokens,
    pub youtube: ThemeTokens,
}

impl Default for ThemeConfig {
    fn default() -> Self {
        Self {
            music: ThemeTokens::from_style(VisualStyle::LiquidGlass, AccentChoice::Aurora, true),
            youtube: ThemeTokens::from_style(VisualStyle::Material3, AccentChoice::Ocean, true),
        }
    }
}

impl ThemeConfig {
    pub fn apply_music_style(&mut self, style: VisualStyle, accent: AccentChoice, dark: bool) {
        let seed = self.music.dynamic_seed.clone();
        self.music = ThemeTokens::from_style(style, accent, dark).with_dynamic_seed(seed);
    }

    pub fn apply_youtube_style(&mut self, style: VisualStyle, accent: AccentChoice, dark: bool) {
        let seed = self.youtube.dynamic_seed.clone();
        self.youtube = ThemeTokens::from_style(style, accent, dark).with_dynamic_seed(seed);
    }

    /// Serialize to JSON for persistence.
    pub fn to_json(&self) -> String {
        serde_json::to_string(self).unwrap_or_else(|_| "{}".into())
    }

    pub fn from_json(json: &str) -> Self {
        serde_json::from_str(json).unwrap_or_default()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn all_six_styles_exist_and_parse() {
        assert_eq!(VisualStyle::ALL.len(), 6);
        for s in VisualStyle::ALL {
            let json = serde_json::to_string(&s).unwrap();
            let back: VisualStyle = serde_json::from_str(&json).unwrap();
            assert_eq!(s, back);
            assert_eq!(VisualStyle::from_str_loose(s.as_str()), Some(s));
            assert!(!s.title().is_empty());
        }
        assert_eq!(VisualStyle::from_str_loose("md2"), Some(VisualStyle::Material2));
        assert_eq!(VisualStyle::from_str_loose("glass"), Some(VisualStyle::LiquidGlass));
        assert_eq!(VisualStyle::from_str_loose("unknown"), None);
    }

    #[test]
    fn style_tokens_differ_between_styles() {
        let radii: Vec<f32> = VisualStyle::ALL.iter().map(|s| s.corner_radius_dp()).collect();
        let mut uniq = radii.clone();
        uniq.sort_by(|a, b| a.partial_cmp(b).unwrap());
        uniq.dedup();
        assert_eq!(uniq.len(), 6, "each style has a distinct shape language");
        assert!(VisualStyle::LiquidGlass.uses_translucency());
        assert!(!VisualStyle::Material3.uses_translucency());
        assert!(VisualStyle::Material3Expressive.motion().emphasized);
    }

    #[test]
    fn accents_roundtrip_and_have_colors() {
        for a in AccentChoice::ALL {
            let json = serde_json::to_string(&a).unwrap();
            assert_eq!(serde_json::from_str::<AccentChoice>(&json).unwrap(), a);
            assert_eq!(AccentChoice::from_str_loose(a.as_str()), Some(a));
            assert!(a.primary_hex().starts_with('#'));
            assert_eq!(a.primary_hex().len(), 7);
        }
        assert_eq!(AccentChoice::from_str_loose("nope"), None);
    }

    #[test]
    fn independent_music_and_youtube_styles() {
        let mut cfg = ThemeConfig::default();
        cfg.apply_music_style(VisualStyle::LiquidGlass, AccentChoice::Sunset, true);
        cfg.apply_youtube_style(VisualStyle::Material1, AccentChoice::Mono, false);
        assert_eq!(cfg.music.style, VisualStyle::LiquidGlass);
        assert_eq!(cfg.youtube.style, VisualStyle::Material1);
        assert!(cfg.music.dark);
        assert!(!cfg.youtube.dark);
        assert_eq!(cfg.music.accent, AccentChoice::Sunset);
        assert_eq!(cfg.youtube.accent, AccentChoice::Mono);
    }

    #[test]
    fn json_roundtrip_and_fallback() {
        let cfg = ThemeConfig::default();
        let json = cfg.to_json();
        let back = ThemeConfig::from_json(&json);
        assert_eq!(cfg, back);
        let broken = ThemeConfig::from_json("{not json");
        assert_eq!(broken, ThemeConfig::default());
    }

    #[test]
    fn scale_and_motion_clamped() {
        let t = ThemeTokens::default().with_scale(5.0).with_motion_level(-1.0);
        assert!((t.scale - 1.2).abs() < f32::EPSILON);
        assert!((t.motion_level - 0.0).abs() < f32::EPSILON);
        assert!(t.effective_duration_ms() < t.motion.duration_ms);
    }

    #[test]
    fn dynamic_seed_overrides_primary_for_material_you() {
        let t = ThemeTokens::from_style(VisualStyle::MaterialYou, AccentChoice::Lime, true)
            .with_dynamic_seed(Some("#FF5722".into()));
        assert_eq!(t.primary_hex(), "#FF5722");
        let plain = ThemeTokens::from_style(VisualStyle::Material3, AccentChoice::Lime, true);
        assert_eq!(plain.primary_hex(), AccentChoice::Lime.primary_hex());
    }

    #[test]
    fn dark_mode_changes_are_stored() {
        let t = ThemeTokens::default().with_dark(true);
        assert!(t.dark);
    }
}
