//! Provider engine: pluggable music/video source adapters with a uniform
//! facade. Every provider declares its real capabilities up front so the UI
//! can never show fake buttons for unsupported operations.

pub mod soundcloud;
pub mod spotify;
pub mod ytmusic;
pub mod youtube;

use crate::error::{GlitchikError, Result};
use crate::models::{Album, Artist, MediaItem, Playlist, ProviderId};
use serde::{Deserialize, Serialize};

/// What a provider can actually do. Capabilities are advertised honestly.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct ProviderCapabilities {
    pub search: bool,
    pub metadata: bool,
    /// Native in-app audio playback through allowed streams.
    pub playback: bool,
    /// Downloading of content through allowed mechanisms.
    pub download: bool,
    /// User library (favorites / playlists) access.
    pub library: bool,
    /// OAuth / account authorization available.
    pub auth: bool,
    /// SponsorBlock relevance (YouTube family only).
    pub sponsorblock: bool,
    /// Video playback surface (YouTube family).
    pub video: bool,
}

impl ProviderCapabilities {
    /// Spotify: full metadata + library + OAuth, but NO playback/download
    /// (Spotify Web API exposes no audio streams to third-party apps).
    pub const SPOTIFY: Self = Self {
        search: true,
        metadata: true,
        playback: false,
        download: false,
        library: true,
        auth: true,
        sponsorblock: false,
        video: false,
    };

    /// YouTube: metadata/search via public frontends; playback & download are
    /// NOT extracted — users are sent to the official app/browser, and
    /// SponsorBlock applies to the official playback experience.
    pub const YOUTUBE: Self = Self {
        search: true,
        metadata: true,
        playback: false,
        download: false,
        library: true,
        auth: false,
        sponsorblock: true,
        video: true,
    };

    /// SoundCloud through the user's own gateway: search + HLS stream resolve
    /// = real playback; downloads only when the gateway provides a direct url.
    pub const SOUNDCLOUD: Self = Self {
        search: true,
        metadata: true,
        playback: true,
        download: false,
        library: false,
        auth: false,
        sponsorblock: false,
        video: false,
    };

    /// Local files: everything works offline.
    pub const LOCAL: Self = Self {
        search: true,
        metadata: true,
        playback: true,
        download: true,
        library: true,
        auth: false,
        sponsorblock: false,
        video: true,
    };
}

/// Authentication/token store abstraction implemented by the platform layer
/// (Android Keystore, macOS Keychain, Windows DPAPI, Linux secret service).
pub trait TokenStore: Send + Sync {
    fn get(&self, key: &str) -> Result<Option<String>>;
    fn set(&self, key: &str, value: &str) -> Result<()>;
    fn delete(&self, key: &str) -> Result<()>;
}

/// In-memory store for tests and platforms without a secure store yet.
#[derive(Debug, Default)]
pub struct MemTokenStore {
    inner: std::sync::Mutex<std::collections::HashMap<String, String>>,
}

impl TokenStore for MemTokenStore {
    fn get(&self, key: &str) -> Result<Option<String>> {
        Ok(self.inner.lock().unwrap().get(key).cloned())
    }
    fn set(&self, key: &str, value: &str) -> Result<()> {
        self.inner.lock().unwrap().insert(key.to_string(), value.to_string());
        Ok(())
    }
    fn delete(&self, key: &str) -> Result<()> {
        self.inner.lock().unwrap().remove(key);
        Ok(())
    }
}

/// Search result bundle for one provider.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SearchResult {
    pub provider: ProviderId,
    pub query: String,
    pub items: Vec<MediaItem>,
    /// Artists found in this query.
    pub artists: Vec<Artist>,
    /// Playlists / albums found.
    pub playlists: Vec<Playlist>,
    /// Human-readable status (empty on success). Shown to the user verbatim —
    /// errors are never hidden.
    pub message: Option<String>,
}

impl SearchResult {
    pub fn empty(provider: ProviderId, query: impl Into<String>) -> Self {
        Self {
            provider,
            query: query.into(),
            items: Vec::new(),
            artists: Vec::new(),
            playlists: Vec::new(),
            message: None,
        }
    }
}

