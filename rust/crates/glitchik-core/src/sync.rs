//! Sync engine: user data (favorites, playlists, history, theme config)
//! synchronization between devices. Actual transport is pluggable; the default
//! is an encrypted-at-rest local export blob plus optional remote endpoint
//! supplied by the user (own server / WebDAV). No secrets are stored here.

use crate::error::{GlitchikError, Result};
use crate::library::LibrarySnapshot;
use crate::models::Playlist;
use crate::history::HistorySnapshot;
use crate::queue::QueueSnapshot;
use crate::theme::ThemeConfig;
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct SyncPayload {
    pub schema_version: u32,
    pub device_id: String,
    pub app_version: String,
    pub library: LibrarySnapshot,
    pub history: HistorySnapshot,
    pub queue: QueueSnapshot,
    pub theme: ThemeConfig,
    /// Unix millis of last successful sync.
    pub synced_at: u64,
}

impl Default for SyncPayload {
    fn default() -> Self {
        Self {
            schema_version: 1,
            device_id: "unknown".into(),
            app_version: env!("CARGO_PKG_VERSION").into(),
            library: LibrarySnapshot::default(),
            history: HistorySnapshot::default(),
            queue: QueueSnapshot::default(),
            theme: ThemeConfig::default(),
            synced_at: 0,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum SyncState {
    NeverSynced,
    Syncing,
    Synced,
    /// Last attempt failed; `error` holds reason.
    Error,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SyncStatus {
    pub state: SyncState,
    pub last_synced_at: u64,
    pub last_error: Option<String>,
    /// Items pending upload since last successful sync.
    pub pending_items: u32,
}

impl Default for SyncStatus {
    fn default() -> Self {
        Self {
            state: SyncState::NeverSynced,
            last_synced_at: 0,
            last_error: None,
            pending_items: 0,
        }
    }
}

/// Merge strategy when both sides changed.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum MergeStrategy {
    /// Keep the side with the newer `synced_at`.
    NewestWins,
    /// Union of items (favorites/playlists merged).
    Union,
    /// Local side always wins (safe default for user edits).
    LocalWins,
    /// Remote side always wins.
    RemoteWins,
}

#[derive(Debug, Clone)]
pub struct SyncEngine {
    status: SyncStatus,
    strategy: MergeStrategy,
    /// Endpoint configured by the user (own server); None = export-only mode.
    endpoint: Option<String>,
    clock_ms: u64,
}

impl Default for SyncEngine {
    fn default() -> Self {
        Self::new()
    }
}

impl SyncEngine {
    pub fn new() -> Self {
        Self {
            status: SyncStatus::default(),
            strategy: MergeStrategy::NewestWins,
            endpoint: None,
            clock_ms: 0,
        }
    }

    pub fn status(&self) -> &SyncStatus {
        &self.status
    }

    pub fn set_strategy(&mut self, strategy: MergeStrategy) {
        self.strategy = strategy;
    }

    pub fn set_endpoint(&mut self, endpoint: Option<String>) {
        self.endpoint = endpoint;
    }

    pub fn endpoint(&self) -> Option<&str> {
        self.endpoint.as_deref()
    }

    fn tick(&mut self) -> u64 {
        self.clock_ms += 1;
        self.clock_ms
    }

    /// Build a payload from current local state.
    pub fn build_payload(
        &mut self,
        device_id: &str,
        library: LibrarySnapshot,
        history: HistorySnapshot,
        queue: QueueSnapshot,
        theme: ThemeConfig,
    ) -> SyncPayload {
        let now = self.tick();
        SyncPayload {
            schema_version: 1,
            device_id: device_id.to_string(),
            app_version: env!("CARGO_PKG_VERSION").into(),
            library,
            history,
            queue,
            theme,
            synced_at: now,
        }
    }

    /// Serialize payload for transport / local export.
    pub fn encode(payload: &SyncPayload) -> Result<String> {
        serde_json::to_string(payload).map_err(|e| GlitchikError::invalid_data(e.to_string()))
    }

    /// Parse and validate an incoming payload.
    pub fn decode(json: &str) -> Result<SyncPayload> {
        let payload: SyncPayload =
            serde_json::from_str(json).map_err(|e| GlitchikError::invalid_data(format!("sync payload: {e}")))?;
        if payload.schema_version > 1 {
            return Err(GlitchikError::invalid_data(format!(
                "unsupported sync schema {}",
                payload.schema_version
            )));
        }
        Ok(payload)
    }

    /// Merge remote payload into local snapshots according to strategy.
    /// Returns merged library/history to apply locally.
    pub fn merge(&self, local: &SyncPayload, remote: &SyncPayload) -> (LibrarySnapshot, HistorySnapshot) {
        match self.strategy {
            MergeStrategy::LocalWins => (local.library.clone(), local.history.clone()),
            MergeStrategy::RemoteWins => (remote.library.clone(), remote.history.clone()),
            MergeStrategy::NewestWins => {
                if remote.synced_at >= local.synced_at {
                    (remote.library.clone(), merge_history(remote, local))
                } else {
                    (local.library.clone(), merge_history(local, remote))
                }
            }
            MergeStrategy::Union => {
                let mut library = local.library.clone();
                // Union tracks by id.
                for t in &remote.library.tracks {
                    if !library.tracks.iter().any(|x| x.id == t.id) {
                        library.tracks.push(t.clone());
                    }
                }
                // Union favorites.
                for f in &remote.library.favorites {
                    if !library.favorites.contains(f) {
                        library.favorites.push(f.clone());
                    }
                }
                // Union playlists by id (union items).
                for p in &remote.library.playlists {
                    match library.playlists.iter_mut().find(|x| x.id == p.id) {
                        Some(existing) => {
                            for i in &p.items {
                                if !existing.items.contains(i) {
                                    existing.items.push(i.clone());
                                }
                            }
                            existing.updated_at = existing.updated_at.max(p.updated_at);
                        }
                        None => library.playlists.push(p.clone()),
                    }
                }
                let history = merge_history(local, remote);
                (library, history)
            }
        }
    }

    /// Mark a successful sync.
    pub fn mark_synced(&mut self) {
        let now = self.tick();
        self.status.state = SyncState::Synced;
        self.status.last_synced_at = now;
        self.status.last_error = None;
        self.status.pending_items = 0;
    }

    /// Mark a failed attempt with reason (errors are never hidden).
    pub fn mark_error(&mut self, error: impl Into<String>) {
        self.status.state = SyncState::Error;
        self.status.last_error = Some(error.into());
    }

    pub fn mark_syncing(&mut self) {
        self.status.state = SyncState::Syncing;
    }

    /// Increase pending counter when local data changed.
    pub fn bump_pending(&mut self, count: u32) {
        self.status.pending_items = self.status.pending_items.saturating_add(count);
    }

    /// Provider-level sync surface (favorites/playlists of remote providers).
    /// Spotify etc. expose their own APIs; this records which providers were
    /// included in the last sync for UI transparency.
    pub fn provider_scope(providers: &[crate::models::ProviderId]) -> Vec<String> {
        providers.iter().map(|p| p.as_str().to_string()).collect()
    }

    /// Convert a remote provider playlist into a local playlist import preview.
    pub fn import_preview(playlist: &Playlist) -> (String, u32) {
        (playlist.title.clone(), playlist.item_count.unwrap_or(0))
    }
}

/// Union history: remote entries not present locally (by id+timestamp) are
/// prepended, newest first.
fn merge_history(base: &SyncPayload, extra: &SyncPayload) -> HistorySnapshot {
    let mut entries = base.history.entries.clone();
    for e in &extra.history.entries {
        if !entries
            .iter()
            .any(|x| x.item.id == e.item.id && x.played_at == e.played_at)
        {
            entries.push(e.clone());
        }
    }
    entries.sort_by(|a, b| b.played_at.cmp(&a.played_at));
    entries.truncate(base.history.max_entries);
    HistorySnapshot {
        entries,
        max_entries: base.history.max_entries,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::library::LocalTrack;
    use crate::models::{MediaItem, ProviderId};

    fn payload(device: &str, synced_at: u64) -> SyncPayload {
        let mut p = SyncPayload::default();
        p.device_id = device.into();
        p.synced_at = synced_at;
        p
    }

    #[test]
    fn encode_decode_roundtrip() {
        let mut engine = SyncEngine::new();
        let p = engine.build_payload(
            "dev-1",
            LibrarySnapshot::default(),
            HistorySnapshot::default(),
            QueueSnapshot::default(),
            ThemeConfig::default(),
        );
        let json = SyncEngine::encode(&p).unwrap();
        let back = SyncEngine::decode(&json).unwrap();
        assert_eq!(back.device_id, "dev-1");
        assert_eq!(back.schema_version, 1);
    }

    #[test]
    fn decode_rejects_newer_schema() {
        let json = serde_json::json!({
            "schema_version": 99,
            "device_id": "x",
            "app_version": "1",
            "library": {"tracks": [], "playlists": [], "favorites": []},
            "history": {"entries": [], "max_entries": 500},
            "queue": {"entries": [], "current_index": null, "shuffle": false, "repeat": "off", "shuffle_order": []},
            "theme": {"music": {}, "youtube": {}},
            "synced_at": 0
        })
        .to_string();
        assert!(SyncEngine::decode(&json).is_err());
        assert!(SyncEngine::decode("not json").is_err());
    }

    #[test]
    fn merge_newest_wins_keeps_newer_library() {
        let engine = SyncEngine::new();
        let mut local = payload("a", 100);
        local.library.tracks.push(LocalTrack {
            id: "1".into(),
            title: "Local".into(),
            artist: "A".into(),
            album: None,
            duration_ms: None,
            year: None,
            track_no: None,
            uri: "/l/1".into(),
            artwork_uri: None,
            size_bytes: None,
            is_offline: true,
        });
        let mut remote = payload("b", 200);
        remote.library.tracks.push(LocalTrack {
            id: "2".into(),
            title: "Remote".into(),
            artist: "B".into(),
            album: None,
            duration_ms: None,
            year: None,
            track_no: None,
            uri: "/r/2".into(),
            artwork_uri: None,
            size_bytes: None,
            is_offline: false,
        });
        let (lib, _) = engine.merge(&local, &remote);
        assert_eq!(lib.tracks.len(), 1);
        assert_eq!(lib.tracks[0].id, "2", "newer remote wins");
    }

    #[test]
    fn merge_union_combines_favorites_and_playlists() {
        let mut engine = SyncEngine::new();
        engine.set_strategy(MergeStrategy::Union);
        let mut local = payload("a", 100);
        local.library.favorites.push("f1".into());
        let mut pl = crate::library::UserPlaylist::new("P", vec!["1".into()], 1);
        pl.id = "pl-1".into();
        local.library.playlists.push(pl);
        let mut remote = payload("b", 50);
        remote.library.favorites.push("f2".into());
        let mut pl2 = crate::library::UserPlaylist::new("P", vec!["2".into()], 2);
        pl2.id = "pl-1".into();
        remote.library.playlists.push(pl2);
        let (lib, _) = engine.merge(&local, &remote);
        assert_eq!(lib.favorites.len(), 2);
        assert_eq!(lib.playlists.len(), 1);
        assert_eq!(lib.playlists[0].items.len(), 2, "playlist items unioned");
    }

    #[test]
    fn merge_history_dedups_and_sorts() {
        let mut engine = SyncEngine::new();
        engine.set_strategy(MergeStrategy::Union);
        let mut local = payload("a", 10);
        let item = MediaItem::new("t1", ProviderId::Local, "T", "A");
        local.history.entries.push(crate::history::HistoryEntry {
            item: item.clone(),
            played_at: 100,
            listened_ms: 10,
            context: None,
        });
        let mut remote = payload("b", 20);
        remote.history.entries.push(crate::history::HistoryEntry {
            item: item.clone(),
            played_at: 100,
            listened_ms: 10,
            context: None,
        });
        remote.history.entries.push(crate::history::HistoryEntry {
            item: MediaItem::new("t2", ProviderId::YouTube, "V", "C"),
            played_at: 300,
            listened_ms: 5,
            context: None,
        });
        let (_, hist) = engine.merge(&local, &remote);
        assert_eq!(hist.entries.len(), 2, "duplicate entry merged");
        assert_eq!(hist.entries[0].item.id, "t2", "newest first");
    }

    #[test]
    fn status_lifecycle() {
        let mut engine = SyncEngine::new();
        assert_eq!(engine.status().state, SyncState::NeverSynced);
        engine.mark_syncing();
        assert_eq!(engine.status().state, SyncState::Syncing);
        engine.mark_synced();
        assert_eq!(engine.status().state, SyncState::Synced);
        assert_eq!(engine.status().pending_items, 0);
        engine.bump_pending(3);
        assert_eq!(engine.status().pending_items, 3);
        engine.mark_error("http 503");
        assert_eq!(engine.status().state, SyncState::Error);
        assert_eq!(engine.status().last_error.as_deref(), Some("http 503"));
    }

    #[test]
    fn provider_scope_and_import_preview() {
        let scope = SyncEngine::provider_scope(&[ProviderId::Spotify, ProviderId::YouTube]);
        assert_eq!(scope, vec!["spotify", "youtube"]);
        let pl = Playlist {
            id: "x".into(),
            provider: ProviderId::Spotify,
            title: "Liked".into(),
            description: None,
            artwork_url: None,
            editable: false,
            item_count: Some(42),
            extra: serde_json::Map::new(),
        };
        let (title, count) = SyncEngine::import_preview(&pl);
        assert_eq!(title, "Liked");
        assert_eq!(count, 42);
    }
}
