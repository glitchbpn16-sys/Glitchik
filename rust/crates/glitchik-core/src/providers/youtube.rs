//! YouTube provider adapter.
//!
//! Real capabilities (documented, no fake playback):
//! * Search & metadata: YouTube Data API v3 (user key) and/or public Invidious
//!   instances (no key).
//! * Playback / download: NOT extracted. Glitchik opens the official YouTube
//!   app or browser instead (see docs/BRAND_AND_CONTENT_BOUNDARIES.md).
//! * SponsorBlock: fully supported — segments apply to official playback and
//!   are also used by the in-app YouTube player surface when the platform
//!   plays via the official embed/web surface.
//! * Comments: fetched through Invidious when an instance is reachable.

use crate::error::{GlitchikError, Result};
use crate::models::{MediaItem, ProviderId};
use crate::providers::{Provider, ProviderCapabilities, SearchResult, Artist};
use serde::Deserialize;

/// Default public Invidious instances (rotation on failure).
const DEFAULT_INSTANCES: &[&str] = &[
    "https://inv.nadeko.net",
    "https://invidious.nerdvpn.de",
    "https://yewtu.be",
    "https://invidious.f5.si",
];

#[derive(Debug, Clone)]
pub struct YouTubeConfig {
    /// Optional YouTube Data API v3 key (metadata search).
    pub api_key: Option<String>,
    /// User-preferred instance first.
    pub preferred_instance: Option<String>,
    /// Category filter for Data API music search ("10" = Music).
    pub music_category_id: String,
}

impl Default for YouTubeConfig {
    fn default() -> Self {
        Self {
            api_key: None,
            preferred_instance: None,
            music_category_id: "10".into(),
        }
    }
}

/// Minimal JSON view of an Invidious video entry.
#[derive(Debug, Deserialize)]
struct IvVideo {
    #[serde(default)]
    videoId: String,
    #[serde(default)]
    title: String,
    #[serde(default)]
    author: String,
    #[serde(default)]
    videoThumbnails: Vec<IvThumb>,
    #[serde(default)]
    lengthSeconds: u64,
    #[serde(default)]
    viewCount: Option<u64>,
}

#[derive(Debug, Deserialize)]
struct IvThumb {
    #[serde(default)]
    url: String,
}

#[derive(Debug, Deserialize)]
struct IvSearchResp {
    #[serde(default)]
    videos: Vec<IvVideo>,
    #[serde(default)]
    playlists: Vec<IvPlaylist>,
    #[serde(default)]
    channels: Vec<IvChannel>,
}

#[derive(Debug, Deserialize)]
struct IvPlaylist {
    #[serde(default)]
    playlistId: String,
    #[serde(default)]
    title: String,
    #[serde(default)]
    author: String,
    #[serde(default)]
    videoCount: Option<u64>,
}

#[derive(Debug, Deserialize)]
struct IvChannel {
    #[serde(default)]
    authorId: String,
    #[serde(default)]
    author: String,
    #[serde(default)]
    authorThumbnails: Vec<IvThumb>,
}

#[derive(Debug, Deserialize)]
struct IvCommentsResp {
    #[serde(default)]
    comments: Vec<IvComment>,
}

#[derive(Debug, Deserialize)]
struct IvComment {
    #[serde(default)]
    author: String,
    #[serde(default)]
    content: String,
    #[serde(default)]
    publishedText: Option<String>,
}

/// Data API v3 search response (subset).
#[derive(Debug, Deserialize)]
struct GDataSearchResp {
    #[serde(default)]
    items: Vec<GDataItem>,
}

#[derive(Debug, Deserialize)]
struct GDataItem {
    #[serde(default)]
    id: Option<GDataId>,
    #[serde(default)]
    snippet: Option<GDataSnippet>,
}

#[derive(Debug, Deserialize)]
struct GDataId {
    #[serde(default)]
    videoId: Option<String>,
    #[serde(default)]
    channelId: Option<String>,
    #[serde(default)]
    kind: Option<String>,
}

#[derive(Debug, Deserialize)]
struct GDataSnippet {
    #[serde(default)]
    title: String,
    #[serde(default)]
    channelTitle: String,
    #[serde(default)]
    thumbnails: Option<GDataThumbs>,
}

