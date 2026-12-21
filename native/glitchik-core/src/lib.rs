//! Platform-independent domain rules for Glitchik.
//! Android framework access stays at the JNI boundary.

pub mod catalog;

use serde::{Deserialize, Serialize};
use std::collections::HashSet;

pub const MAX_HISTORY_ENTRIES: usize = 500;
pub const DEFAULT_HISTORY_LIMIT: usize = 200;
pub const HISTORY_DUPLICATE_WINDOW_MS: i64 = 5_000;

fn default_title() -> String { "Аудиофайл".to_owned() }
fn default_artist() -> String { "Локальный файл".to_owned() }
fn default_playlist_title() -> String { "Без названия".to_owned() }
fn default_playlist_artist() -> String { "Неизвестный исполнитель".to_owned() }

#[derive(Clone, Copy, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Provider {
    #[default]
    Local,
    Spotify,
    Youtube,
    Soundcloud,
}

#[derive(Clone, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Track {
    #[serde(default)]
    pub id: String,
    #[serde(default)]
    pub uri: String,
    #[serde(default = "default_title")]
    pub title: String,
    #[serde(default = "default_artist")]
    pub artist: String,
    #[serde(default)]
    pub album: Option<String>,
    #[serde(default)]
    pub artwork_uri: Option<String>,
    #[serde(default)]
    pub duration_ms: Option<u64>,
    #[serde(default)]
    pub provider: Provider,
    #[serde(default)]
    pub permalink_url: Option<String>,
}

impl Track {
    pub fn has_local_uri(&self) -> bool { is_local_uri(&self.uri) }
}

#[derive(Clone, Debug, Eq, PartialEq, Serialize, Deserialize)]
pub struct PlayedTrack {
    pub uri: String,
    #[serde(default = "default_title")]
    pub title: String,
    #[serde(default = "default_artist")]
    pub artist: String,
    #[serde(default)]
    pub album: Option<String>,
    #[serde(default, rename = "artwork")]
    pub artwork_uri: Option<String>,
    #[serde(rename = "played_at")]
    pub played_at: i64,
}

#[derive(Clone, Debug, Default, Eq, PartialEq)]
pub struct ListeningHistory {
    entries: Vec<PlayedTrack>,
}

impl ListeningHistory {
    pub fn from_json_or_empty(raw: &str) -> Self {
        Self::from_entries(serde_json::from_str::<Vec<PlayedTrack>>(raw).unwrap_or_default())
    }

    pub fn from_entries(entries: Vec<PlayedTrack>) -> Self {
        let mut history = Self { entries };
        history.normalize();
        history
    }

    pub fn to_json(&self) -> String {
        serde_json::to_string(&self.entries).unwrap_or_else(|_| "[]".to_owned())
    }

    pub fn recent(&self, limit: usize) -> Vec<PlayedTrack> {
        self.entries.iter()
            .take(limit.clamp(1, MAX_HISTORY_ENTRIES))
            .cloned()
            .collect()
    }

    /// Suppresses duplicate callbacks for the same URI inside five seconds.
    pub fn record(&mut self, track: PlayedTrack) -> bool {
        if track.uri.trim().is_empty() { return false; }
        if let Some(newest) = self.entries.first() {
            if newest.uri == track.uri
                && track.played_at >= newest.played_at
                && track.played_at - newest.played_at < HISTORY_DUPLICATE_WINDOW_MS
            {
                return false;
            }
        }
        self.entries.retain(|entry| {
            !(entry.uri == track.uri && entry.played_at == track.played_at)
        });
        self.entries.push(track);
        self.normalize();
        true
    }

    pub fn clear(&mut self) { self.entries.clear(); }

    fn normalize(&mut self) {
        self.entries.retain(|entry| !entry.uri.trim().is_empty());
        self.entries.sort_by_key(|entry| std::cmp::Reverse(entry.played_at));
        let mut seen = HashSet::new();
        self.entries.retain(|entry| seen.insert((entry.uri.clone(), entry.played_at)));
        self.entries.truncate(MAX_HISTORY_ENTRIES);
    }
}

#[derive(Clone, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PlaylistTrack {
    #[serde(default)]
    pub uri: String,
    #[serde(default = "default_playlist_title")]
    pub title: String,
    #[serde(default = "default_playlist_artist")]
    pub artist: String,
    #[serde(default)]
    pub album: Option<String>,
    #[serde(default)]
    pub artwork_uri: Option<String>,
}

#[derive(Clone, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct StoredPlaylist {
    #[serde(default)]
    pub id: String,
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub tracks: Vec<PlaylistTrack>,
}

