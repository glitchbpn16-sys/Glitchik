//! SoundCloud provider adapter via the user's own HTTPS gateway
//! (backend/soundcloud-gateway Cloudflare Worker). Client secrets live only on
//! the server — never in this crate or the app binary.

use crate::error::{GlitchikError, Result};
use crate::models::{MediaItem, ProviderId};
use crate::providers::{Provider, ProviderCapabilities, ResolvedStream, SearchResult, Artist};
use serde::Deserialize;

#[derive(Debug, Clone)]
pub struct SoundCloudConfig {
    /// Gateway base url, e.g. https://sc-gateway.example.workers.dev
    pub gateway_url: Option<String>,
}

impl Default for SoundCloudConfig {
    fn default() -> Self {
        Self { gateway_url: None }
    }
}

/// Gateway search response item (mirrors backend/soundcloud-gateway contract).
#[derive(Debug, Clone, Deserialize)]
pub struct GatewayTrack {
    #[serde(default)]
    pub id: String,
    #[serde(default)]
    pub title: String,
    #[serde(default)]
    pub user: Option<GatewayUser>,
    #[serde(default)]
    pub duration_ms: Option<u64>,
    #[serde(default)]
    pub artwork_url: Option<String>,
    #[serde(default)]
    pub permalink_url: Option<String>,
    #[serde(default)]
    pub playable: Option<bool>,
}

#[derive(Debug, Clone, Deserialize)]
pub struct GatewayUser {
    #[serde(default)]
    pub username: Option<String>,
}

#[derive(Debug, Deserialize)]
struct GatewaySearchResponse {
    #[serde(default)]
    tracks: Vec<GatewayTrack>,
}

#[derive(Debug, Deserialize)]
struct GatewayStreamResponse {
    #[serde(default)]
    url: String,
    #[serde(default)]
    kind: Option<String>,
    #[serde(default)]
    expires_at: Option<u64>,
}

#[derive(Debug, Clone)]
pub struct SoundCloudProvider {
    config: SoundCloudConfig,
}

impl SoundCloudProvider {
    pub fn new(config: SoundCloudConfig) -> Self {
        Self { config }
    }

    pub fn with_gateway(url: impl Into<String>) -> Self {
        Self::new(SoundCloudConfig {
            gateway_url: Some(url.into()),
        })
    }

    pub fn gateway_url(&self) -> Option<&str> {
        self.config.gateway_url.as_deref()
    }

    pub fn set_gateway(&mut self, url: Option<String>) {
        self.config.gateway_url = url;
    }

    fn gateway(&self) -> Result<&str> {
        self.config
            .gateway_url
            .as_deref()
            .filter(|u| u.starts_with("https://") && !u.contains(' '))
            .ok_or_else(|| {
                GlitchikError::invalid_argument(
                    "SoundCloud gateway не настроен: укажите HTTPS-адрес своего gateway в настройках",
                )
            })
    }

    fn http_get(url: &str) -> Result<String> {
        ureq::get(url)
            .timeout(std::time::Duration::from_secs(12))
            .set("User-Agent", &crate::http_user_agent())
            .call()
            .map_err(|e| GlitchikError::network(format!("soundcloud: {e}")))?
            .into_string()
            .map_err(|e| GlitchikError::network(format!("soundcloud read: {e}")))
    }

    fn http_post_json(url: &str, body: &str) -> Result<String> {
        ureq::post(url)
            .timeout(std::time::Duration::from_secs(12))
            .set("Content-Type", "application/json")
            .set("User-Agent", &crate::http_user_agent())
            .send_string(body)
            .map_err(|e| GlitchikError::network(format!("soundcloud: {e}")))?
            .into_string()
            .map_err(|e| GlitchikError::network(format!("soundcloud read: {e}")))
    }

    fn track_to_item(t: &GatewayTrack) -> MediaItem {
        let artist = t
            .user
            .as_ref()
            .and_then(|u| u.username.clone())
            .unwrap_or_else(|| "SoundCloud".into());
        let mut item = MediaItem::new(
            format!("sc:{}", t.id),
            ProviderId::SoundCloud,
            if t.title.is_empty() { t.id.clone() } else { t.title.clone() },
            artist,
        )
        .with_extra("soundcloud_id", serde_json::json!(t.id))
        .set_playable(t.playable.unwrap_or(true));
        if let Some(d) = t.duration_ms {
            item = item.with_duration_ms(d);
        }
        if let Some(a) = &t.artwork_url {
            item = item.with_artwork(a.clone());
        }
        if let Some(p) = &t.permalink_url {
            item = item.with_permalink(p.clone());
        }
        item
    }

