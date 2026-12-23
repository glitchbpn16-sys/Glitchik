//! Cache manager: size-capped key-value store for API responses, artwork and
//! partial downloads, with LRU eviction and user-triggered clearing.

use crate::error::{GlitchikError, Result};
use serde::{Deserialize, Serialize};
use std::collections::HashMap;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum CacheKind {
    /// JSON API responses (search results, catalog pages).
    Api,
    /// Artwork images.
    Artwork,
    /// Partially downloaded files (resume support).
    PartialDownload,
    /// SponsorBlock segment responses.
    SponsorBlock,
    /// Lyrics (LRC).
    Lyrics,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CacheEntryMeta {
    pub key: String,
    pub kind: CacheKind,
    pub size: u64,
    pub created_at: u64,
    pub last_used_at: u64,
    pub content_type: Option<String>,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
struct CacheMetaStore {
    entries: HashMap<String, CacheEntryMeta>,
    /// Absolute directory where blobs live (platform provided).
    dir: Option<String>,
}

#[derive(Debug, Clone)]
pub struct CacheManager {
    meta: CacheMetaStore,
    /// Maximum total bytes across all kinds.
    limit_bytes: u64,
    /// Logical size accounting (blobs are written by the platform layer).
    used_bytes: u64,
    clock_ms: u64,
}

impl Default for CacheManager {
    fn default() -> Self {
        Self::new(512 * 1024 * 1024)
    }
}

impl CacheManager {
    pub fn new(limit_bytes: u64) -> Self {
        Self {
            meta: CacheMetaStore::default(),
            limit_bytes: limit_bytes.max(1024 * 1024),
            used_bytes: 0,
            clock_ms: 0,
        }
    }

    pub fn with_dir(limit_bytes: u64, dir: impl Into<String>) -> Self {
        let mut mgr = Self::new(limit_bytes);
        mgr.meta.dir = Some(dir.into());
        mgr
    }

    /// Restore accounting from previously persisted metadata.
    pub fn from_meta(meta_json: &str, limit_bytes: u64) -> Self {
        let meta: CacheMetaStore = serde_json::from_str(meta_json).unwrap_or_default();
        let used = meta.entries.values().map(|e| e.size).sum();
        Self {
            meta,
            limit_bytes: limit_bytes.max(1024 * 1024),
            used_bytes: used,
            clock_ms: 0,
        }
    }

    pub fn meta_json(&self) -> String {
        serde_json::to_string(&self.meta).unwrap_or_else(|_| "{}".into())
    }

    pub fn dir(&self) -> Option<&str> {
        self.meta.dir.as_deref()
    }

    pub fn set_limit(&mut self, limit_bytes: u64) {
        self.limit_bytes = limit_bytes.max(1024 * 1024);
    }

    pub fn limit(&self) -> u64 {
        self.limit_bytes
    }

    pub fn used_bytes(&self) -> u64 {
        self.used_bytes
    }

    /// True when no cache entries remain.
    pub fn is_empty(&self) -> bool {
        self.meta.entries.is_empty()
    }

    fn tick(&mut self) -> u64 {
        self.clock_ms += 1;
        self.clock_ms
    }

    /// Register that `size` bytes for `key` were written by the platform layer.
    pub fn put(&mut self, key: &str, kind: CacheKind, size: u64, content_type: Option<String>) -> Result<Vec<String>> {
        let now = self.tick();
        if let Some(old) = self.meta.entries.get(key) {
            self.used_bytes = self.used_bytes.saturating_sub(old.size);
        }
        self.meta.entries.insert(
            key.to_string(),
            CacheEntryMeta {
                key: key.to_string(),
                kind,
                size,
                created_at: now,
                last_used_at: now,
                content_type,
            },
        );
        self.used_bytes = self.used_bytes.saturating_add(size);
        Ok(self.evict_if_needed())
    }

    /// Look up an entry and bump its LRU timestamp.
    pub fn touch(&mut self, key: &str) -> Option<CacheEntryMeta> {
        let now = self.tick();
        let meta = self.meta.entries.get_mut(key)?;
        meta.last_used_at = now;
        Some(meta.clone())
    }

    pub fn get(&self, key: &str) -> Option<&CacheEntryMeta> {
        self.meta.entries.get(key)
    }

    pub fn contains(&self, key: &str) -> bool {
        self.meta.entries.contains_key(key)
    }

    /// Remove one entry (platform layer deletes the blob).
    pub fn remove(&mut self, key: &str) -> Option<CacheEntryMeta> {
        let meta = self.meta.entries.remove(key)?;
        self.used_bytes = self.used_bytes.saturating_sub(meta.size);
        Some(meta)
    }

    /// Evict a specific kind (user: "clear artwork cache").
    pub fn clear_kind(&mut self, kind: CacheKind) -> Vec<CacheEntryMeta> {
        let mut removed = Vec::new();
        let keys: Vec<String> = self
            .meta
            .entries
            .iter()
            .filter(|(_, m)| m.kind == kind)
            .map(|(k, _)| k.clone())
            .collect();
        for k in keys {
            if let Some(m) = self.remove(&k) {
                removed.push(m);
            }
        }
        removed
    }

    /// Clear everything (user action; also drops partial downloads unless kept).
    pub fn clear_all(&mut self, include_partials: bool) -> Vec<CacheEntryMeta> {
        let mut removed = Vec::new();
        let keys: Vec<String> = self
            .meta
            .entries
            .iter()
            .filter(|(_, m)| include_partials || m.kind != CacheKind::PartialDownload)
            .map(|(k, _)| k.clone())
            .collect();
        for k in keys {
            if let Some(m) = self.remove(&k) {
                removed.push(m);
            }
        }
        removed
    }

    /// Evict least-recently-used entries until under the limit.
    /// Returns keys removed (platform layer must delete their blobs).
    fn evict_if_needed(&mut self) -> Vec<String> {
        let mut removed = Vec::new();
        while self.used_bytes > self.limit_bytes && !self.meta.entries.is_empty() {
            let lru_key = self
                .meta
                .entries
                .values()
                .min_by_key(|m| m.last_used_at)
                .map(|m| m.key.clone());
            match lru_key {
                Some(k) => {
                    if self.remove(&k).is_some() {
                        removed.push(k);
                    }
                }
                None => break,
            }
        }
        removed
    }

    /// Entries of one kind (for UI listing / stats).
    pub fn entries_of_kind(&self, kind: CacheKind) -> Vec<&CacheEntryMeta> {
        self.meta.entries.values().filter(|m| m.kind == kind).collect()
    }

    /// Per-kind byte usage.
    pub fn usage_by_kind(&self) -> HashMap<CacheKind, u64> {
        let mut map: HashMap<CacheKind, u64> = HashMap::new();
        for m in self.meta.entries.values() {
            *map.entry(m.kind).or_insert(0) += m.size;
        }
        map
    }

    /// Validate that a cache path is inside the configured cache dir (path
    /// traversal guard used by the platform layer).
    pub fn is_safe_path(&self, path: &str) -> bool {
        let dir = match &self.meta.dir {
            Some(d) => d,
            None => return !path.contains(".."),
        };
        let p = std::path::Path::new(path);
        let d = std::path::Path::new(dir);
        p.starts_with(d) && !path.contains("..")
    }

    pub fn entry_count(&self) -> usize {
        self.meta.entries.len()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn put_touch_and_lru_eviction() {
        // Limits are floored to 1 MiB, so drive the eviction past the floor.
        let mut cache = CacheManager::new(10);
        cache.put("a", CacheKind::Api, 600_000, None).unwrap();
        cache.put("b", CacheKind::Artwork, 600_000, None).unwrap(); // 1.2 MiB > limit -> evict LRU
        assert!(!cache.contains("a"), "older entry evicted");
        assert!(cache.contains("b"));
        assert!(cache.used_bytes() <= cache.limit());
    }

    #[test]
    fn touch_refreshes_recency() {
        // a + b = 1_000_000 stays under the 1 MiB floor.
        let mut cache = CacheManager::new(10);
        cache.put("a", CacheKind::Api, 600_000, None).unwrap();
        cache.put("b", CacheKind::Api, 400_000, None).unwrap();
        cache.touch("a").unwrap();
        // 1_448_576 > 1_048_576: evict LRU 'b' -> exactly at the limit, 'a' survives.
        cache.put("c", CacheKind::Api, 448_576, None).unwrap();
        assert!(cache.contains("a"), "touched entry survives");
        assert!(!cache.contains("b"));
    }

    #[test]
    fn clear_kind_only_removes_that_kind() {
        let mut cache = CacheManager::new(10_000);
        cache.put("api1", CacheKind::Api, 10, None).unwrap();
        cache.put("img1", CacheKind::Artwork, 10, None).unwrap();
        let removed = cache.clear_kind(CacheKind::Artwork);
        assert_eq!(removed.len(), 1);
        assert!(cache.contains("api1"));
        assert!(!cache.contains("img1"));
        assert_eq!(cache.used_bytes(), 10);
    }

    #[test]
    fn clear_all_can_keep_partial_downloads() {
        let mut cache = CacheManager::new(10_000);
        cache.put("api", CacheKind::Api, 10, None).unwrap();
        cache.put("part", CacheKind::PartialDownload, 10, None).unwrap();
        cache.clear_all(false);
        assert!(cache.contains("part"), "partial download kept by default");
        cache.clear_all(true);
        assert!(cache.is_empty() || cache.entry_count() == 0);
        assert_eq!(cache.used_bytes(), 0);
    }

    #[test]
    fn replace_updates_accounting() {
        let mut cache = CacheManager::new(10_000);
        cache.put("k", CacheKind::Api, 100, None).unwrap();
        cache.put("k", CacheKind::Api, 40, None).unwrap();
        assert_eq!(cache.used_bytes(), 40);
        assert_eq!(cache.entry_count(), 1);
    }

    #[test]
    fn meta_json_roundtrip_restores_usage() {
        let mut cache = CacheManager::with_dir(2_000_000, "/tmp/gcache");
        cache.put("a", CacheKind::Api, 50, Some("application/json".into())).unwrap();
        let json = cache.meta_json();
        let restored = CacheManager::from_meta(&json, 2_000_000);
        assert_eq!(restored.used_bytes(), 50);
        assert_eq!(restored.dir(), Some("/tmp/gcache"));
        assert_eq!(restored.limit(), 2_000_000);
    }

    #[test]
    fn usage_by_kind_aggregates() {
        let mut cache = CacheManager::new(10_000);
        cache.put("a", CacheKind::Api, 10, None).unwrap();
        cache.put("b", CacheKind::Api, 5, None).unwrap();
        cache.put("c", CacheKind::Artwork, 7, None).unwrap();
        let usage = cache.usage_by_kind();
        assert_eq!(usage.get(&CacheKind::Api), Some(&15));
        assert_eq!(usage.get(&CacheKind::Artwork), Some(&7));
    }

    #[test]
    fn path_traversal_is_rejected() {
        let cache = CacheManager::with_dir(1_000, "/data/cache");
        assert!(cache.is_safe_path("/data/cache/img.jpg"));
        assert!(!cache.is_safe_path("/data/cache/../../etc/passwd"));
        assert!(!cache.is_safe_path("/etc/passwd"));
        let no_dir = CacheManager::new(1_000);
        assert!(!no_dir.is_safe_path("../x"));
        assert!(no_dir.is_safe_path("x"));
    }

    #[test]
    fn limit_floor_prevents_zero_cache() {
        let mut cache = CacheManager::new(10);
        assert!(cache.limit() >= 1024 * 1024);
        cache.set_limit(0);
        assert!(cache.limit() >= 1024 * 1024);
    }
}
