//! Core data models shared by all Glitchik modules.

use serde::{Deserialize, Serialize};

/// Where a track / video / playlist item originates from.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum ProviderId {
    /// Local files scanned from device storage / imported folders.
    Local,
    Spotify,
    #[serde(rename = "soundcloud")]
    SoundCloud,
    #[serde(rename = "youtube")]
    YouTube,
    /// YouTube Music (independent client surface, same Google backend family).
    #[serde(rename = "youtube_music")]
    YouTubeMusic,
}

impl ProviderId {
    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Local => "local",
            Self::Spotify => "spotify",
            Self::SoundCloud => "soundcloud",
            Self::YouTube => "youtube",
            Self::YouTubeMusic => "youtube_music",
        }
    }

    pub fn from_str_loose(s: &str) -> Option<Self> {
        match s.trim().to_ascii_lowercase().replace('-', "_").as_str() {
            "local" => Some(Self::Local),
            "spotify" => Some(Self::Spotify),
            "soundcloud" => Some(Self::SoundCloud),
            "youtube" | "yt" => Some(Self::YouTube),
            "youtube_music" | "youtubemusic" | "ytmusic" | "yt_music" => Some(Self::YouTubeMusic),
            _ => None,
        }
    }

    /// Whether the provider can ever produce a playable stream for this app
    /// through supported (non-DRM, API-provided) mechanisms.
    pub fn supports_playback(&self) -> bool {
        match self {
            Self::Local | Self::SoundCloud => true,
            // Spotify Web API intentionally exposes no audio streams to third-party apps.
            Self::Spotify => false,
            // YouTube / YouTube Music: no official playback API; we open the
            // official app / browser instead (see docs/BRAND_AND_CONTENT_BOUNDARIES.md).
            Self::YouTube | Self::YouTubeMusic => false,
        }
    }
}

impl std::fmt::Display for ProviderId {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.write_str(self.as_str())
    }
}

/// Unified track / video item model.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct MediaItem {
    /// Stable id inside its provider, e.g. `local:<content-uri>`, `yt:dQw4w9WgXcQ`.
    pub id: String,
    pub provider: ProviderId,
    pub title: String,
    pub artist: String,
    /// Album or channel name (provider dependent).
    pub album: Option<String>,
    pub duration_ms: Option<u64>,
    pub artwork_url: Option<String>,
    pub permalink: Option<String>,
    /// True when this provider can play the item natively inside the app.
    pub playable: bool,
    /// Free-form provider extras (channel id, video id, soundcloud urn, ...).
    #[serde(default)]
    pub extra: serde_json::Map<String, serde_json::Value>,
}

impl MediaItem {
    pub fn new(id: impl Into<String>, provider: ProviderId, title: impl Into<String>, artist: impl Into<String>) -> Self {
        Self {
            id: id.into(),
            provider,
            title: title.into(),
            artist: artist.into(),
            album: None,
            duration_ms: None,
            artwork_url: None,
            permalink: None,
            playable: provider.supports_playback(),
            extra: serde_json::Map::new(),
        }
    }

    pub fn with_duration_ms(mut self, ms: u64) -> Self {
        self.duration_ms = Some(ms);
        self
    }

    pub fn with_artwork(mut self, url: impl Into<String>) -> Self {
        self.artwork_url = Some(url.into());
        self
    }

    pub fn with_permalink(mut self, url: impl Into<String>) -> Self {
        self.permalink = Some(url.into());
        self
    }

    pub fn with_album(mut self, album: impl Into<String>) -> Self {
        self.album = Some(album.into());
        self
    }

    pub fn set_playable(mut self, playable: bool) -> Self {
        self.playable = playable;
        self
    }

    pub fn with_extra(mut self, key: &str, value: serde_json::Value) -> Self {
        self.extra.insert(key.to_string(), value);
        self
    }
}