    /// GET /api/soundcloud/search?q=...
    pub fn search_tracks(&self, query: &str) -> Result<SearchResult> {
        let base = self.gateway()?;
        let encoded = url_encode(query);
        let url = format!("{base}/api/soundcloud/search?q={encoded}");
        let body = Self::http_get(&url)?;
        let parsed: GatewaySearchResponse = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("soundcloud search: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::SoundCloud, query);
        for t in parsed.tracks.iter().take(40) {
            result.items.push(Self::track_to_item(t));
        }
        if result.items.is_empty() {
            result.message = Some("SoundCloud: ничего не найдено (или gateway вернул пустой список)".into());
        }
        Ok(result)
    }

    /// Resolve a playable HLS url: POST {"urn": "..."} to
    /// /api/soundcloud/tracks/{urn}/stream
    pub fn resolve(&self, track_id: &str) -> Result<ResolvedStream> {
        let base = self.gateway()?;
        let urn = track_id
            .strip_prefix("sc:")
            .ok_or_else(|| GlitchikError::invalid_argument("not a soundcloud id"))?;
        if urn.is_empty() || urn.contains('/') {
            return Err(GlitchikError::invalid_argument("invalid soundcloud id"));
        }
        let url = format!("{base}/api/soundcloud/tracks/{urn}/stream");
        let body = Self::http_post_json(&url, "{}")?;
        let parsed: GatewayStreamResponse = serde_json::from_str(&body)
            .map_err(|e| GlitchikError::invalid_data(format!("soundcloud stream: {e}")))?;
        if parsed.url.is_empty() {
            return Err(GlitchikError::provider(
                "SoundCloud gateway не вернул ссылку на поток (трек может быть приватным или требовать подписку)",
            ));
        }
        let kind = parsed.kind.unwrap_or_else(|| {
            if parsed.url.contains(".m3u8") {
                "hls".into()
            } else {
                "progressive".into()
            }
        });
        // HLS streams are for playback only; Download Manager accepts direct
        // progressive files, so mark downloadable only for non-HLS.
        let downloadable = kind == "progressive" && !parsed.url.contains(".m3u8");
        Ok(ResolvedStream {
            item_id: format!("sc:{urn}"),
            url: parsed.url,
            kind,
            content_type: None,
            bitrate_kbps: None,
            expires_at: parsed.expires_at,
            downloadable,
        })
    }
}

impl Provider for SoundCloudProvider {
    fn id(&self) -> ProviderId {
        ProviderId::SoundCloud
    }

    fn capabilities(&self) -> ProviderCapabilities {
        ProviderCapabilities::SOUNDCLOUD
    }

    fn search(&self, query: &str) -> Result<SearchResult> {
        if query.trim().is_empty() {
            return Err(GlitchikError::invalid_argument("empty search query"));
        }
        self.search_tracks(query)
    }

    fn item(&self, id: &str) -> Result<MediaItem> {
        // Gateway does not expose a single-track endpoint in v1; search-based
        // metadata is used by the UI. Report honestly instead of guessing.
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: "soundcloud",
            capability: "single track metadata",
            reason: "gateway v1 реализует поиск и resolve потока; карточка трека строится из результатов поиска".into(),
        })
    }

    fn resolve_stream(&self, id: &str) -> Result<ResolvedStream> {
        self.resolve(id)
    }

    fn artist(&self, id: &str) -> Result<Artist> {
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: "soundcloud",
            capability: "artist page",
            reason: "gateway v1 не отдаёт страницы артистов; данные берутся из поиска".into(),
        })
    }
}

