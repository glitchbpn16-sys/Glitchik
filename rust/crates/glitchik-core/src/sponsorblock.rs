//! SponsorBlock integration: fetch video segment categories from the public
//! SponsorBlock API, skip configured categories automatically, and expose
//! segments for drawing on the seek bar.
//!
//! Note: SponsorBlock is a community crowd-sourced segment database — it is
//! completely unrelated to YouTube's own advertising system, and this module
//! never mixes the two.

use crate::error::{GlitchikError, Result};
use serde::{Deserialize, Serialize};

const DEFAULT_API_BASE: &str = "https://sponsor.ajay.app";

/// Segment categories known to SponsorBlock.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
// Wire names are the lowercase SponsorBlock API names (same as `as_str`):
// the FFI/Kotlin side sends and receives "sponsor", "music_offtopic", ...
#[serde(rename_all = "snake_case")]
pub enum SponsorCategory {
    Sponsor,
    Intro,
    Outro,
    Selfpromo,
    Interaction,
    MusicOfftopic,
    Preview,
    Filler,
    #[serde(rename = "chapter")]
    Chapters,
    NonMusicSection,
}

impl SponsorCategory {
    pub const ALL: [SponsorCategory; 10] = [
        Self::Sponsor,
        Self::Intro,
        Self::Outro,
        Self::Selfpromo,
        Self::Interaction,
        Self::MusicOfftopic,
        Self::Preview,
        Self::Filler,
        Self::Chapters,
        Self::NonMusicSection,
    ];

    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Sponsor => "sponsor",
            Self::Intro => "intro",
            Self::Outro => "outro",
            Self::Selfpromo => "selfpromo",
            Self::Interaction => "interaction",
            Self::MusicOfftopic => "music_offtopic",
            Self::Preview => "preview",
            Self::Filler => "filler",
            Self::Chapters => "chapter",
            Self::NonMusicSection => "non_music_section",
        }
    }

    /// Uppercase wire name used by the API.
    pub fn wire_name(&self) -> &'static str {
        match self {
            Self::Sponsor => "sponsor",
            Self::Intro => "intro",
            Self::Outro => "outro",
            Self::Selfpromo => "selfpromo",
            Self::Interaction => "interaction",
            Self::MusicOfftopic => "music_offtopic",
            Self::Preview => "preview",
            Self::Filler => "filler",
            Self::Chapters => "chapter",
            Self::NonMusicSection => "non_music_section",
        }
    }

    pub fn from_str_loose(s: &str) -> Option<Self> {
        Self::ALL.into_iter().find(|c| c.as_str() == s.trim().to_ascii_lowercase().as_str())
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct SponsorSegment {
    pub category: SponsorCategory,
    /// Inclusive start, seconds.
    pub start: f64,
    /// Exclusive end, seconds.
    pub end: f64,
    /// UUID of the segment (for voting / reporting — not used here).
    #[serde(default)]
    pub uuid: Option<String>,
    /// Locked segments were voted as accurate.
    #[serde(default)]
    pub locked: bool,
}

impl SponsorSegment {
    pub fn contains(&self, position_sec: f64) -> bool {
        position_sec >= self.start && position_sec < self.end
    }

    pub fn duration(&self) -> f64 {
        (self.end - self.start).max(0.0)
    }
}

/// User configuration for SponsorBlock.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct SponsorConfig {
    /// Master switch.
    pub enabled: bool,
    /// Auto-skip is on: jumping to segment end when playback enters it.
    pub auto_skip: bool,
    /// Categories the user wants skipped / shown.
    pub categories: Vec<SponsorCategory>,
    /// Show skipped segments as markers on the seek bar.
    pub show_on_timeline: bool,
    /// Also fetch "filler" style categories that require private mode.
    pub private_mode: bool,
    /// Custom API base (self-hosted instance).
    pub api_base: Option<String>,
}

