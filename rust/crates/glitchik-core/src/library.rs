//! Library engine: local tracks, albums, playlists, favorites, search, sort,
//! and M3U export/import for playlists.

use crate::error::{GlitchikError, Result};
use crate::models::{MediaItem, Playlist, ProviderId};
use serde::{Deserialize, Serialize};

/// Local track record (metadata mirrored from the platform media store or
/// imported file scan).
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct LocalTrack {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album: Option<String>,
    pub duration_ms: Option<u64>,
    pub year: Option<u32>,
    pub track_no: Option<u32>,
    pub uri: String,
    pub artwork_uri: Option<String>,
    /// Byte size of the file, when known (Download Manager / file info).
    pub size_bytes: Option<u64>,
    /// Whether file is offline (exists locally) vs streamed.
    #[serde(default = "default_true")]
    pub is_offline: bool,
}

fn default_true() -> bool {
    true
}

impl LocalTrack {
    pub fn to_media_item(&self) -> MediaItem {
        MediaItem {
            id: self.id.clone(),
            provider: ProviderId::Local,
            title: self.title.clone(),
            artist: self.artist.clone(),
            album: self.album.clone(),
            duration_ms: self.duration_ms,
            artwork_url: self.artwork_uri.clone(),
            permalink: Some(self.uri.clone()),
            playable: true,
            extra: serde_json::Map::new(),
        }
    }

    pub fn from_media_item(item: &MediaItem) -> Self {
        Self {
            id: item.id.clone(),
            title: item.title.clone(),
            artist: item.artist.clone(),
            album: item.album.clone(),
            duration_ms: item.duration_ms,
            year: None,
            track_no: None,
            uri: item.permalink.clone().unwrap_or_default(),
            artwork_uri: item.artwork_url.clone(),
            size_bytes: item.extra.get("size_bytes").and_then(|v| v.as_u64()),
            is_offline: true,
        }
    }
}

/// User playlist (local storage).
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct UserPlaylist {
    pub id: String,
    pub title: String,
    /// Ordered item ids referencing library / queue entries.
    pub items: Vec<String>,
    pub created_at: u64,
    pub updated_at: u64,
}