/// The uniform provider interface used by the facade.
pub trait Provider: Send + Sync {
    fn id(&self) -> ProviderId;
    fn capabilities(&self) -> ProviderCapabilities;

    /// Search tracks/videos. Must return an empty result with an explanatory
    /// message rather than fabricating playable items.
    fn search(&self, query: &str) -> Result<SearchResult>;

    /// Fetch detailed metadata for one item id.
    fn item(&self, id: &str) -> Result<MediaItem>;

    /// Resolve a playback url when the provider supports it.
    fn resolve_stream(&self, id: &str) -> Result<ResolvedStream> {
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: self.id().as_str(),
            capability: "playback",
            reason: "this provider does not expose playable streams".into(),
        })
    }

    /// Channel / artist details.
    fn artist(&self, id: &str) -> Result<Artist> {
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: self.id().as_str(),
            capability: "artist details",
            reason: "not supported by this provider adapter".into(),
        })
    }

    /// Album details.
    fn album(&self, id: &str) -> Result<Album> {
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: self.id().as_str(),
            capability: "album details",
            reason: "not supported by this provider adapter".into(),
        })
    }

    /// Playlist listing (remote or user-owned).
    fn playlist(&self, id: &str) -> Result<Playlist> {
        let _ = id;
        Err(GlitchikError::Unsupported {
            provider: self.id().as_str(),
            capability: "playlist",
            reason: "not supported by this provider adapter".into(),
        })
    }

    /// Recommended / home feed items (YouTube home, YTM mixes...).
    fn home(&self) -> Result<SearchResult> {
        Err(GlitchikError::Unsupported {
            provider: self.id().as_str(),
            capability: "home feed",
            reason: "not supported by this provider adapter".into(),
        })
    }
}

/// A concrete playable stream produced by a provider that supports playback.
#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ResolvedStream {
    pub item_id: String,
    /// Direct media url (progressive http(s) or HLS playlist url).
    pub url: String,
    /// "progressive" | "hls" | "dash"
    pub kind: String,
    /// MIME type when known.
    pub content_type: Option<String>,
    /// Bitrate in kbps when known.
    pub bitrate_kbps: Option<u32>,
    /// Expiry epoch millis for signed urls.
    pub expires_at: Option<u64>,
    /// True when url may be persisted to disk by the Download Manager.
    pub downloadable: bool,
}

/// Facade holding all registered providers.
pub struct ProviderRegistry {
    providers: std::collections::HashMap<ProviderId, Box<dyn Provider>>,
}

impl Default for ProviderRegistry {
    fn default() -> Self {
        Self::new()
    }
}

impl ProviderRegistry {
    pub fn new() -> Self {
        Self {
            providers: std::collections::HashMap::new(),
        }
    }

    pub fn register(&mut self, provider: Box<dyn Provider>) {
        self.providers.insert(provider.id(), provider);
    }

    pub fn get(&self, id: ProviderId) -> Option<&dyn Provider> {
        self.providers.get(&id).map(|b| b.as_ref())
    }

    pub fn list(&self) -> Vec<(ProviderId, ProviderCapabilities)> {
        let mut list: Vec<_> = self
            .providers
            .values()
            .map(|p| (p.id(), p.capabilities()))
            .collect();
        list.sort_by_key(|(id, _)| id.as_str());
        list
    }