/// RFC 3986 query encoding (space -> %20).
fn url_encode(s: &str) -> String {
    let mut out = String::with_capacity(s.len() * 2);
    for b in s.as_bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(*b as char)
            }
            b' ' => out.push_str("%20"),
            other => out.push_str(&format!("%{other:02X}")),
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    fn track_json() -> &'static str {
        r#"{"tracks":[
            {"id":"1234","title":"My Song","user":{"username":"DJ"},
             "duration_ms":185000,"artwork_url":"https://img/a.jpg",
             "permalink_url":"https://soundcloud.com/dj/my-song","playable":true},
            {"id":"5678","title":"Private","user":{"username":"X"},
             "duration_ms":1000,"playable":false}
        ]}"#
    }

    #[test]
    fn capabilities_allow_playback_only_via_gateway() {
        let p = SoundCloudProvider::new(SoundCloudConfig::default());
        let caps = p.capabilities();
        assert!(caps.search && caps.playback);
        assert!(!caps.download, "HLS streams are not downloadable content");
        assert!(!caps.auth);
    }

    #[test]
    fn missing_gateway_is_explicit_error_not_fake_results() {
        let p = SoundCloudProvider::new(SoundCloudConfig::default());
        let err = p.search("song").unwrap_err();
        assert!(err.to_string().contains("gateway"), "message names the missing piece");
        let err = p.resolve_stream("sc:1").unwrap_err();
        assert!(err.to_string().contains("gateway"));
    }

    #[test]
    fn http_gateway_url_required() {
        let mut p = SoundCloudProvider::new(SoundCloudConfig::default());
        p.set_gateway(Some("http://insecure".into()));
        assert!(p.search("x").is_err(), "plain http gateway rejected");
        p.set_gateway(Some("https://gw.example".into()));
        // Gateway now configured; the next failure would be network-level.
        assert_eq!(p.gateway_url(), Some("https://gw.example"));
    }

    #[test]
    fn search_parses_gateway_contract() {
        let parsed: GatewaySearchResponse = serde_json::from_str(track_json()).unwrap();
        assert_eq!(parsed.tracks.len(), 2);
        let item = SoundCloudProvider::track_to_item(&parsed.tracks[0]);
        assert_eq!(item.id, "sc:1234");
        assert_eq!(item.artist, "DJ");
        assert_eq!(item.duration_ms, Some(185_000));
        assert!(item.playable);
        assert_eq!(
            item.permalink.as_deref(),
            Some("https://soundcloud.com/dj/my-song")
        );
        let priv_item = SoundCloudProvider::track_to_item(&parsed.tracks[1]);
        assert!(!priv_item.playable, "unplayable tracks flagged honestly");
    }

    #[test]
    fn stream_response_marks_hls_not_downloadable() {
        let body = r#"{"url":"https://cf-hls.stream/x/playlist.m3u8","kind":"hls","expires_at":99}"#;
        let parsed: GatewayStreamResponse = serde_json::from_str(body).unwrap();
        let url = parsed.url.clone();
        let kind = parsed.kind.clone().unwrap_or_default();
        let downloadable = kind == "progressive" && !url.contains(".m3u8");
        assert!(!downloadable, "HLS must not be marked downloadable");
        assert_eq!(parsed.expires_at, Some(99));

        let body2 = r#"{"url":"https://cf.media/x/track.mp3"}"#;
        let parsed2: GatewayStreamResponse = serde_json::from_str(body2).unwrap();
        let kind2 = if parsed2.url.contains(".m3u8") { "hls" } else { "progressive" };
        let dl2 = kind2 == "progressive" && !parsed2.url.contains(".m3u8");
        assert!(dl2, "direct mp3 is downloadable");
    }

    #[test]
    fn item_and_artist_report_real_limits() {
        let p = SoundCloudProvider::new(SoundCloudConfig {
            gateway_url: Some("https://gw".into()),
        });
        match p.item("sc:1").unwrap_err() {
            GlitchikError::Unsupported { capability, .. } => {
                assert_eq!(capability, "single track metadata")
            }
            other => panic!("unexpected {other:?}"),
        }
        match p.artist("sc:1").unwrap_err() {
            GlitchikError::Unsupported { capability, .. } => assert_eq!(capability, "artist page"),
            other => panic!("unexpected {other:?}"),
        }
    }

    #[test]
    fn resolve_validates_id_shape() {
        let p = SoundCloudProvider::new(SoundCloudConfig {
            gateway_url: Some("https://gw".into()),
        });
        assert!(p.resolve("not-sc").is_err());
        assert!(p.resolve("sc:").is_err());
        assert!(p.resolve("sc:../etc").is_err());
    }

    #[test]
    fn empty_query_rejected() {
        let p = SoundCloudProvider::with_gateway("https://gw");
        assert!(p.search(" ").is_err());
    }

    #[test]
    fn url_encode_is_valid() {
        assert_eq!(url_encode("hello world"), "hello%20world");
        assert_eq!(url_encode("a&b"), "a%26b");
        assert_eq!(url_encode("ok-1_2.tilde~"), "ok-1_2.tilde~");
    }
}
