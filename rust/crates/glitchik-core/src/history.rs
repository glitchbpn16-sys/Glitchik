//! History engine: listening / watch history with dedup and capped storage.

use crate::models::{MediaItem, ProviderId};
use crate::queue::now_epoch_ms;
use serde::{Deserialize, Serialize};

const DEFAULT_MAX_ENTRIES: usize = 500;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct HistoryEntry {
    pub item: MediaItem,
    pub played_at: u64,
    /// Milliseconds actually listened / watched before leaving the entry.
    #[serde(default)]
    pub listened_ms: u64,
    /// Provider-specific context (playlist id, search query, watch position...).
    #[serde(default)]
    pub context: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HistorySnapshot {
    pub entries: Vec<HistoryEntry>,
    #[serde(default = "default_max")]
    pub max_entries: usize,
}

fn default_max() -> usize {
    DEFAULT_MAX_ENTRIES
}

impl Default for HistorySnapshot {
    fn default() -> Self {
        Self {
            entries: Vec::new(),
            max_entries: DEFAULT_MAX_ENTRIES,
        }
    }
}

#[derive(Debug, Clone)]
pub struct HistoryEngine {
    snapshot: HistorySnapshot,
    /// Entries inside this window are treated as duplicates.
    dedup_window_ms: u64,
}

impl Default for HistoryEngine {
    fn default() -> Self {
        Self::new()
    }
}

impl HistoryEngine {
    pub fn new() -> Self {
        Self {
            snapshot: HistorySnapshot::default(),
            dedup_window_ms: 5_000,
        }
    }

    pub fn with_capacity(max_entries: usize) -> Self {
        let mut engine = Self::new();
        engine.snapshot.max_entries = max_entries.max(10);
        engine
    }

    pub fn from_snapshot(snapshot: HistorySnapshot) -> Self {
        let mut engine = Self::new();
        engine.snapshot = snapshot;
        engine
    }

    pub fn snapshot(&self) -> &HistorySnapshot {
        &self.snapshot
    }

    pub fn into_snapshot(self) -> HistorySnapshot {
        self.snapshot
    }

    /// Record a playback. Repeated records of the same item inside the dedup
    /// window only refresh the timestamp instead of creating a new entry.
    pub fn record(&mut self, item: MediaItem, listened_ms: u64, context: Option<String>) -> usize {
        let now = now_epoch_ms();
        if let Some(existing) = self
            .snapshot
            .entries
            .iter_mut()
            .find(|e| e.item.id == item.id && now.saturating_sub(e.played_at) <= self.dedup_window_ms)
        {
            existing.played_at = now;
            existing.listened_ms = existing.listened_ms.max(listened_ms);
            return self.snapshot.entries.len();
        }
        self.snapshot.entries.insert(
            0,
            HistoryEntry {
                item,
                played_at: now,
                listened_ms,
                context,
            },
        );
        self.snapshot.entries.truncate(self.snapshot.max_entries);
        self.snapshot.entries.len()
    }

    /// Most recent entries first, optionally limited.
    pub fn recent(&self, limit: usize) -> Vec<HistoryEntry> {
        self.snapshot.entries.iter().take(limit).cloned().collect()
    }

    /// Entries of a single provider.
    pub fn by_provider(&self, provider: ProviderId) -> Vec<HistoryEntry> {
        self.snapshot
            .entries
            .iter()
            .filter(|e| e.item.provider == provider)
            .cloned()
            .collect()
    }

    /// Remove a single entry by item id (clear one history row).
    pub fn remove(&mut self, item_id: &str) -> bool {
        let before = self.snapshot.entries.len();
        self.snapshot.entries.retain(|e| e.item.id != item_id);
        before != self.snapshot.entries.len()
    }

    /// Clear whole history (user action).
    pub fn clear(&mut self) {
        self.snapshot.entries.clear();
    }

    pub fn len(&self) -> usize {
        self.snapshot.entries.len()
    }

    pub fn is_empty(&self) -> bool {
        self.snapshot.entries.is_empty()
    }

    /// Search history by title/artist substring (library-wide search support).
    pub fn search(&self, query: &str) -> Vec<HistoryEntry> {
        let q = query.trim().to_lowercase();
        if q.is_empty() {
            return Vec::new();
        }
        self.snapshot
            .entries
            .iter()
            .filter(|e| {
                e.item.title.to_lowercase().contains(&q)
                    || e.item.artist.to_lowercase().contains(&q)
                    || e.item.album.as_deref().map(|a| a.to_lowercase().contains(&q)) == Some(true)
            })
            .cloned()
            .collect()
    }

    /// Total distinct items ever played.
    pub fn unique_count(&self) -> usize {
        self.snapshot
            .entries
            .iter()
            .map(|e| e.item.id.as_str())
            .collect::<std::collections::HashSet<_>>()
            .len()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn item(id: &str) -> MediaItem {
        MediaItem::new(id, ProviderId::Local, format!("Title {id}"), "Artist")
    }

    #[test]
    fn record_and_recent_order() {
        let mut h = HistoryEngine::new();
        h.record(item("a"), 1_000, None);
        h.record(item("b"), 2_000, None);
        let recent = h.recent(10);
        assert_eq!(recent.len(), 2);
        assert_eq!(recent[0].item.id, "b", "newest first");
    }

    #[test]
    fn dedup_within_window_refreshes_timestamp() {
        let mut h = HistoryEngine::new();
        h.record(item("a"), 500, None);
        h.record(item("a"), 900, None);
        assert_eq!(h.len(), 1, "same item inside dedup window must merge");
        assert_eq!(h.recent(1)[0].listened_ms, 900, "max listened wins");
    }

    #[test]
    fn capacity_is_enforced() {
        let mut h = HistoryEngine::with_capacity(50);
        for i in 0..60 {
            h.record(item(&format!("id{i}")), 10, None);
        }
        assert_eq!(h.len(), 50);
        assert_eq!(h.recent(1)[0].item.id, "id59", "newest kept");
    }

    #[test]
    fn remove_and_clear() {
        let mut h = HistoryEngine::new();
        h.record(item("a"), 1, None);
        h.record(item("b"), 1, None);
        assert!(h.remove("a"));
        assert!(!h.remove("a"));
        assert_eq!(h.len(), 1);
        h.clear();
        assert!(h.is_empty());
    }

    #[test]
    fn search_filters_by_title_and_artist() {
        let mut h = HistoryEngine::new();
        h.record(MediaItem::new("1", ProviderId::Local, "Midnight city", "M83"), 0, None);
        h.record(MediaItem::new("2", ProviderId::YouTube, "Daylight", "Coldplay"), 0, None);
        assert_eq!(h.search("midnight").len(), 1);
        assert_eq!(h.search("M83").len(), 1);
        assert_eq!(h.search("  ").len(), 0);
    }

    #[test]
    fn snapshot_roundtrip() {
        let mut h = HistoryEngine::with_capacity(100);
        h.record(item("a"), 3, Some("playlist".into()));
        let json = serde_json::to_string(h.snapshot()).unwrap();
        let restored: HistorySnapshot = serde_json::from_str(&json).unwrap();
        let h2 = HistoryEngine::from_snapshot(restored);
        assert_eq!(h2.len(), 1);
        assert_eq!(h2.recent(1)[0].context.as_deref(), Some("playlist"));
        assert_eq!(h2.snapshot.max_entries, 100);
    }
}