#[derive(Clone, Debug, Default, Eq, PartialEq)]
pub struct PlaylistLibrary {
    playlists: Vec<StoredPlaylist>,
}

impl PlaylistLibrary {
    pub fn from_json_or_empty(raw: &str) -> Self {
        let mut library = Self {
            playlists: serde_json::from_str::<Vec<StoredPlaylist>>(raw).unwrap_or_default(),
        };
        library.normalize();
        library
    }

    pub fn all(&self) -> &[StoredPlaylist] { &self.playlists }

    pub fn to_json(&self) -> String {
        serde_json::to_string(&self.playlists).unwrap_or_else(|_| "[]".to_owned())
    }

    pub fn create(&mut self, id: String, name: String, tracks: Vec<PlaylistTrack>)
        -> Result<(), &'static str>
    {
        let id = id.trim();
        let name = name.trim();
        if id.is_empty() { return Err("Playlist ID cannot be empty."); }
        if name.is_empty() { return Err("Playlist name cannot be empty."); }
        if self.playlists.iter().any(|item| item.id == id) {
            return Err("Playlist ID already exists.");
        }
        self.playlists.push(StoredPlaylist {
            id: id.to_owned(),
            name: name.to_owned(),
            tracks: unique_tracks(tracks),
        });
        Ok(())
    }

    pub fn append_queue(&mut self, playlist_id: &str,
        tracks: impl IntoIterator<Item = PlaylistTrack>) -> Result<usize, &'static str>
    {
        let playlist = self.playlists.iter_mut()
            .find(|item| item.id == playlist_id)
            .ok_or("Playlist was not found.")?;
        let mut known: HashSet<String> = playlist.tracks.iter()
            .map(|track| track.uri.clone()).collect();
        let mut added = 0;
        for mut track in tracks {
            let uri = track.uri.trim();
            if uri.is_empty() || !known.insert(uri.to_owned()) { continue; }
            track.uri = uri.to_owned();
            playlist.tracks.push(track);
            added += 1;
        }
        Ok(added)
    }

    pub fn remove(&mut self, playlist_id: &str) -> bool {
        let old_len = self.playlists.len();
        self.playlists.retain(|item| item.id != playlist_id);
        self.playlists.len() != old_len
    }

    fn normalize(&mut self) {
        let mut seen_ids = HashSet::new();
        self.playlists.retain_mut(|playlist| {
            playlist.id = playlist.id.trim().to_owned();
            playlist.name = playlist.name.trim().to_owned();
            !playlist.id.is_empty() && !playlist.name.is_empty()
                && seen_ids.insert(playlist.id.clone())
        });
        for playlist in &mut self.playlists {
            playlist.tracks = unique_tracks(std::mem::take(&mut playlist.tracks));
        }
    }
}

fn unique_tracks(tracks: Vec<PlaylistTrack>) -> Vec<PlaylistTrack> {
    let mut seen = HashSet::new();
    tracks.into_iter().filter_map(|mut track| {
        let uri = track.uri.trim();
        if uri.is_empty() || !seen.insert(uri.to_owned()) { return None; }
        track.uri = uri.to_owned();
        Some(track)
    }).collect()
}

#[derive(Clone, Copy, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum RepeatMode {
    #[default]
    Off,
    One,
    All,
}

#[derive(Clone, Debug, Default, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PlaybackQueue {
    #[serde(default)]
    pub tracks: Vec<Track>,
    #[serde(default)]
    pub current_index: Option<usize>,
    #[serde(default)]
    pub position_ms: u64,
    #[serde(default)]
    pub shuffle: bool,
    #[serde(default)]
    pub repeat: RepeatMode,
}

impl PlaybackQueue {
    /// Sanitizes persisted state; it deliberately never starts playback.
    pub fn normalize(&mut self) {
        let previous_index = self.current_index;
        let mut next_index = None;
        let mut retained = Vec::with_capacity(self.tracks.len());

        for (index, track) in self.tracks.drain(..).enumerate() {
            if track.uri.trim().is_empty() {
                continue;
            }
            if previous_index == Some(index) {
                next_index = Some(retained.len());
            }
            retained.push(track);
        }

        self.tracks = retained;
        self.current_index = next_index;
        if self.current_index.is_none() {
            self.position_ms = 0;
        }
    }

    pub fn next_index(&self) -> Option<usize> {
        let current = self.current_index?;
        if self.tracks.is_empty() { return None; }
        match self.repeat {
            RepeatMode::One => Some(current),
            RepeatMode::All if current + 1 >= self.tracks.len() => Some(0),
            _ if current + 1 < self.tracks.len() => Some(current + 1),
            _ => None,
        }
    }
}