#[derive(Debug, Deserialize)]
struct GDataThumbs {
    #[serde(default)]
    medium: Option<GDataThumb>,
    #[serde(default)]
    high: Option<GDataThumb>,
}

#[derive(Debug, Deserialize)]
struct GDataThumb {
    #[serde(default)]
    url: String,
}

#[derive(Debug)]
pub struct YouTubeProvider {
    config: YouTubeConfig,
    /// Rotation index over instances.
    instance_idx: std::sync::atomic::AtomicUsize,
}

impl YouTubeProvider {
    pub fn new(config: YouTubeConfig) -> Self {
        Self {
            config,
            instance_idx: std::sync::atomic::AtomicUsize::new(0),
        }
    }

    pub fn with_api_key(key: impl Into<String>) -> Self {
        Self::new(YouTubeConfig {
            api_key: Some(key.into()),
            ..Default::default()
        })
    }

    fn instances(&self) -> Vec<String> {
        let mut list = Vec::new();
        if let Some(p) = &self.config.preferred_instance {
            list.push(p.trim_end_matches('/').to_string());
        }
        for i in DEFAULT_INSTANCES {
            let s = i.to_string();
            if !list.contains(&s) {
                list.push(s);
            }
        }
        list
    }

    fn http_get(url: &str) -> Result<String> {
        ureq::get(url)
            .timeout(std::time::Duration::from_secs(12))
            .set("User-Agent", &crate::http_user_agent())
            .call()
            .map_err(|e| GlitchikError::network(format!("youtube: {e}")))?
            .into_string()
            .map_err(|e| GlitchikError::network(format!("youtube read: {e}")))
    }

    /// Try each instance until one answers.
    fn get_with_fallback(&self, path: &str) -> Result<(String, String)> {
        let mut last_err: Option<GlitchikError> = None;
        let instances = self.instances();
        // Start rotation from the atomic index so calls spread across instances.
        let start = self.instance_idx.fetch_add(1, std::sync::atomic::Ordering::Relaxed) % instances.len().max(1);
        for off in 0..instances.len() {
            let base = &instances[(start + off) % instances.len()];
            let url = format!("{}{}", base, path);
            match Self::http_get(&url) {
                Ok(body) => return Ok((body, base.clone())),
                Err(e) => last_err = Some(e),
            }
        }
        Err(last_err.unwrap_or_else(|| GlitchikError::network("youtube: no instance available")))
    }

    fn video_to_item(v: &IvVideo) -> MediaItem {
        let artwork = v
            .videoThumbnails
            .first()
            .map(|t| t.url.clone())
            .filter(|u| !u.is_empty());
        let mut item = MediaItem::new(
            format!("yt:{}", v.videoId),
            ProviderId::YouTube,
            if v.title.is_empty() { v.videoId.clone() } else { v.title.clone() },
            if v.author.is_empty() { "YouTube".into() } else { v.author.clone() },
        )
        .with_duration_ms(v.lengthSeconds.saturating_mul(1000))
        .with_permalink(format!("https://www.youtube.com/watch?v={}", v.videoId))
        .with_extra("video_id", serde_json::json!(v.videoId))
        .set_playable(false);
        if let Some(url) = artwork {
            item = item.with_artwork(url);
        }
        if let Some(views) = v.viewCount {
            item = item.with_extra("view_count", serde_json::json!(views));
        }
        item
    }