impl Default for SponsorConfig {
    fn default() -> Self {
        Self {
            enabled: true,
            auto_skip: true,
            categories: vec![
                SponsorCategory::Sponsor,
                SponsorCategory::Intro,
                SponsorCategory::Outro,
                SponsorCategory::Selfpromo,
                SponsorCategory::Interaction,
                SponsorCategory::Preview,
            ],
            show_on_timeline: true,
            private_mode: false,
            api_base: None,
        }
    }
}

/// One fetched segment list for a video id.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct VideoSegments {
    pub video_id: String,
    pub segments: Vec<SponsorSegment>,
    /// Epoch millis when fetched (cache control).
    pub fetched_at: u64,
}

#[derive(Debug, Clone)]
pub struct SponsorBlockClient {
    config: SponsorConfig,
    /// Cached segments by video id.
    cache: std::collections::HashMap<String, VideoSegments>,
    /// Cache TTL: 7 days.
    ttl_ms: u64,
    clock_ms: u64,
    /// Offline / no-network: serve cache only.
    offline: bool,
}

impl Default for SponsorBlockClient {
    fn default() -> Self {
        Self::new(SponsorConfig::default())
    }
}

impl SponsorBlockClient {
    pub fn new(config: SponsorConfig) -> Self {
        Self {
            config,
            cache: std::collections::HashMap::new(),
            ttl_ms: 7 * 24 * 60 * 60 * 1000,
            clock_ms: 0,
            offline: false,
        }
    }

    pub fn config(&self) -> &SponsorConfig {
        &self.config
    }

    pub fn set_config(&mut self, config: SponsorConfig) {
        self.config = config;
    }

    pub fn set_offline(&mut self, offline: bool) {
        self.offline = offline;
    }

    fn tick(&mut self) -> u64 {
        self.clock_ms += 1;
        self.clock_ms
    }

    /// Build the request URL for a video (public API contract).
    pub fn request_url(&self, video_id: &str) -> Result<String> {
        if video_id.is_empty() || video_id.contains('/') || video_id.contains('?') {
            return Err(GlitchikError::invalid_argument("invalid video id"));
        }
        let base = self.config.api_base.as_deref().unwrap_or(DEFAULT_API_BASE);
        let cats: Vec<&str> = self
            .config
            .categories
            .iter()
            .map(|c| c.wire_name())
            .collect();
        if cats.is_empty() {
            return Err(GlitchikError::invalid_argument("no sponsor categories selected"));
        }
        // API contract: categories=["sponsor","intro"] — percent-encoded for safety.
        let quoted: Vec<String> = cats.iter().map(|c| format!("\"{c}\"")).collect();
        let list = format!("[{}]", quoted.join(","));
        let encoded = list
            .replace('[', "%5B")
            .replace(']', "%5D")
            .replace('"', "%22")
            .replace(',', "%2C");
        Ok(format!(
            "{base}/api/skipSegments?videoID={video_id}&categories={encoded}"
        ))
    }

    /// Parse the public API response shape:
    /// `[{"segment":[start,end],"category":"sponsor","UUID":"...","locked":0}, ...]`
    pub fn parse_response(video_id: &str, json: &str, fetched_at: u64) -> Result<VideoSegments> {
        let raw: serde_json::Value =
            serde_json::from_str(json).map_err(|e| GlitchikError::invalid_data(format!("sponsorblock: {e}")))?;
        let arr = raw
            .as_array()
            .ok_or_else(|| GlitchikError::invalid_data("sponsorblock: expected array"))?;
        let mut segments = Vec::new();
        for entry in arr {
            let segment = entry
                .get("segment")
                .and_then(|s| s.as_array())
                .and_then(|a| {
                    if a.len() >= 2 {
                        Some((a[0].as_f64()?, a[1].as_f64()?))
                    } else {
                        None
                    }
                });
            let (start, end) = match segment {
                Some(v) => v,
                None => continue,
            };
            let category_name = entry
                .get("category")
                .and_then(|c| c.as_str())
                .unwrap_or("sponsor");
            let category = SponsorCategory::from_str_loose(category_name)
                .unwrap_or(SponsorCategory::Sponsor);
            segments.push(SponsorSegment {
                category,
                start,
                end,
                uuid: entry.get("UUID").and_then(|u| u.as_str()).map(|s| s.to_string()),
                locked: entry
                    .get("locked")
                    .and_then(|l| l.as_u64())
                    .map(|l| l == 1)
                    .unwrap_or(false),
            });
        }
        segments.sort_by(|a, b| a.start.partial_cmp(&b.start).unwrap_or(std::cmp::Ordering::Equal));
        Ok(VideoSegments {
            video_id: video_id.to_string(),
            segments,
            fetched_at,
        })
    }