impl UserPlaylist {
    pub fn new(title: impl Into<String>, items: Vec<String>, now: u64) -> Self {
        let title = title.into();
        Self {
            id: format!("pl-{}-{}", now, title.len()),
            title,
            items,
            created_at: now,
            updated_at: now,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum SortField {
    Title,
    Artist,
    Album,
    Duration,
    RecentlyAdded,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum SortOrder {
    Asc,
    Desc,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct LibrarySnapshot {
    pub tracks: Vec<LocalTrack>,
    #[serde(default)]
    pub playlists: Vec<UserPlaylist>,
    #[serde(default)]
    pub favorites: Vec<String>,
}

#[derive(Debug, Clone, Default)]
pub struct LibraryEngine {
    snapshot: LibrarySnapshot,
}

impl LibraryEngine {
    pub fn new() -> Self {
        Self::default()
    }

    pub fn from_snapshot(snapshot: LibrarySnapshot) -> Self {
        Self { snapshot }
    }

    pub fn snapshot(&self) -> &LibrarySnapshot {
        &self.snapshot
    }

    pub fn into_snapshot(self) -> LibrarySnapshot {
        self.snapshot
    }

    /// Replace tracks with a fresh scan result (platform layer supplies data).
    pub fn set_tracks(&mut self, tracks: Vec<LocalTrack>) {
        self.snapshot.tracks = tracks;
    }

    pub fn upsert_track(&mut self, track: LocalTrack) {
        match self.snapshot.tracks.iter_mut().find(|t| t.id == track.id) {
            Some(existing) => *existing = track,
            None => self.snapshot.tracks.push(track),
        }
    }

    pub fn remove_track(&mut self, id: &str) -> bool {
        let before = self.snapshot.tracks.len();
        self.snapshot.tracks.retain(|t| t.id != id);
        self.snapshot.favorites.retain(|f| f != id);
        for pl in self.snapshot.playlists.iter_mut() {
            pl.items.retain(|i| i != id);
        }
        before != self.snapshot.tracks.len()
    }

    pub fn track(&self, id: &str) -> Option<&LocalTrack> {
        self.snapshot.tracks.iter().find(|t| t.id == id)
    }

    pub fn len(&self) -> usize {
        self.snapshot.tracks.len()
    }

    pub fn is_empty(&self) -> bool {
        self.snapshot.tracks.is_empty()
    }

    /// Search across title / artist / album.
    pub fn search(&self, query: &str) -> Vec<&LocalTrack> {
        let q = query.trim().to_lowercase();
        if q.is_empty() {
            return Vec::new();
        }
        self.snapshot
            .tracks
            .iter()
            .filter(|t| {
                t.title.to_lowercase().contains(&q)
                    || t.artist.to_lowercase().contains(&q)
                    || t.album.as_deref().map(|a| a.to_lowercase().contains(&q)) == Some(true)
            })
            .collect()
    }

    /// Sorted view of the whole library (does not mutate stored order).
    pub fn sorted(&self, field: SortField, order: SortOrder) -> Vec<LocalTrack> {
        let mut list = self.snapshot.tracks.clone();
        list.sort_by(|a, b| {
            use SortField::*;
            let cmp = match field {
                Title => a.title.to_lowercase().cmp(&b.title.to_lowercase()),
                Artist => a.artist.to_lowercase().cmp(&b.artist.to_lowercase()),
                Album => a.album.clone().unwrap_or_default().to_lowercase().cmp(
                    &b.album.clone().unwrap_or_default().to_lowercase(),
                ),
                Duration => a.duration_ms.unwrap_or(0).cmp(&b.duration_ms.unwrap_or(0)),
                RecentlyAdded => a.id.cmp(&b.id),
            };
            match order {
                SortOrder::Asc => cmp,
                SortOrder::Desc => cmp.reverse(),
            }
        });
        list
    }

    /// Distinct albums derived from tracks.
    pub fn albums(&self) -> Vec<(String, Option<String>, Option<String>)> {
        let mut seen: Vec<(String, String, Option<String>)> = Vec::new();
        for t in &self.snapshot.tracks {
            if let Some(album) = t.album.clone() {
                let key = (album.clone(), t.artist.clone(), t.artwork_uri.clone());
                if !seen.iter().any(|s| s.0 == key.0 && s.1 == key.1) {
                    seen.push(key);
                }
            }
        }
        seen.sort_by(|a, b| a.0.to_lowercase().cmp(&b.0.to_lowercase()));
        seen
    }

    /// Tracks of one album.
    pub fn album_tracks(&self, album: &str) -> Vec<&LocalTrack> {
        self.snapshot
            .tracks
            .iter()
            .filter(|t| t.album.as_deref() == Some(album))
            .collect()
    }

    // ---- Favorites ----

    pub fn toggle_favorite(&mut self, id: &str) -> bool {
        if let Some(pos) = self.snapshot.favorites.iter().position(|f| f == id) {
            self.snapshot.favorites.remove(pos);
            false
        } else {
            self.snapshot.favorites.push(id.to_string());
            true
        }
    }

    pub fn is_favorite(&self, id: &str) -> bool {
        self.snapshot.favorites.contains(&id.to_string())
    }

    pub fn favorites(&self) -> Vec<LocalTrack> {
        self.snapshot
            .favorites
            .iter()
            .filter_map(|id| self.track(id).cloned())
            .collect()
    }

    // ---- Playlists ----

    pub fn create_playlist(&mut self, title: &str, items: Vec<String>) -> Result<UserPlaylist> {
        let title = title.trim();
        if title.is_empty() {
            return Err(GlitchikError::invalid_argument("playlist title is empty"));
        }
        if title.chars().count() > 60 {
            return Err(GlitchikError::invalid_argument("playlist title longer than 60 chars"));
        }
        let now = crate::queue::now_epoch_ms();
        let playlist = UserPlaylist::new(title, items, now);
        self.snapshot.playlists.push(playlist.clone());
        Ok(playlist)
    }

    pub fn delete_playlist(&mut self, id: &str) -> bool {
        let before = self.snapshot.playlists.len();
        self.snapshot.playlists.retain(|p| p.id != id);
        before != self.snapshot.playlists.len()
    }

    pub fn playlist(&self, id: &str) -> Option<&UserPlaylist> {
        self.snapshot.playlists.iter().find(|p| p.id == id)
    }

    pub fn playlists(&self) -> &[UserPlaylist] {
        &self.snapshot.playlists
    }

    pub fn add_to_playlist(&mut self, id: &str, item_ids: &[String]) -> Result<usize> {
        let playlist = self
            .snapshot
            .playlists
            .iter_mut()
            .find(|p| p.id == id)
            .ok_or_else(|| GlitchikError::not_found(format!("playlist {id}")))?;
        let mut added = 0;
        for item in item_ids {
            if !playlist.items.contains(item) {
                playlist.items.push(item.clone());
                added += 1;
            }
        }
        playlist.updated_at = crate::queue::now_epoch_ms();
        Ok(added)
    }

    pub fn remove_from_playlist(&mut self, id: &str, item_id: &str) -> bool {
        match self.snapshot.playlists.iter_mut().find(|p| p.id == id) {
            Some(p) => {
                let before = p.items.len();
                p.items.retain(|i| i != item_id);
                before != p.items.len()
            }
            None => false,
        }
    }

    /// Resolve playlist item ids to tracks (missing ids are skipped).
    pub fn resolve_playlist(&self, id: &str) -> Vec<LocalTrack> {
        self.playlist(id)
            .map(|p| {
                p.items
                    .iter()
                    .filter_map(|i| self.track(i).cloned())
                    .collect()
            })
            .unwrap_or_default()
    }

    /// Rename playlist.
    pub fn rename_playlist(&mut self, id: &str, title: &str) -> Result<()> {
        let title = title.trim();
        if title.is_empty() || title.chars().count() > 60 {
            return Err(GlitchikError::invalid_argument("invalid playlist title"));
        }
        let playlist = self
            .snapshot
            .playlists
            .iter_mut()
            .find(|p| p.id == id)
            .ok_or_else(|| GlitchikError::not_found(format!("playlist {id}")))?;
        playlist.title = title.to_string();
        playlist.updated_at = crate::queue::now_epoch_ms();
        Ok(())
    }

    // ---- M3U export / import ----

    /// Export a playlist as an M3U (extended M3U with titles) — standard
    /// interchange format understood by most players.
    pub fn export_m3u(&self, playlist_id: &str) -> Result<String> {
        let playlist = self
            .playlist(playlist_id)
            .ok_or_else(|| GlitchikError::not_found(format!("playlist {playlist_id}")))?;
        let mut out = String::from("#EXTM3U\n");
        for track in self.resolve_playlist(playlist_id) {
            let seconds = track.duration_ms.unwrap_or(0) / 1000;
            out.push_str(&format!("#EXTINF:{seconds},{} - {}\n", track.artist, track.title));
            out.push_str(&track.uri);
            out.push('\n');
        }
        let _ = playlist;
        Ok(out)
    }

    /// Import an M3U text: creates a playlist with tracks resolvable by URI.
    pub fn import_m3u(&mut self, title: &str, content: &str) -> Result<UserPlaylist> {
        let mut items = Vec::new();
        for line in content.lines() {
            let line = line.trim();
            if line.is_empty() || line.starts_with('#') {
                continue;
            }
            // Try to match an existing local track by uri or id.
            if let Some(t) = self
                .snapshot
                .tracks
                .iter()
                .find(|t| t.uri == line || t.id == line)
            {
                if !items.contains(&t.id) {
                    items.push(t.id.clone());
                }
            } else {
                // Register a placeholder track so the entry is not silently lost;
                // platform layer can resolve the uri later.
                let id = format!("import:{}", simple_hash(line));
                if !items.contains(&id) {
                    items.push(id.clone());
                }
                if self.track(&id).is_none() {
                    let name = line.rsplit('/').next().unwrap_or(line);
                    self.snapshot.tracks.push(LocalTrack {
                        id,
                        title: name.to_string(),
                        artist: "Unknown".into(),
                        album: None,
                        duration_ms: None,
                        year: None,
                        track_no: None,
                        uri: line.to_string(),
                        artwork_uri: None,
                        size_bytes: None,
                        is_offline: false,
                    });
                }
            }
        }
        self.create_playlist(title, items)
    }

    /// Total offline size in bytes (storage stats).
    pub fn offline_bytes(&self) -> u64 {
        self.snapshot
            .tracks
            .iter()
            .filter(|t| t.is_offline)
            .filter_map(|t| t.size_bytes)
            .sum()
    }

    /// Convert library track list to generic media items (for queueing).
    pub fn to_media_items(&self, tracks: &[LocalTrack]) -> Vec<MediaItem> {
        tracks.iter().map(|t| t.to_media_item()).collect()
    }

    /// Bridge to provider-facing Playlist model (used by provider facades).
    pub fn as_playlist(&self, id: &str) -> Option<Playlist> {
        self.playlist(id).map(|p| Playlist {
            id: p.id.clone(),
            provider: ProviderId::Local,
            title: p.title.clone(),
            description: None,
            artwork_url: None,
            editable: true,
            item_count: Some(p.items.len() as u32),
            extra: serde_json::Map::new(),
        })
    }
}

/// Small stable non-crypto hash for import placeholders.
fn simple_hash(s: &str) -> u64 {
    let mut h: u64 = 0xcbf2_9ce4_8422_2325;
    for b in s.as_bytes() {
        h ^= *b as u64;
        h = h.wrapping_mul(0x0000_0100_0000_01b3);
    }
    h
}

#[cfg(test)]
mod tests {
    use super::*;

    fn track(id: &str, title: &str, artist: &str, album: Option<&str>) -> LocalTrack {
        LocalTrack {
            id: id.into(),
            title: title.into(),
            artist: artist.into(),
            album: album.map(|a| a.into()),
            duration_ms: Some(180_000),
            year: None,
            track_no: None,
            uri: format!("/music/{id}.mp3"),
            artwork_uri: None,
            size_bytes: Some(1_000),
            is_offline: true,
        }
    }

    #[test]
    fn search_and_sort() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![
            track("1", "Zebra", "Artist B", Some("Album X")),
            track("2", "Apple", "Artist A", Some("Album Y")),
            track("3", "Mango", "Artist B", None),
        ]);
        assert_eq!(lib.search("artist b").len(), 2);
        let sorted = lib.sorted(SortField::Title, SortOrder::Asc);
        assert_eq!(sorted[0].title, "Apple");
        let sorted = lib.sorted(SortField::Title, SortOrder::Desc);
        assert_eq!(sorted[0].title, "Zebra");
    }

    #[test]
    fn favorites_toggle() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![track("1", "T", "A", None)]);
        assert!(lib.toggle_favorite("1"));
        assert!(lib.is_favorite("1"));
        assert!(!lib.toggle_favorite("1"));
        assert!(!lib.is_favorite("1"));
    }

    #[test]
    fn playlist_lifecycle() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![track("1", "T1", "A", None), track("2", "T2", "A", None)]);
        let pl = lib.create_playlist("Mix", vec!["1".into()]).unwrap();
        assert_eq!(lib.add_to_playlist(&pl.id, &["2".into(), "1".into()]).unwrap(), 1);
        assert_eq!(lib.resolve_playlist(&pl.id).len(), 2);
        assert!(lib.remove_from_playlist(&pl.id, "2"));
        assert_eq!(lib.resolve_playlist(&pl.id).len(), 1);
        lib.rename_playlist(&pl.id, "Renamed").unwrap();
        assert_eq!(lib.playlist(&pl.id).unwrap().title, "Renamed");
        assert!(lib.delete_playlist(&pl.id));
        assert!(!lib.delete_playlist(&pl.id));
    }

    #[test]
    fn empty_playlist_title_rejected() {
        let lib = LibraryEngine::new();
        let mut lib = lib;
        assert!(lib.create_playlist("   ", vec![]).is_err());
        assert!(lib.create_playlist(&"x".repeat(61), vec![]).is_err());
    }

    #[test]
    fn m3u_export_import_roundtrip() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![track("1", "Song One", "Art", Some("Al"))]);
        let pl = lib.create_playlist("Exportable", vec!["1".into()]).unwrap();
        let m3u = lib.export_m3u(&pl.id).unwrap();
        assert!(m3u.starts_with("#EXTM3U"));
        assert!(m3u.contains("#EXTINF:180,Art - Song One"));
        assert!(m3u.contains("/music/1.mp3"));

        let imported = lib.import_m3u("Imported", &m3u).unwrap();
        assert_eq!(lib.resolve_playlist(&imported.id).len(), 1);
        assert_eq!(lib.resolve_playlist(&imported.id)[0].id, "1");
    }

    #[test]
    fn import_keeps_unknown_uris_as_placeholders() {
        let mut lib = LibraryEngine::new();
        let imported = lib
            .import_m3u("Remote", "#EXTM3U\nhttps://example.com/stream.mp3\n")
            .unwrap();
        let resolved = lib.resolve_playlist(&imported.id);
        assert_eq!(resolved.len(), 1);
        assert!(!resolved[0].is_offline, "remote uri is not offline content");
    }

    #[test]
    fn albums_derived_deduplicated() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![
            track("1", "A1", "X", Some("Album")),
            track("2", "A2", "X", Some("Album")),
            track("3", "A3", "Y", Some("Other")),
            track("4", "A4", "Y", None),
        ]);
        let albums = lib.albums();
        assert_eq!(albums.len(), 2);
        assert_eq!(lib.album_tracks("Album").len(), 2);
    }

    #[test]
    fn remove_track_cleans_playlists_and_favorites() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![track("1", "T", "A", None)]);
        lib.toggle_favorite("1");
        let pl = lib.create_playlist("P", vec!["1".into()]).unwrap();
        assert!(lib.remove_track("1"));
        assert!(lib.favorites().is_empty());
        assert!(lib.resolve_playlist(&pl.id).is_empty());
    }

    #[test]
    fn offline_bytes_sums_known_sizes() {
        let mut lib = LibraryEngine::new();
        lib.set_tracks(vec![
            track("1", "A", "B", None),
            LocalTrack { size_bytes: Some(500), is_offline: false, ..track("2", "C", "D", None) },
        ]);
        assert_eq!(lib.offline_bytes(), 1_000);
    }

    #[test]
    fn media_item_bridge() {
        let lib = LibraryEngine::new();
        let t = track("1", "T", "A", Some("Al"));
        let item = t.to_media_item();
        assert_eq!(item.provider, ProviderId::Local);
        assert!(item.playable);
        let back = LocalTrack::from_media_item(&item);
        assert_eq!(back.title, "T");
    }
}