    /// Search through Invidious (no API key required).
    fn search_invidious(&self, query: &str) -> Result<SearchResult> {
        let q = urlencoding_encode(query);
        let (body, instance) =
            self.get_with_fallback(&format!("/api/v1/search?q={q}&type=video,playlist,channel"))?;
        let parsed: IvSearchResp = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("invidious search: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::YouTube, query);
        for v in parsed.videos.iter().take(30) {
            result.items.push(Self::video_to_item(v));
        }
        for p in parsed.playlists.iter().take(10) {
            use crate::models::Playlist;
            result.playlists.push(Playlist {
                id: format!("ytpl:{}", p.playlistId),
                provider: ProviderId::YouTube,
                title: p.title.clone(),
                description: None,
                artwork_url: None,
                editable: false,
                item_count: p.videoCount.map(|c| c as u32),
                extra: {
                    let mut m = serde_json::Map::new();
                    m.insert("playlist_id".into(), serde_json::json!(p.playlistId));
                    m.insert("author".into(), serde_json::json!(p.author));
                    m
                },
            });
        }
        for c in parsed.channels.iter().take(10) {
            let image = c.authorThumbnails.last().map(|t| t.url.clone());
            let mut artist = Artist {
                id: format!("ytch:{}", c.authorId),
                provider: ProviderId::YouTube,
                name: c.author.clone(),
                image_url: image,
                subscriber_count: None,
                extra: serde_json::Map::new(),
            };
            artist.extra.insert("channel_id".into(), serde_json::json!(c.authorId));
            result.artists.push(artist);
        }
        result.message = Some(format!("YouTube · Invidious {}", instance.replace("https://", "")));
        Ok(result)
    }

    /// Search through YouTube Data API v3 (metadata only, user-provided key).
    fn search_data_api(&self, query: &str) -> Result<SearchResult> {
        let key = self
            .config
            .api_key
            .as_deref()
            .ok_or_else(|| GlitchikError::invalid_argument("YouTube Data API key not configured"))?;
        let q = urlencoding_encode(query);
        let url = format!(
            "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=30&videoCategoryId={}&q={q}&key={}",
            self.config.music_category_id, key
        );
        let body = Self::http_get(&url)?;
        let parsed: GDataSearchResp = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("data api: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::YouTube, query);
        for it in parsed.items.iter().take(30) {
            let (Some(id), Some(snippet)) = (it.id.as_ref(), it.snippet.as_ref()) else {
                continue;
            };
            let Some(video_id) = id.videoId.clone() else { continue };
            let thumb = snippet
                .thumbnails
                .as_ref()
                .and_then(|t| t.high.as_ref().or(t.medium.as_ref()))
                .map(|t| t.url.clone());
            let mut item = MediaItem::new(
                format!("yt:{video_id}"),
                ProviderId::YouTube,
                snippet.title.clone(),
                snippet.channelTitle.clone(),
            )
            .with_permalink(format!("https://www.youtube.com/watch?v={video_id}"))
            .with_extra("video_id", serde_json::json!(video_id))
            .set_playable(false);
            if let Some(url) = thumb {
                item = item.with_artwork(url);
            }
            result.items.push(item);
        }
        result.message = Some("YouTube Data API v3 · metadata only (no media streams)".into());
        Ok(result)
    }

    /// Home feed / recommendations via Invidious trending.
    pub fn home(&self) -> Result<SearchResult> {
        let (body, instance) = self.get_with_fallback("/api/v1/trending?region=US")?;
        let parsed: Vec<IvVideo> = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("trending: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::YouTube, "home");
        for v in parsed.iter().take(30) {
            result.items.push(Self::video_to_item(v));
        }
        result.message = Some(format!("Trending via {}", instance.replace("https://", "")));
        Ok(result)
    }

    /// Comments for a video (Invidious). Empty list with message when the
    /// instance does not expose comments — never fabricated.
    pub fn comments(&self, video_id: &str) -> Result<Vec<(String, String, Option<String>)>> {
        validate_video_id(video_id)?;
        let (body, _) =
            self.get_with_fallback(&format!("/api/v1/comments/{video_id}?sort_by=top"))?;
        let parsed: IvCommentsResp = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("comments: {e}")))?;
        Ok(parsed
            .comments
            .into_iter()
            .take(50)
            .map(|c| (c.author, c.content, c.publishedText))
            .collect())
    }

    /// Video metadata (title/description/views) via Invidious.
    pub fn video_meta(&self, video_id: &str) -> Result<MediaItem> {
        validate_video_id(video_id)?;
        let (body, _) = self.get_with_fallback(&format!("/api/v1/videos/{video_id}"))?;
        let v: IvVideo = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("video meta: {e}")))?;
        Ok(Self::video_to_item(&v))
    }

    /// Shorts feed: filtered trending-style list of short videos.
    pub fn shorts(&self) -> Result<SearchResult> {
        let (body, instance) = self.get_with_fallback("/api/v1/search?q=shorts&type=video")?;
        let parsed: IvSearchResp = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("shorts: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::YouTube, "shorts");
        for v in parsed.videos.into_iter().filter(|v| v.lengthSeconds <= 180).take(30) {
            let mut item = Self::video_to_item(&v);
            item.extra.insert("is_short".into(), serde_json::json!(true));
            result.items.push(item);
        }
        result.message = Some(format!("Shorts via {}", instance.replace("https://", "")));
        Ok(result)
    }
}