    /// Fetch segments: network (unless offline) with cache + TTL.
    /// Returns empty segment list (not an error) when the video has no segments
    /// or the API answered 404 — SponsorBlock simply has no data for it.
    pub fn segments_for(&mut self, video_id: &str) -> Result<VideoSegments> {
        if !self.config.enabled {
            return Ok(VideoSegments {
                video_id: video_id.to_string(),
                segments: Vec::new(),
                fetched_at: self.tick(),
            });
        }
        let now = self.tick();
        if let Some(cached) = self.cache.get(video_id) {
            if now.saturating_sub(cached.fetched_at) <= self.ttl_ms {
                return Ok(cached.clone());
            }
        }
        if self.offline {
            // Offline: stale cache acceptable, otherwise empty (explicitly not an error).
            if let Some(cached) = self.cache.get(video_id) {
                return Ok(cached.clone());
            }
            return Ok(VideoSegments {
                video_id: video_id.to_string(),
                segments: Vec::new(),
                fetched_at: now,
            });
        }
        let url = self.request_url(video_id)?;
        let result = ureq::get(&url)
            .timeout(std::time::Duration::from_secs(10))
            .call();
        match result {
            Ok(resp) => {
                let body = resp
                    .into_string()
                    .map_err(|e| GlitchikError::network(format!("sponsorblock read: {e}")))?;
                let parsed = Self::parse_response(video_id, &body, now)?;
                self.cache.insert(video_id.to_string(), parsed.clone());
                Ok(parsed)
            }
            Err(ureq::Error::Status(code, _)) if code == 404 => {
                // No segments for this video — valid empty result.
                let empty = VideoSegments {
                    video_id: video_id.to_string(),
                    segments: Vec::new(),
                    fetched_at: now,
                };
                self.cache.insert(video_id.to_string(), empty.clone());
                Ok(empty)
            }
            Err(ureq::Error::Status(code, resp)) => {
                let msg = resp.into_string().unwrap_or_default();
                Err(GlitchikError::provider(format!(
                    "sponsorblock http {code}: {msg}"
                )))
            }
            Err(e) => {
                // Network failure: fall back to stale cache if present.
                if let Some(cached) = self.cache.get(video_id) {
                    return Ok(cached.clone());
                }
                Err(GlitchikError::network(format!("sponsorblock: {e}")))
            }
        }
    }

    /// Whether playback at `position_sec` is inside a skippable segment.
    pub fn segment_at(&self, position_sec: f64) -> Option<&SponsorSegment> {
        if !self.config.enabled || !self.config.auto_skip {
            return None;
        }
        self.cache
            .values()
            .flat_map(|v| v.segments.iter())
            .find(|s| self.config.categories.contains(&s.category) && s.contains(position_sec))
    }

    /// Position to jump to when `position_sec` lands in a skippable segment.
    pub fn skip_target(&self, position_sec: f64) -> Option<f64> {
        self.segment_at(position_sec).map(|s| s.end)
    }