/// Artist / channel model.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Artist {
    pub id: String,
    pub provider: ProviderId,
    pub name: String,
    pub image_url: Option<String>,
    pub subscriber_count: Option<u64>,
    #[serde(default)]
    pub extra: serde_json::Map<String, serde_json::Value>,
}

/// Album / release model.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Album {
    pub id: String,
    pub provider: ProviderId,
    pub title: String,
    pub artist: String,
    pub year: Option<u32>,
    pub artwork_url: Option<String>,
    #[serde(default)]
    pub extra: serde_json::Map<String, serde_json::Value>,
}

/// Playlist model (local or remote).
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Playlist {
    pub id: String,
    pub provider: ProviderId,
    pub title: String,
    pub description: Option<String>,
    pub artwork_url: Option<String>,
    /// When true the playlist is user-owned and editable through this app.
    pub editable: bool,
    pub item_count: Option<u32>,
    #[serde(default)]
    pub extra: serde_json::Map<String, serde_json::Value>,
}

/// One entry in the play queue.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct QueueEntry {
    pub item: MediaItem,
    /// Position the user chose this entry from (for logging / history).
    #[serde(default)]
    pub added_at: u64,
}

/// Repeat mode of the queue.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum RepeatMode {
    Off,
    /// Repeat the whole queue.
    All,
    /// Repeat the current track.
    One,
}

impl Default for RepeatMode {
    fn default() -> Self {
        Self::Off
    }
}

/// How a media session should behave when the screen is locked.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum BackgroundMode {
    /// Playback continues, controls are exposed through the system media session.
    Background,
    /// Playback stops when the app leaves the foreground (battery saver).
    StopOnBackground,
}

impl Default for BackgroundMode {
    fn default() -> Self {
        Self::Background
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn provider_roundtrip() {
        for p in [
            ProviderId::Local,
            ProviderId::Spotify,
            ProviderId::SoundCloud,
            ProviderId::YouTube,
            ProviderId::YouTubeMusic,
        ] {
            let json = serde_json::to_string(&p).unwrap();
            let back: ProviderId = serde_json::from_str(&json).unwrap();
            assert_eq!(p, back);
            assert_eq!(ProviderId::from_str_loose(p.as_str()), Some(p));
        }
        assert_eq!(ProviderId::from_str_loose("ytmusic"), Some(ProviderId::YouTubeMusic));
        assert_eq!(ProviderId::from_str_loose("nope"), None);
    }

    #[test]
    fn playback_capability_is_documented_per_provider() {
        assert!(ProviderId::Local.supports_playback());
        assert!(ProviderId::SoundCloud.supports_playback());
        assert!(!ProviderId::Spotify.supports_playback());
        assert!(!ProviderId::YouTube.supports_playback());
        assert!(!ProviderId::YouTubeMusic.supports_playback());
    }

    #[test]
    fn media_item_serializes_and_roundtrips() {
        let item = MediaItem::new("yt:abc", ProviderId::YouTube, "Song", "Artist")
            .with_duration_ms(213_000)
            .with_artwork("https://img/x.jpg")
            .with_permalink("https://youtube.com/watch?v=abc")
            .with_album("Album")
            .with_extra("channel_id", serde_json::json!("UC123"));
        let json = serde_json::to_string(&item).unwrap();
        let back: MediaItem = serde_json::from_str(&json).unwrap();
        assert_eq!(item, back);
        assert!(!back.playable, "YouTube items must not claim native playback");
    }

    #[test]
    fn local_item_is_playable_by_default() {
        let item = MediaItem::new("local:1", ProviderId::Local, "T", "A");
        assert!(item.playable);
        let queue = QueueEntry { item: item.clone(), added_at: 7 };
        assert_eq!(serde_json::to_string(&queue).unwrap().contains("added_at"), true);
    }

    #[test]
    fn repeat_mode_default_is_off() {
        assert_eq!(RepeatMode::default(), RepeatMode::Off);
        let json = serde_json::to_string(&RepeatMode::All).unwrap();
        assert_eq!(json, "\"all\"");
    }
}