#[derive(Clone, Debug, Eq, PartialEq)]
pub enum PlaybackRoute {
    LocalFile(String),
    ApprovedRemoteStream(String),
    ExternalOnly,
    Unavailable,
}

/// Provider playback boundaries are enforced before a URI reaches Media3.
/// The playable flag must originate from the configured provider API.
pub fn resolve_playback_route(
    provider: Provider,
    source_uri: &str,
    local_match_uri: Option<&str>,
    api_playable: bool,
    resolved_stream_url: Option<&str>,
) -> PlaybackRoute {
    let local_match = local_match_uri
        .filter(|uri| is_local_uri(uri))
        .map(str::to_owned);
    match provider {
        Provider::Local => {
            if is_local_uri(source_uri) {
                PlaybackRoute::LocalFile(source_uri.to_owned())
            } else {
                PlaybackRoute::Unavailable
            }
        }
        Provider::Spotify => local_match
            .map(PlaybackRoute::LocalFile)
            .unwrap_or(PlaybackRoute::ExternalOnly),
        Provider::Youtube => PlaybackRoute::ExternalOnly,
        Provider::Soundcloud => {
            if api_playable {
                if let Some(url) = resolved_stream_url.filter(|url| is_https_url(url)) {
                    return PlaybackRoute::ApprovedRemoteStream(url.to_owned());
                }
            }
            local_match.map(PlaybackRoute::LocalFile)
                .unwrap_or(PlaybackRoute::ExternalOnly)
        }
    }
}

fn is_local_uri(uri: &str) -> bool {
    uri.starts_with("content://") || uri.starts_with("file://")
}

