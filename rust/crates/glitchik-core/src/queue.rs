//! Queue engine: ordered play queue with shuffle, repeat, and persistent state.

use crate::error::{GlitchikError, Result};
use crate::models::{MediaItem, ProviderId, QueueEntry, RepeatMode};
use serde::{Deserialize, Serialize};
use std::collections::HashSet;

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct QueueSnapshot {
    pub entries: Vec<QueueEntry>,
    pub current_index: Option<usize>,
    pub shuffle: bool,
    pub repeat: RepeatMode,
    /// History of original indices for un-shuffling (index -> original position).
    #[serde(default)]
    pub shuffle_order: Vec<usize>,
}

impl Default for QueueSnapshot {
    fn default() -> Self {
        Self {
            entries: Vec::new(),
            current_index: None,
            shuffle: false,
            repeat: RepeatMode::Off,
            shuffle_order: Vec::new(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize, Default)]
pub struct SleepTimer {
    /// Remaining milliseconds; None = timer inactive.
    pub remaining_ms: Option<u64>,
    pub pause_instead_of_stop: bool,
}

#[derive(Debug)]
pub struct QueueEngine {
    snapshot: QueueSnapshot,
    /// Position of last track that finished, for history dedup.
    last_finished_id: Option<String>,
}

impl Default for QueueEngine {
    fn default() -> Self {
        Self::new()
    }
}

impl QueueEngine {
    pub fn new() -> Self {
        Self {
            snapshot: QueueSnapshot::default(),
            last_finished_id: None,
        }
    }

    pub fn from_snapshot(snapshot: QueueSnapshot) -> Self {
        let mut engine = Self::new();
        engine.snapshot = snapshot;
        // Validate index bounds after restore.
        if let Some(idx) = engine.snapshot.current_index {
            if idx >= engine.snapshot.entries.len() {
                engine.snapshot.current_index = None;
            }
        }
        engine
    }

    pub fn snapshot(&self) -> &QueueSnapshot {
        &self.snapshot
    }

    pub fn into_snapshot(self) -> QueueSnapshot {
        self.snapshot
    }

    pub fn is_empty(&self) -> bool {
        self.snapshot.entries.is_empty()
    }

    pub fn len(&self) -> usize {
        self.snapshot.entries.len()
    }

    pub fn current_index(&self) -> Option<usize> {
        self.snapshot.current_index
    }

    pub fn current(&self) -> Option<&QueueEntry> {
        self.snapshot.current_index.and_then(|i| self.snapshot.entries.get(i))
    }

    pub fn current_item(&self) -> Option<&MediaItem> {
        self.current().map(|e| &e.item)
    }

    /// Replace the whole queue starting playback at `start_index`.
    pub fn set_queue(&mut self, items: Vec<MediaItem>, start_index: usize) -> Result<Option<usize>> {
        if items.is_empty() {
            self.clear();
            return Ok(None);
        }
        if start_index >= items.len() {
            return Err(GlitchikError::invalid_argument(format!(
                "start index {start_index} out of range (len {})",
                items.len()
            )));
        }
        let now = now_epoch_ms();
        self.snapshot.entries = items.into_iter().map(|item| QueueEntry { item, added_at: now }).collect();
        if self.snapshot.shuffle {
            self.rebuild_shuffle_order();
            // Keep current selection consistent with the shuffle order.
            self.snapshot.current_index = self
                .snapshot
                .shuffle_order
                .iter()
                .position(|&orig| orig == start_index);
        } else {
            self.snapshot.current_index = Some(start_index);
        }
        self.last_finished_id = None;
        Ok(self.snapshot.current_index)
    }

    /// Append items to the end of the queue.
    pub fn append(&mut self, items: Vec<MediaItem>) -> usize {
        let now = now_epoch_ms();
        let added = items.len();
        for item in items {
            self.snapshot.entries.push(QueueEntry { item, added_at: now });
            if self.snapshot.shuffle {
                self.snapshot.shuffle_order.push(self.snapshot.entries.len() - 1);
            }
        }
        if self.snapshot.current_index.is_none() && self.snapshot.entries.is_empty() == false {
            // First track becomes current when queue was empty.
            if self.snapshot.entries.len() == added {
                self.snapshot.current_index = Some(0);
            }
        }
        added
    }

    pub fn clear(&mut self) {
        self.snapshot = QueueSnapshot::default();
        self.last_finished_id = None;
    }

    pub fn remove_at(&mut self, index: usize) -> Result<()> {
        if index >= self.snapshot.entries.len() {
            return Err(GlitchikError::invalid_argument("remove index out of range"));
        }
        self.snapshot.entries.remove(index);
        if self.snapshot.shuffle {
            self.snapshot.shuffle_order.retain(|&i| i != index);
            // Re-map indices greater than removed one.
            for slot in self.snapshot.shuffle_order.iter_mut() {
                if *slot > index {
                    *slot -= 1;
                }
            }
        }
        match self.snapshot.current_index {
            Some(cur) if cur == index => {
                // Stay on the track that shifted into this slot, or become None.
                if self.snapshot.entries.is_empty() {
                    self.snapshot.current_index = None;
                }
            }
            Some(cur) if cur > index => self.snapshot.current_index = Some(cur - 1),
            _ => {}
        }
        Ok(())
    }

    /// Move an entry from `from` to `to` (reorder UI drag & drop).
    pub fn move_entry(&mut self, from: usize, to: usize) -> Result<()> {
        let len = self.snapshot.entries.len();
        if from >= len || to >= len {
            return Err(GlitchikError::invalid_argument("move index out of range"));
        }
        if from == to {
            return Ok(());
        }
        let entry = self.snapshot.entries.remove(from);
        self.snapshot.entries.insert(to, entry);
        // Shuffle order maps positions -> original indices; simplest correct
        // approach after a manual reorder is to regenerate it while keeping the
        // current item selected.
        if self.snapshot.shuffle {
            let current_item_id = self.current_item().map(|i| i.id.clone());
            self.rebuild_shuffle_order();
            if let Some(id) = current_item_id {
                self.snapshot.current_index = self
                    .snapshot
                    .entries
                    .iter()
                    .position(|e| e.item.id == id);
            }
        } else {
            let cur = self.snapshot.current_index.unwrap_or(0);
            if cur == from {
                self.snapshot.current_index = Some(to);
            } else if from < cur && to >= cur {
                self.snapshot.current_index = Some(cur - 1);
            } else if from > cur && to <= cur {
                self.snapshot.current_index = Some(cur + 1);
            }
        }
        Ok(())
    }

    /// Jump to a specific queue index and make it current.
    pub fn play_at(&mut self, index: usize) -> Result<&QueueEntry> {
        if index >= self.snapshot.entries.len() {
            return Err(GlitchikError::invalid_argument("play index out of range"));
        }
        self.snapshot.current_index = Some(index);
        Ok(&self.snapshot.entries[index])
    }

    /// Current track reported as finished: push to history logic and advance.
    /// Returns the item that should start playing next (None = stop).
    pub fn advance_after_finish(&mut self) -> Option<MediaItem> {
        let cur = self.snapshot.current_index?;
        self.last_finished_id = Some(self.snapshot.entries[cur].item.id.clone());
        self.next_after_finish()
    }

    /// Compute the next track without marking anything finished.
    fn next_after_finish(&mut self) -> Option<MediaItem> {
        let len = self.snapshot.entries.len();
        if len == 0 {
            return None;
        }
        let cur = self.snapshot.current_index.unwrap_or(0);
        match self.snapshot.repeat {
            RepeatMode::One => self.snapshot.entries.get(cur).map(|e| e.item.clone()),
            RepeatMode::All => {
                let next = (cur + 1) % len;
                self.snapshot.current_index = Some(next);
                self.snapshot.entries.get(next).map(|e| e.item.clone())
            }
            RepeatMode::Off => {
                let next = cur + 1;
                if next < len {
                    self.snapshot.current_index = Some(next);
                    self.snapshot.entries.get(next).map(|e| e.item.clone())
                } else {
                    self.snapshot.current_index = Some(len - 1);
                    None
                }
            }
        }
    }

    /// Next button.
    pub fn next(&mut self) -> Option<MediaItem> {
        if self.snapshot.entries.is_empty() {
            return None;
        }
        // Explicit skip honors wrap-around even in Off mode (user intent).
        let len = self.snapshot.entries.len();
        let cur = self.snapshot.current_index.unwrap_or(0);
        let next = if self.snapshot.repeat == RepeatMode::One {
            cur
        } else if cur + 1 < len {
            cur + 1
        } else {
            0
        };
        self.snapshot.current_index = Some(next);
        self.snapshot.entries.get(next).map(|e| e.item.clone())
    }

    /// Previous button: restart current track if >3s played, else go back.
    pub fn previous(&mut self, position_ms: u64) -> Option<MediaItem> {
        if self.snapshot.entries.is_empty() {
            return None;
        }
        const RESTART_THRESHOLD_MS: u64 = 3_000;
        let cur = self.snapshot.current_index.unwrap_or(0);
        let target = if position_ms > RESTART_THRESHOLD_MS || cur == 0 {
            cur
        } else {
            cur - 1
        };
        self.snapshot.current_index = Some(target);
        self.snapshot.entries.get(target).map(|e| e.item.clone())
    }

    pub fn set_shuffle(&mut self, enabled: bool) {
        if self.snapshot.shuffle == enabled {
            return;
        }
        self.snapshot.shuffle = enabled;
        if enabled {
            self.rebuild_shuffle_order();
        } else {
            // Restore natural order and keep the same current track.
            let current_id = self.current_item().map(|i| i.id.clone());
            self.snapshot.shuffle_order.clear();
            if let Some(id) = current_id {
                self.snapshot.current_index = self.snapshot.entries.iter().position(|e| e.item.id == id);
            }
        }
    }

    pub fn shuffle(&self) -> bool {
        self.snapshot.shuffle
    }

    pub fn set_repeat(&mut self, mode: RepeatMode) {
        self.snapshot.repeat = mode;
    }

    pub fn repeat(&self) -> RepeatMode {
        self.snapshot.repeat
    }

    /// Deterministic Fisher–Yates shuffle of the index order.
    fn rebuild_shuffle_order(&mut self) {
        let len = self.snapshot.entries.len();
        let current_orig = self
            .snapshot
            .current_index
            .map(|i| self.position_to_original(i))
            .unwrap_or(0);
        let mut order: Vec<usize> = (0..len).collect();
        if len > 1 {
            // Simple LCG so behaviour is reproducible in tests without rand crate.
            let mut state: u64 = 0x9E37_79B9_7F4A_7C15 ^ (len as u64).wrapping_mul(0xBF58_476D_1CE4_E5B9);
            for i in (1..len).rev() {
                state = state
                    .wrapping_mul(6364136223846793005)
                    .wrapping_add(1442695040888963407);
                let j = (state >> 33) as usize % (i + 1);
                order.swap(i, j);
            }
        }
        self.snapshot.shuffle_order = order;
        self.snapshot.current_index = self.snapshot.shuffle_order.iter().position(|&o| o == current_orig);
    }

    /// Map a queue position to the original (un-shuffled) entry index.
    pub fn position_to_original(&self, position: usize) -> usize {
        if self.snapshot.shuffle && !self.snapshot.shuffle_order.is_empty() {
            self.snapshot.shuffle_order.get(position).copied().unwrap_or(position)
        } else {
            position
        }
    }

    /// Progress helper for history: id of the last finished track.
    pub fn last_finished_id(&self) -> Option<&str> {
        self.last_finished_id.as_deref()
    }

    /// Filter queue entries produced by a given provider (e.g. clear all YouTube items).
    pub fn remove_provider(&mut self, provider: ProviderId) -> usize {
        let current_id = self.current_item().map(|i| i.id.clone());
        let before = self.snapshot.entries.len();
        self.snapshot.entries.retain(|e| e.item.provider != provider);
        let removed = before - self.snapshot.entries.len();
        if removed > 0 {
            if self.snapshot.shuffle {
                self.snapshot.shuffle_order.clear();
                let len = self.snapshot.entries.len();
                self.snapshot.shuffle_order = (0..len).collect();
            }
            self.snapshot.current_index = current_id
                .and_then(|id| self.snapshot.entries.iter().position(|e| e.item.id == id));
        }
        removed
    }

    /// Unique ids currently queued (used by cache pinning).
    pub fn queued_ids(&self) -> HashSet<String> {
        self.snapshot.entries.iter().map(|e| e.item.id.clone()).collect()
    }
}

pub fn now_epoch_ms() -> u64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn items(n: usize) -> Vec<MediaItem> {
        (0..n)
            .map(|i| MediaItem::new(format!("local:{i}"), ProviderId::Local, format!("T{i}"), "A"))
            .collect()
    }

    #[test]
    fn set_queue_and_navigate() {
        let mut q = QueueEngine::new();
        q.set_queue(items(3), 1).unwrap();
        assert_eq!(q.current_item().unwrap().id, "local:1");
        assert_eq!(q.next().unwrap().id, "local:2");
        assert_eq!(q.next().unwrap().id, "local:0"); // wraps at end
        assert_eq!(q.previous(0).unwrap().id, "local:0"); // previous from index 0 wraps
    }

    #[test]
    fn previous_restarts_when_over_threshold() {
        let mut q = QueueEngine::new();
        q.set_queue(items(3), 2).unwrap();
        assert_eq!(q.previous(5_000).unwrap().id, "local:2");
        assert_eq!(q.previous(1_000).unwrap().id, "local:1");
    }

    #[test]
    fn advance_after_finish_respects_repeat_modes() {
        let mut q = QueueEngine::new();
        q.set_queue(items(2), 0).unwrap();
        q.set_repeat(RepeatMode::Off);
        assert_eq!(q.advance_after_finish().unwrap().id, "local:1");
        assert_eq!(q.advance_after_finish(), None, "queue exhausted in Off mode");

        let mut q = QueueEngine::new();
        q.set_queue(items(2), 1).unwrap();
        q.set_repeat(RepeatMode::All);
        assert_eq!(q.advance_after_finish().unwrap().id, "local:0");

        let mut q = QueueEngine::new();
        q.set_queue(items(2), 0).unwrap();
        q.set_repeat(RepeatMode::One);
        assert_eq!(q.advance_after_finish().unwrap().id, "local:0");
    }

    #[test]
    fn shuffle_keeps_current_track_selected() {
        let mut q = QueueEngine::new();
        q.set_queue(items(10), 4).unwrap();
        q.set_shuffle(true);
        assert_eq!(q.current_item().unwrap().id, "local:4");
        assert_ne!(q.snapshot().shuffle_order, (0..10).collect::<Vec<_>>(), "order should be permuted");
        q.set_shuffle(false);
        assert_eq!(q.current_item().unwrap().id, "local:4");
        assert!(q.snapshot().shuffle_order.is_empty());
    }

    #[test]
    fn remove_entry_fixes_current_index() {
        let mut q = QueueEngine::new();
        q.set_queue(items(3), 2).unwrap();
        q.remove_at(0).unwrap();
        assert_eq!(q.current_item().unwrap().id, "local:1");
        assert_eq!(q.len(), 2);
    }

    #[test]
    fn move_entry_keeps_current_selection() {
        let mut q = QueueEngine::new();
        q.set_queue(items(4), 1).unwrap();
        q.move_entry(1, 3).unwrap();
        assert_eq!(q.current_item().unwrap().id, "local:1");
        q.move_entry(3, 0).unwrap();
        assert_eq!(q.current_item().unwrap().id, "local:1");
    }

    #[test]
    fn invalid_start_index_is_rejected() {
        let mut q = QueueEngine::new();
        assert!(q.set_queue(items(2), 5).is_err());
    }

    #[test]
    fn snapshot_roundtrip_restores_state() {
        let mut q = QueueEngine::new();
        q.set_queue(items(3), 1).unwrap();
        q.set_shuffle(true);
        q.set_repeat(RepeatMode::All);
        let json = serde_json::to_string(&q.snapshot()).unwrap();
        let restored: QueueSnapshot = serde_json::from_str(&json).unwrap();
        let mut q2 = QueueEngine::from_snapshot(restored);
        assert_eq!(q2.current_item().unwrap().id, "local:1");
        assert!(q2.shuffle());
        assert_eq!(q2.repeat(), RepeatMode::All);
    }

    #[test]
    fn restore_with_out_of_bounds_index_is_clamped() {
        let restored = QueueSnapshot {
            entries: items(2)
                .into_iter()
                .map(|item| QueueEntry { item, added_at: 0 })
                .collect(),
            current_index: Some(9),
            ..Default::default()
        };
        let q = QueueEngine::from_snapshot(restored);
        assert_eq!(q.current_index(), None);
    }

    #[test]
    fn remove_provider_clears_only_matching_items() {
        let mut q = QueueEngine::new();
        let mut list = items(2);
        list.push(MediaItem::new("yt:x", ProviderId::YouTube, "V", "C"));
        list.push(MediaItem::new("sc:1", ProviderId::SoundCloud, "S", "U"));
        q.set_queue(list, 3).unwrap();
        let removed = q.remove_provider(ProviderId::YouTube);
        assert_eq!(removed, 1);
        assert_eq!(q.len(), 3);
        assert_eq!(q.current_item().unwrap().id, "sc:1");
    }

    #[test]
    fn queued_ids_returns_unique_set() {
        let mut q = QueueEngine::new();
        q.set_queue(items(3), 0).unwrap();
        let ids = q.queued_ids();
        assert_eq!(ids.len(), 3);
        assert!(ids.contains("local:2"));
    }
}