    /// Video-scoped variant: only considers segments of `video_id`.
    pub fn skip_target_for(&self, video_id: &str, position_sec: f64) -> Option<f64> {
        if !self.config.enabled || !self.config.auto_skip {
            return None;
        }
        self.cache
            .get(video_id)?
            .segments
            .iter()
            .find(|s| self.config.categories.contains(&s.category) && s.contains(position_sec))
            .map(|s| s.end)
    }

    /// Video-scoped segment lookup for the seek-bar UI.
    pub fn segment_at_for(&self, video_id: &str, position_sec: f64) -> Option<&SponsorSegment> {
        if !self.config.enabled {
            return None;
        }
        self.cache
            .get(video_id)?
            .segments
            .iter()
            .find(|s| self.config.categories.contains(&s.category) && s.contains(position_sec))
    }

    /// Segments to render on the timeline for a video.
    pub fn timeline_markers(&self, video_id: &str) -> Vec<SponsorSegment> {
        if !self.config.enabled || !self.config.show_on_timeline {
            return Vec::new();
        }
        self.cache
            .get(video_id)
            .map(|v| {
                v.segments
                    .iter()
                    .filter(|s| self.config.categories.contains(&s.category))
                    .cloned()
                    .collect()
            })
            .unwrap_or_default()
    }

    /// Total skipped duration for a video (stats display).
    pub fn total_skippable_seconds(&self, video_id: &str) -> f64 {
        self.cache
            .get(video_id)
            .map(|v| {
                v.segments
                    .iter()
                    .filter(|s| self.config.categories.contains(&s.category))
                    .map(|s| s.duration())
                    .sum()
            })
            .unwrap_or(0.0)
    }

    /// Drop cached segments (privacy / user cleanup).
    pub fn clear_cache(&mut self) {
        self.cache.clear();
    }