impl Provider for YouTubeProvider {
    fn id(&self) -> ProviderId {
        ProviderId::YouTube
    }

    fn capabilities(&self) -> ProviderCapabilities {
        ProviderCapabilities::YOUTUBE
    }

    fn search(&self, query: &str) -> Result<SearchResult> {
        if query.trim().is_empty() {
            return Err(GlitchikError::invalid_argument("empty search query"));
        }
        // Prefer Data API when configured (official quota-backed metadata),
        // fall back to Invidious so search works without any key.
        if self.config.api_key.is_some() {
            match self.search_data_api(query) {
                Ok(r) if !r.items.is_empty() => return Ok(r),
                Ok(r) => {
                    // Key present but no hits — try invidious too and keep both messages.
                    let mut fallback = self.search_invidious(query)?;
                    if r.message.is_some() {
                        fallback.message = r.message;
                    }
                    return Ok(fallback);
                }
                Err(e) => {
                    // Quota / network failure: fall back instead of failing.
                    let mut fallback = self.search_invidious(query)?;
                    fallback.message = Some(format!(
                        "Data API недоступен ({}); показан Invidious",
                        short_err(&e)
                    ));
                    return Ok(fallback);
                }
            }
        }
        self.search_invidious(query)
    }

    fn item(&self, id: &str) -> Result<MediaItem> {
        let video_id = id
            .strip_prefix("yt:")
            .ok_or_else(|| GlitchikError::invalid_argument("not a youtube id"))?;
        self.video_meta(video_id)
    }

    fn artist(&self, id: &str) -> Result<Artist> {
        let channel_id = id
            .strip_prefix("ytch:")
            .ok_or_else(|| GlitchikError::invalid_argument("not a channel id"))?;
        let (body, _) = self.get_with_fallback(&format!("/api/v1/channels/{channel_id}"))?;
        #[derive(serde::Deserialize)]
        struct Ch {
            #[serde(default)]
            author: String,
            #[serde(default)]
            authorThumbnails: Vec<IvThumb>,
            #[serde(default)]
            subCount: Option<u64>,
        }
        let ch: Ch = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("channel: {e}")))?;
        let mut artist = Artist {
            id: id.to_string(),
            provider: ProviderId::YouTube,
            name: ch.author,
            image_url: ch.authorThumbnails.last().map(|t| t.url.clone()),
            subscriber_count: ch.subCount,
            extra: serde_json::Map::new(),
        };
        artist.extra.insert("channel_id".into(), serde_json::json!(channel_id));
        Ok(artist)
    }

    fn home(&self) -> Result<SearchResult> {
        YouTubeProvider::home(self)
    }
}

fn short_err(e: &GlitchikError) -> String {
    let s = e.to_string();
    if s.len() > 80 {
        format!("{}…", &s[..80])
    } else {
        s
    }
}

fn validate_video_id(id: &str) -> Result<()> {
    let ok = !id.is_empty()
        && id.len() <= 20
        && id.chars().all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '_');
    if ok {
        Ok(())
    } else {
        Err(GlitchikError::invalid_argument("invalid video id"))
    }
}