    /// Search across several providers, merging results; per-provider errors
    /// are reported as messages instead of failing the whole request.
    pub fn search_all(&self, query: &str, providers: &[ProviderId]) -> Vec<SearchResult> {
        providers
            .iter()
            .filter_map(|id| self.get(*id))
            .map(|p| match p.search(query) {
                Ok(r) => r,
                Err(e) => {
                    let mut r = SearchResult::empty(p.id(), query);
                    r.message = Some(e.to_string());
                    r
                }
            })
            .collect()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    struct FakeProvider {
        id: ProviderId,
        caps: ProviderCapabilities,
        fail: bool,
    }

    impl Provider for FakeProvider {
        fn id(&self) -> ProviderId {
            self.id
        }
        fn capabilities(&self) -> ProviderCapabilities {
            self.caps
        }
        fn search(&self, query: &str) -> Result<SearchResult> {
            if self.fail {
                Err(GlitchikError::network("boom"))
            } else {
                Ok(SearchResult {
                    provider: self.id,
                    query: query.into(),
                    items: vec![MediaItem::new(format!("{}:1", self.id), self.id, "T", "A")],
                    artists: vec![],
                    playlists: vec![],
                    message: None,
                })
            }
        }
        fn item(&self, _id: &str) -> Result<MediaItem> {
            Ok(MediaItem::new(format!("{}:1", self.id), self.id, "T", "A"))
        }
    }

    #[test]
    fn capabilities_are_honest() {
        assert!(!ProviderCapabilities::SPOTIFY.playback, "Spotify must not claim playback");
        assert!(!ProviderCapabilities::SPOTIFY.download);
        assert!(ProviderCapabilities::SPOTIFY.auth && ProviderCapabilities::SPOTIFY.library);
        assert!(!ProviderCapabilities::YOUTUBE.playback, "YouTube must not claim native playback");
        assert!(ProviderCapabilities::YOUTUBE.sponsorblock && ProviderCapabilities::YOUTUBE.video);
        assert!(ProviderCapabilities::SOUNDCLOUD.playback, "SoundCloud gateway resolves streams");
        assert!(ProviderCapabilities::LOCAL.playback && ProviderCapabilities::LOCAL.download);
        assert_eq!(ProviderCapabilities::SPOTIFY.search, true);
    }

    #[test]
    fn default_resolve_stream_reports_unsupported() {
        struct NoPlayback;
        impl Provider for NoPlayback {
            fn id(&self) -> ProviderId {
                ProviderId::Spotify
            }
            fn capabilities(&self) -> ProviderCapabilities {
                ProviderCapabilities::SPOTIFY
            }
            fn search(&self, _: &str) -> Result<SearchResult> {
                Ok(SearchResult::empty(ProviderId::Spotify, ""))
            }
            fn item(&self, _id: &str) -> Result<MediaItem> {
                Err(GlitchikError::Unsupported {
                    provider: "fake",
                    capability: "item metadata",
                    reason: "test stub".into(),
                })
            }
        }
        let p = NoPlayback;
        let err = p.resolve_stream("x").unwrap_err();
        match err {
            GlitchikError::Unsupported { provider, capability, .. } => {
                assert_eq!(provider, "spotify");
                assert_eq!(capability, "playback");
            }
            other => panic!("wrong error: {other:?}"),
        }
    }

    #[test]
    fn registry_search_merges_and_isolates_errors() {
        let mut reg = ProviderRegistry::new();
        reg.register(Box::new(FakeProvider {
            id: ProviderId::SoundCloud,
            caps: ProviderCapabilities::SOUNDCLOUD,
            fail: false,
        }));
        reg.register(Box::new(FakeProvider {
            id: ProviderId::Spotify,
            caps: ProviderCapabilities::SPOTIFY,
            fail: true,
        }));
        let results = reg.search_all("song", &[ProviderId::SoundCloud, ProviderId::Spotify, ProviderId::YouTube]);
        assert_eq!(results.len(), 2, "unregistered provider skipped");
        let sc = results.iter().find(|r| r.provider == ProviderId::SoundCloud).unwrap();
        assert_eq!(sc.items.len(), 1, "success merged");
        let sp = results.iter().find(|r| r.provider == ProviderId::Spotify).unwrap();
        assert!(sp.items.is_empty());
        assert!(sp.message.as_deref().unwrap_or("").contains("boom"), "error surfaced as message");
        let list = reg.list();
        assert_eq!(list.len(), 2);
        assert_eq!(list[0].0, ProviderId::SoundCloud, "sorted by id");
    }

    #[test]
    fn token_store_roundtrip() {
        let store = MemTokenStore::default();
        assert_eq!(store.get("k").unwrap(), None);
        store.set("k", "v").unwrap();
        assert_eq!(store.get("k").unwrap().as_deref(), Some("v"));
        store.delete("k").unwrap();
        assert_eq!(store.get("k").unwrap(), None);
    }

    #[test]
    fn search_result_empty_has_no_fake_items() {
        let r = SearchResult::empty(ProviderId::YouTube, "q");
        assert!(r.items.is_empty() && r.artists.is_empty());
        assert_eq!(r.message, None);
    }
}