    pub fn cached_video_count(&self) -> usize {
        self.cache.len()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_api_json() -> String {
        serde_json::json!([
            {"category":"sponsor","segment":[10.5, 25.0],"UUID":"abc-1","locked":1},
            {"category":"intro","segment":[0.0, 5.0],"UUID":"abc-2","locked":0},
            {"category":"music_offtopic","segment":[100.0,110.0],"UUID":"abc-3","locked":0}
        ])
        .to_string()
    }

    #[test]
    fn categories_parse_from_wire_names() {
        assert_eq!(SponsorCategory::from_str_loose("sponsor"), Some(SponsorCategory::Sponsor));
        assert_eq!(SponsorCategory::from_str_loose("music_offtopic"), Some(SponsorCategory::MusicOfftopic));
        assert_eq!(SponsorCategory::from_str_loose("nope"), None);
        assert_eq!(SponsorCategory::ALL.len(), 10);
    }

    #[test]
    fn parse_response_builds_sorted_segments() {
        let parsed = SponsorBlockClient::parse_response("vid1", &sample_api_json(), 42).unwrap();
        assert_eq!(parsed.video_id, "vid1");
        assert_eq!(parsed.segments.len(), 3);
        assert_eq!(parsed.segments[0].category, SponsorCategory::Intro, "sorted by start");
        assert!(parsed.segments[1].locked);
        assert!((parsed.segments[1].end - 25.0).abs() < f64::EPSILON);
    }

    #[test]
    fn parse_response_rejects_garbage() {
        assert!(SponsorBlockClient::parse_response("v", "not json", 0).is_err());
        assert!(SponsorBlockClient::parse_response("v", "{}", 0).is_err());
    }

    #[test]
    fn request_url_contains_video_and_categories() {
        let client = SponsorBlockClient::new(SponsorConfig::default());
        let url = client.request_url("dQw4w9WgXcQ").unwrap();
        assert!(url.starts_with("https://sponsor.ajay.app/api/skipSegments"));
        assert!(url.contains("videoID=dQw4w9WgXcQ"));
        assert!(url.contains("sponsor"));
        assert!(client.request_url("").is_err());
        assert!(client.request_url("../etc").is_err());
    }

    #[test]
    fn request_url_uses_custom_instance() {
        let mut cfg = SponsorConfig::default();
        cfg.api_base = Some("https://sb.example".into());
        let client = SponsorBlockClient::new(cfg);
        assert!(client.request_url("x").unwrap().starts_with("https://sb.example/"));
    }

    #[test]
    fn skip_logic_respects_config() {
        let mut client = SponsorBlockClient::new(SponsorConfig::default());
        let parsed = SponsorBlockClient::parse_response("vid", &sample_api_json(), 0).unwrap();
        client.cache.insert("vid".into(), parsed);

        assert!(client.segment_at(12.0).is_some(), "inside sponsor segment");
        assert_eq!(client.skip_target(12.0), Some(25.0));
        assert_eq!(client.segment_at(30.0), None, "outside any segment");

        let mut cfg = client.config().clone();
        cfg.auto_skip = false;
        client.set_config(cfg);
        assert_eq!(client.segment_at(12.0), None, "auto-skip disabled");
    }

    #[test]
    fn skip_logic_respects_category_selection() {
        let mut client = SponsorBlockClient::new(SponsorConfig::default());
        let parsed = SponsorBlockClient::parse_response("vid", &sample_api_json(), 0).unwrap();
        client.cache.insert("vid".into(), parsed);
        let mut cfg = client.config().clone();
        cfg.categories = vec![SponsorCategory::Intro]; // only intro selected
        client.set_config(cfg);
        assert!(client.segment_at(1.0).is_some(), "intro is selected");
        assert_eq!(client.segment_at(12.0), None, "sponsor not selected");
        assert_eq!(client.timeline_markers("vid").len(), 1);
        assert!(client.total_skippable_seconds("vid") > 4.0);
    }

    #[test]
    fn disabled_client_returns_empty_without_error() {
        let mut cfg = SponsorConfig::default();
        cfg.enabled = false;
        let mut client = SponsorBlockClient::new(cfg);
        let result = client.segments_for("vid").unwrap();
        assert!(result.segments.is_empty());
        assert!(client.segment_at(1.0).is_none());
        assert!(client.timeline_markers("vid").is_empty());
    }

    #[test]
    fn offline_serves_cache_or_empty_without_error() {
        let mut client = SponsorBlockClient::new(SponsorConfig::default());
        client.set_offline(true);
        let res = client.segments_for("never-seen").unwrap();
        assert!(res.segments.is_empty(), "offline + no cache = empty, not error");
        let parsed = SponsorBlockClient::parse_response("vid", &sample_api_json(), 0).unwrap();
        client.cache.insert("vid".into(), parsed);
        let res = client.segments_for("vid").unwrap();
        assert_eq!(res.segments.len(), 3, "offline serves cached segments");
    }

    #[test]
    fn no_categories_selected_is_explicit_error() {
        let mut cfg = SponsorConfig::default();
        cfg.categories.clear();
        let client = SponsorBlockClient::new(cfg);
        assert!(client.request_url("v").is_err());
    }

    #[test]
    fn video_scoped_skip_ignores_other_videos() {
        let mut client = SponsorBlockClient::new(SponsorConfig::default());
        let parsed = SponsorBlockClient::parse_response("vidA", &sample_api_json(), 0).unwrap();
        client.cache.insert("vidA".into(), parsed);
        assert_eq!(client.skip_target_for("vidA", 12.0), Some(25.0));
        assert_eq!(client.skip_target_for("vidB", 12.0), None, "no data for vidB");
        assert!(client.segment_at_for("vidA", 1.0).is_some());
        assert!(client.segment_at_for("vidB", 1.0).is_none());
        assert_eq!(
            client.segment_at_for("vidA", 30.0).map(|s| s.end),
            None,
            "outside segment"
        );
    }
}