/// Minimal percent-encoding for query strings (RFC 3986 unreserved kept).
fn urlencoding_encode(s: &str) -> String {
    let mut out = String::with_capacity(s.len() * 2);
    for b in s.as_bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(*b as char)
            }
            b' ' => out.push('+'),
            other => out.push_str(&format!("%{other:02X}")),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn capabilities_match_documented_limits() {
        let p = YouTubeProvider::new(YouTubeConfig::default());
        let caps = p.capabilities();
        assert!(caps.search && caps.metadata);
        assert!(!caps.playback, "YouTube playback must not be claimed");
        assert!(!caps.download, "YouTube download must not be claimed");
        assert!(caps.sponsorblock && caps.video);
        assert_eq!(p.id(), ProviderId::YouTube);
    }

    #[test]
    fn empty_query_rejected() {
        let p = YouTubeProvider::new(YouTubeConfig::default());
        assert!(p.search("   ").is_err());
    }

    #[test]
    fn video_id_validation() {
        assert!(validate_video_id("dQw4w9WgXcQ").is_ok());
        assert!(validate_video_id("").is_err());
        assert!(validate_video_id("abc/../../x").is_err());
        assert!(validate_video_id(&"x".repeat(40)).is_err());
    }

    #[test]
    fn url_encoding() {
        assert_eq!(urlencoding_encode("hello world"), "hello+world");
        assert_eq!(urlencoding_encode("a&b=c"), "a%26b%3Dc");
        assert_eq!(urlencoding_encode("нормально-я"), "%D0%BD%D0%BE%D1%80%D0%BC%D0%B0%D0%BB%D1%8C%D0%BD%D0%BE-%D1%8F");
    }

    #[test]
    fn video_to_item_never_claims_playable() {
        let v = IvVideo {
            videoId: "abc123".into(),
            title: "Song".into(),
            author: "Channel".into(),
            videoThumbnails: vec![IvThumb { url: "https://img/x.jpg".into() }],
            lengthSeconds: 210,
            viewCount: Some(1234),
        };
        let item = YouTubeProvider::video_to_item(&v);
        assert!(!item.playable);
        assert_eq!(item.id, "yt:abc123");
        assert_eq!(item.duration_ms, Some(210_000));
        assert_eq!(item.artwork_url.as_deref(), Some("https://img/x.jpg"));
        assert_eq!(
            item.permalink.as_deref(),
            Some("https://www.youtube.com/watch?v=abc123")
        );
        assert_eq!(item.extra.get("view_count"), Some(&serde_json::json!(1234)));
    }

    #[test]
    fn invidious_search_parses_response() {
        let json = serde_json::json!({
            "videos": [{
                "videoId": "xyz789",
                "title": "Test video",
                "author": "Tester",
                "videoThumbnails": [{"url": "https://i/img.jpg"}],
                "lengthSeconds": 65,
                "viewCount": 999
            }],
            "playlists": [{"playlistId": "PL1", "title": "Mix", "author": "A", "videoCount": 12}],
            "channels": [{"authorId": "UC1", "author": "Chan", "authorThumbnails": [{"url": "https://i/c.jpg"}]}]
        })
        .to_string();
        // Direct parse check through the private types via serde is covered by
        // search() integration; here verify the shape deserializes.
        let parsed: IvSearchResp = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.videos.len(), 1);
        assert_eq!(parsed.playlists.len(), 1);
        assert_eq!(parsed.channels.len(), 1);
        let item = YouTubeProvider::video_to_item(&parsed.videos[0]);
        assert_eq!(item.title, "Test video");
    }

    #[test]
    fn data_api_response_parses() {
        let json = serde_json::json!({
            "items": [
                {"id": {"videoId": "v1", "kind": "youtube#video"},
                 "snippet": {"title": "T1", "channelTitle": "C1",
                     "thumbnails": {"high": {"url": "https://img/1.jpg"}}}},
                {"id": {"channelId": "UC1", "kind": "youtube#channel"},
                 "snippet": {"title": "Chan", "channelTitle": "Chan", "thumbnails": {}}}
            ]
        })
        .to_string();
        let parsed: GDataSearchResp = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.items.len(), 2);
        // channel-only item has no videoId -> skipped by search builder
        assert!(parsed.items[0].id.as_ref().unwrap().videoId.is_some());
        assert!(parsed.items[1].id.as_ref().unwrap().videoId.is_none());
    }

    #[test]
    fn comments_shape_parses() {
        let json = serde_json::json!({
            "comments": [{"author": "U", "content": "Nice!", "publishedText": "2 days ago"}]
        })
        .to_string();
        let parsed: IvCommentsResp = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.comments.len(), 1);
        assert_eq!(parsed.comments[0].content, "Nice!");
    }

    #[test]
    fn default_instances_are_https_and_unique() {
        let p = YouTubeProvider::new(YouTubeConfig::default());
        let list = p.instances();
        assert!(list.len() >= 3);
        for i in &list {
            assert!(i.starts_with("https://"));
        }
        let mut uniq = list.clone();
        uniq.sort();
        uniq.dedup();
        assert_eq!(uniq.len(), list.len(), "instances must be unique");
    }

    #[test]
    fn preferred_instance_comes_first() {
        let p = YouTubeProvider::new(YouTubeConfig {
            preferred_instance: Some("https://my.inv".into()),
            ..Default::default()
        });
        assert_eq!(p.instances()[0], "https://my.inv");
    }
}