fn is_https_url(url: &str) -> bool {
    let Some(authority) = url.strip_prefix("https://") else { return false; };
    let host = authority.split('/').next().unwrap_or_default();
    !host.is_empty() && !url.chars().any(char::is_whitespace)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn played(uri: &str, played_at: i64) -> PlayedTrack {
        PlayedTrack {
            uri: uri.to_owned(), title: "Test track".to_owned(),
            artist: "Test artist".to_owned(), album: None,
            artwork_uri: None, played_at,
        }
    }

    fn playlist_track(uri: &str) -> PlaylistTrack {
        PlaylistTrack {
            uri: uri.to_owned(), title: uri.to_owned(), artist: "Artist".to_owned(),
            album: None, artwork_uri: None,
        }
    }

    #[test]
    fn history_ignores_duplicate_callback_inside_five_seconds() {
        let mut history = ListeningHistory::default();
        assert!(history.record(played("content://track/1", 10_000)));
        assert!(!history.record(played("content://track/1", 14_999)));
        assert_eq!(history.recent(10).len(), 1);
    }

    #[test]
    fn history_records_same_track_after_duplicate_window() {
        let mut history = ListeningHistory::default();
        assert!(history.record(played("content://track/1", 10_000)));
        assert!(history.record(played("content://track/1", 15_000)));
        assert_eq!(history.recent(10).len(), 2);
    }

    #[test]
    fn history_is_newest_first_and_capped_at_five_hundred() {
        let mut history = ListeningHistory::default();
        for index in 0..510 {
            assert!(history.record(played(&format!("content://track/{index}"), index)));
        }
        let recent = history.recent(usize::MAX);
        assert_eq!(recent.len(), MAX_HISTORY_ENTRIES);
        assert_eq!(recent[0].played_at, 509);
        assert_eq!(recent[499].played_at, 10);
    }

    #[test]
    fn history_rejects_blank_uri() {
        let mut history = ListeningHistory::default();
        assert!(!history.record(played("  ", 1)));
        assert!(history.recent(10).is_empty());
    }

    #[test]
    fn history_json_keeps_legacy_field_names() {
        let mut history = ListeningHistory::default();
        history.record(PlayedTrack {
            uri: "content://track/1".to_owned(), title: "Track".to_owned(),
            artist: "Artist".to_owned(), album: Some("Album".to_owned()),
            artwork_uri: Some("content://art/1".to_owned()), played_at: 42,
        });
        let json = history.to_json();
        assert!(json.contains(r#""artwork":"content://art/1""#));
        assert!(json.contains(r#""played_at":42"#));
        assert!(!json.contains("artwork_uri"));
    }

    #[test]
    fn playlist_json_skips_invalid_records_and_defaults_legacy_metadata() {
        let raw = r#"[{
            "id": " playlist-1 ",
            "name": "  Favourites  ",
            "tracks": [
                {"uri": "content://track/1", "album": null, "artworkUri": null},
                {"uri": " ", "title": "Invalid", "artist": "Artist"}
            ]
        }, {
            "id": "",
            "name": "Invalid playlist",
            "tracks": []
        }]"#;

        let library = PlaylistLibrary::from_json_or_empty(raw);

        assert_eq!(library.all().len(), 1);
        assert_eq!(library.all()[0].id, "playlist-1");
        assert_eq!(library.all()[0].name, "Favourites");
        assert_eq!(library.all()[0].tracks.len(), 1);
        assert_eq!(library.all()[0].tracks[0].title, "Без названия");
        assert_eq!(
            library.all()[0].tracks[0].artist,
            "Неизвестный исполнитель"
        );

        let saved = library.to_json();
        assert!(saved.contains(r#""artworkUri":null"#));
        assert!(!saved.contains("artwork_uri"));
    }

    #[test]
    fn playlists_trim_names_and_deduplicate_track_uris() {
        let mut library = PlaylistLibrary::default();
        library.create("playlist-1".to_owned(), "  Favourites  ".to_owned(),
            vec![playlist_track("content://track/1"),
                 playlist_track(" content://track/1 "), playlist_track(" ")]).unwrap();
        assert_eq!(library.all()[0].name, "Favourites");
        assert_eq!(library.all()[0].tracks.len(), 1);
    }

    #[test]
    fn appending_queue_only_adds_new_non_empty_uris() {
        let mut library = PlaylistLibrary::default();
        library.create("playlist-1".to_owned(), "Favourites".to_owned(),
            vec![playlist_track("content://track/1")]).unwrap();
        let added = library.append_queue("playlist-1",
            vec![playlist_track("content://track/1"),
                 playlist_track("content://track/2"), playlist_track("")]).unwrap();
        assert_eq!(added, 1);
        assert_eq!(library.all()[0].tracks.len(), 2);
    }

    #[test]
    fn restored_queue_remaps_current_index_after_invalid_tracks_are_removed() {
        let mut queue = PlaybackQueue {
            tracks: vec![
                Track { uri: String::new(), ..Track::default() },
                Track { uri: "content://track/1".to_owned(), ..Track::default() },
                Track { uri: " ".to_owned(), ..Track::default() },
                Track { uri: "content://track/2".to_owned(), ..Track::default() },
            ],
            current_index: Some(3),
            position_ms: 12_345,
            shuffle: false,
            repeat: RepeatMode::Off,
        };

        queue.normalize();

        assert_eq!(queue.tracks.len(), 2);
        assert_eq!(queue.current_index, Some(1));
        assert_eq!(queue.position_ms, 12_345);
    }

    #[test]
    fn restored_queue_drops_invalid_index_and_position() {
        let mut queue = PlaybackQueue {
            tracks: vec![Track { uri: "content://track/1".to_owned(), ..Track::default() }],
            current_index: Some(9), position_ms: 90_000, shuffle: true,
            repeat: RepeatMode::All,
        };
        queue.normalize();
        assert_eq!(queue.current_index, None);
        assert_eq!(queue.position_ms, 0);
    }

    #[test]
    fn spotify_metadata_does_not_authorize_streaming() {
        assert_eq!(resolve_playback_route(Provider::Spotify,
            "https://open.spotify.com/track/id", None, true,
            Some("https://audio.example/stream")), PlaybackRoute::ExternalOnly);
    }

    #[test]
    fn spotify_can_play_a_conservative_local_match() {
        assert_eq!(resolve_playback_route(Provider::Spotify,
            "https://open.spotify.com/track/id", Some("content://music/42"),
            false, None), PlaybackRoute::LocalFile("content://music/42".to_owned()));
    }

    #[test]
    fn youtube_never_uses_an_extracted_direct_stream() {
        assert_eq!(resolve_playback_route(Provider::Youtube,
            "https://www.youtube.com/watch?v=id", None, true,
            Some("https://audio.example/stream")), PlaybackRoute::ExternalOnly);
    }

    #[test]
    fn soundcloud_requires_playable_flag_and_https_stream() {
        assert_eq!(resolve_playback_route(Provider::Soundcloud,
            "soundcloud:tracks:123", None, true,
            Some("http://audio.example/stream")), PlaybackRoute::ExternalOnly);
        assert_eq!(resolve_playback_route(Provider::Soundcloud,
            "soundcloud:tracks:123", None, true,
            Some("https://audio.example/stream")),
            PlaybackRoute::ApprovedRemoteStream("https://audio.example/stream".to_owned()));
    }
}
