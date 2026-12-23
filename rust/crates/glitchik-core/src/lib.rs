//! # Glitchik Core
//!
//! Cross-platform Rust engine behind the Glitchik music player and
//! YouTube / YouTube Music client.
//!
//! The crate owns business logic — providers, extractors, queue, history,
//! library, playlists, themes, downloads, cache, SponsorBlock, sync, power —
//! while native UI layers (Android Compose, desktop toolkit, iOS) stay on
//! their platforms. Platform adapters talk to [`GlitchikCore`] or via the
//! C ABI in `glitchik-ffi`.
//!
//! Everything is additive: the existing Kotlin implementation keeps working
//! while features migrate module by module.

pub mod cache;
pub mod cobalt;
pub mod download;
pub mod error;
pub mod history;
pub mod library;
pub mod lyrics;
pub mod models;
pub mod power;
pub mod providers;
pub mod queue;
pub mod sponsorblock;
pub mod sync;
pub mod theme;
pub mod tunein;

pub use error::{GlitchikError, Result};

/// Product user-agent for outgoing requests (matches the Kotlin client).
pub fn http_user_agent() -> String {
    format!("Glitchik/{}", env!("CARGO_PKG_VERSION"))
}

/// Percent-encode a query component (RFC 3986 unreserved characters kept).
pub fn url_encode(s: &str) -> String {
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

use download::DownloadManager;
use history::HistoryEngine;
use library::LibraryEngine;
use power::{PowerManager, PowerProfile};
use providers::ProviderRegistry;
use queue::QueueEngine;
use sponsorblock::{SponsorBlockClient, SponsorConfig};
use sync::{SyncEngine, SyncPayload, SyncStatus};
use theme::{ThemeConfig, VisualStyle};

/// Application-wide state container exposed to platform layers.
#[derive(Default)]
pub struct GlitchikCore {
    pub cobalt: cobalt::CobaltResolver,
    pub tunein: tunein::TuneInClient,
    pub spotify: Option<providers::spotify::SpotifyProvider>,
    pub queue: QueueEngine,
    pub history: HistoryEngine,
    pub library: LibraryEngine,
    pub downloads: DownloadManager,
    pub cache: cache::CacheManager,
    pub themes: ThemeConfig,
    pub power: PowerManager,
    pub sponsor: SponsorBlockClient,
    pub sync: SyncEngine,
    pub providers: ProviderRegistry,
}

impl GlitchikCore {
    pub fn new() -> Self {
        Self {
            cobalt: cobalt::CobaltResolver::default(),
            tunein: tunein::TuneInClient::default(),
            spotify: None,
            queue: QueueEngine::new(),
            history: HistoryEngine::new(),
            library: LibraryEngine::new(),
            downloads: DownloadManager::new(3),
            cache: cache::CacheManager::default(),
            themes: ThemeConfig::default(),
            power: PowerManager::new(),
            sponsor: SponsorBlockClient::new(SponsorConfig::default()),
            sync: SyncEngine::new(),
            providers: ProviderRegistry::new(),
        }
    }

    /// Apply a user style choice to the music surface (independent of YouTube).
    pub fn set_music_style(&mut self, style: VisualStyle) {
        let accent = self.themes.music.accent;
        let dark = self.themes.music.dark;
        self.themes.apply_music_style(style, accent, dark);
    }

    /// Apply a user style choice to the YouTube surface.
    pub fn set_youtube_style(&mut self, style: VisualStyle) {
        let accent = self.themes.youtube.accent;
        let dark = self.themes.youtube.dark;
        self.themes.apply_youtube_style(style, accent, dark);
    }

    pub fn set_power_profile(&mut self, profile: PowerProfile) {
        self.power.set_profile(profile);
        // Keep cache limit in line with power policy.
        self.cache.set_limit(self.power.policy().cache_limit_bytes);
    }

    /// Play an item: updates queue, records history for the previous track.
    /// Returns the item to hand to the platform player.
    pub fn play_item(&mut self, item: models::MediaItem, context: Option<String>) -> Option<models::MediaItem> {
        // Record the outgoing track if it was playing.
        if let Some(prev) = self.queue.current_item().cloned() {
            let prev_id = prev.id.clone();
            if prev_id != item.id {
                self.history.record(prev, 0, context.clone());
            }
        }
        let list = vec![item];
        self.queue.set_queue(list, 0).ok()?;
        self.queue.current_item().cloned()
    }

    /// Replace the queue with a list starting at `index`.
    pub fn play_all(&mut self, items: Vec<models::MediaItem>, index: usize) -> Result<Option<models::MediaItem>> {
        if let Some(prev) = self.queue.current_item().cloned() {
            self.history.record(prev, 0, None);
        }
        self.queue.set_queue(items, index)?;
        Ok(self.queue.current_item().cloned())
    }

    /// Advance after a track finished; records it into history.
    pub fn on_track_finished(&mut self, listened_ms: u64) -> Option<models::MediaItem> {
        if let Some(prev) = self.queue.current_item().cloned() {
            self.history.record(prev, listened_ms, None);
        }
        self.queue.advance_after_finish()
    }

    /// Build a sync payload from current state.
    pub fn export_sync(&mut self, device_id: &str) -> SyncPayload {
        let library = self.library.snapshot().clone();
        let history = self.history.snapshot().clone();
        let queue = self.queue.snapshot().clone();
        let theme = self.themes.clone();
        self.sync.build_payload(device_id, library, history, queue, theme)
    }

    pub fn sync_status(&self) -> &SyncStatus {
        self.sync.status()
    }
}

/// Serialize a snapshot to pretty JSON (persistence helper for adapters).
pub fn to_json_pretty<T: serde::Serialize>(value: &T) -> String {
    serde_json::to_string_pretty(value).unwrap_or_else(|_| "{}".into())
}

/// Load a snapshot from JSON with an explicit fallback (never panics).
pub fn from_json_or<T: serde::de::DeserializeOwned>(json: &str, fallback: T) -> T {
    serde_json::from_str(json).unwrap_or(fallback)
}

#[cfg(test)]
mod integration_tests {
    use super::*;
    use crate::models::{MediaItem, ProviderId};

    fn local(id: &str) -> MediaItem {
        MediaItem::new(format!("local:{id}"), ProviderId::Local, format!("T{id}"), "Artist")
    }

    #[test]
    fn core_new_constructs_all_modules() {
        let core = GlitchikCore::new();
        assert!(core.queue.is_empty());
        assert!(core.history.is_empty());
        assert!(core.library.is_empty());
        assert_eq!(core.downloads.tasks().len(), 0);
        assert_eq!(core.cache.entry_count(), 0);
        assert_eq!(core.providers.list().len(), 0);
        assert_eq!(core.power.sample_count(), 0);
        assert_eq!(core.sync_status().state, sync::SyncState::NeverSynced);
    }

    #[test]
    fn independent_styles_for_music_and_youtube() {
        let mut core = GlitchikCore::new();
        core.set_music_style(VisualStyle::Material1);
        core.set_youtube_style(VisualStyle::LiquidGlass);
        // Give the YouTube surface its own accent: the assertion below then
        // proves that applying Ocean to music does not leak across surfaces.
        core.themes
            .apply_youtube_style(VisualStyle::LiquidGlass, theme::AccentChoice::Sunset, true);
        assert_eq!(core.themes.music.style, VisualStyle::Material1);
        assert_eq!(core.themes.youtube.style, VisualStyle::LiquidGlass);
        // Accents stay independent per surface.
        core.themes.apply_music_style(VisualStyle::Material2, theme::AccentChoice::Ocean, true);
        assert_eq!(core.themes.music.accent, theme::AccentChoice::Ocean);
        assert_ne!(core.themes.music.accent, core.themes.youtube.accent);
    }

    #[test]
    fn play_item_records_previous_into_history() {
        let mut core = GlitchikCore::new();
        core.play_item(local("a"), None);
        assert_eq!(core.queue.current_item().unwrap().id, "local:a");
        core.play_item(local("b"), Some("playlist".into()));
        assert_eq!(core.queue.current_item().unwrap().id, "local:b");
        let recent = core.history.recent(10);
        assert_eq!(recent.len(), 1, "previous track moved to history");
        assert_eq!(recent[0].item.id, "local:a");
        assert_eq!(recent[0].context.as_deref(), Some("playlist"));
    }

    #[test]
    fn on_track_finished_advances_and_records() {
        let mut core = GlitchikCore::new();
        core.play_all(vec![local("a"), local("b")], 0).unwrap();
        let next = core.on_track_finished(60_000);
        assert_eq!(next.unwrap().id, "local:b");
        let recent = core.history.recent(10);
        assert_eq!(recent[0].item.id, "local:a");
        assert_eq!(recent[0].listened_ms, 60_000);
    }

    #[test]
    fn power_profile_propagates_to_cache_limit() {
        let mut core = GlitchikCore::new();
        core.set_power_profile(PowerProfile::Saver);
        assert_eq!(core.cache.limit(), core.power.policy().cache_limit_bytes);
        assert!(!core.power.allow_prefetch());
    }

    #[test]
    fn export_sync_contains_all_state() {
        let mut core = GlitchikCore::new();
        core.play_all(vec![local("a")], 0).unwrap();
        core.library.create_playlist("P", vec!["local:a".into()]).unwrap();
        let payload = core.export_sync("device-1");
        assert_eq!(payload.device_id, "device-1");
        assert_eq!(payload.queue.entries.len(), 1);
        assert_eq!(payload.library.playlists.len(), 1);
        let json = serde_json::to_string(&payload).unwrap();
        let back: SyncPayload = serde_json::from_str(&json).unwrap();
        assert_eq!(back.queue.entries.len(), 1);
    }

    #[test]
    fn snapshot_persistence_helpers_do_not_panic() {
        let queue = queue::QueueSnapshot::default();
        let json = to_json_pretty(&queue);
        let restored: queue::QueueSnapshot = from_json_or(&json, queue::QueueSnapshot::default());
        assert!(restored.entries.is_empty());
        let broken: queue::QueueSnapshot = from_json_or("{broken", queue::QueueSnapshot::default());
        assert!(broken.entries.is_empty(), "corrupt json falls back safely");

        let history = history::HistorySnapshot::default();
        let _ = to_json_pretty(&history);
        let library = library::LibrarySnapshot::default();
        let _ = to_json_pretty(&library);
        let downloads = download::DownloadSnapshot::default();
        let _ = to_json_pretty(&downloads);
    }

    #[test]
    fn end_to_end_library_to_queue_flow() {
        let mut core = GlitchikCore::new();
        // 1. Scan produces local tracks.
        core.library.set_tracks(vec![
            library::LocalTrack {
                id: "local:1".into(),
                title: "One".into(),
                artist: "A".into(),
                album: None,
                duration_ms: Some(1000),
                year: None,
                track_no: None,
                uri: "/m/1.mp3".into(),
                artwork_uri: None,
                size_bytes: Some(10),
                is_offline: true,
            },
        ]);
        // 2. Play from library.
        let items = core.library.to_media_items(&core.library.snapshot().tracks.clone());
        let started = core.play_all(items, 0).unwrap();
        assert_eq!(started.unwrap().id, "local:1");
        // 3. Save queue as playlist.
        let ids: Vec<String> = core.queue.snapshot().entries.iter().map(|e| e.item.id.clone()).collect();
        core.library.create_playlist("From queue", ids).unwrap();
        assert_eq!(core.library.playlists().len(), 1);
        // 4. Finish -> history.
        let next = core.on_track_finished(1000);
        assert!(next.is_none(), "single track queue ends");
        assert_eq!(core.history.len(), 1);
        // 5. Export everything for sync.
        let payload = core.export_sync("dev");
        assert_eq!(payload.history.entries.len(), 1);
    }

}
