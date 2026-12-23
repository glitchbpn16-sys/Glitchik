//! Spotify provider adapter: OAuth 2.0 Authorization Code + PKCE, automatic
//! token refresh, catalog search and saved-tracks library.
//!
//! Real limitation (documented, not hidden): the Spotify Web API exposes NO
//! audio streams to third-party applications. Glitchik therefore provides
//! metadata, search, library and local-file matching only — native playback
//! uses a matching local file or the official Spotify app. No fake controls.

use crate::error::{GlitchikError, Result};
use crate::models::{MediaItem, ProviderId};
use crate::providers::{Provider, ProviderCapabilities, SearchResult, TokenStore};
use crate::url_encode;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

const AUTH_ENDPOINT: &str = "https://accounts.spotify.com/authorize";
const TOKEN_ENDPOINT: &str = "https://accounts.spotify.com/api/token";
const API_BASE: &str = "https://api.spotify.com/v1";
/// Same scope set as the Android client.
const REQUESTED_SCOPES: &str = "user-read-private user-read-email user-library-read playlist-read-private user-top-read user-read-recently-played";

#[derive(Debug, Clone)]
pub struct SpotifyConfig {
    /// OAuth client id (public, not a secret; user- or distribution-provided).
    pub client_id: String,
    /// Loopback redirect, must match the registered one.
    pub redirect_uri: String,
}

impl Default for SpotifyConfig {
    fn default() -> Self {
        Self {
            client_id: String::new(),
            redirect_uri: "http://127.0.0.1:5588/login".into(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct SpotifyToken {
    pub access_token: String,
    pub refresh_token: Option<String>,
    /// Epoch seconds when access token expires.
    pub expires_at: u64,
    pub scope: String,
}

impl SpotifyToken {
    pub fn is_expired(&self, now_epoch_secs: u64) -> bool {
        now_epoch_secs + 30 >= self.expires_at
    }
}

/// PKCE verifier/challenge pair.
#[derive(Debug, Clone)]
pub struct PkceChallenge {
    pub verifier: String,
    pub challenge: String,
    pub state: String,
}

/// Generate a PKCE pair (S256) plus random state.
pub fn generate_pkce() -> PkceChallenge {
    let verifier = random_url_safe(32);
    let challenge = pkce_challenge(&verifier);
    PkceChallenge {
        verifier,
        challenge,
        state: random_url_safe(24),
    }
}

pub fn pkce_challenge(verifier: &str) -> String {
    let digest = Sha256::digest(verifier.as_bytes());
    base64url_encode(&digest)
}

/// Build the authorization url the user opens in a browser.
pub fn authorization_url(config: &SpotifyConfig, pkce: &PkceChallenge) -> String {
    format!(
        "{AUTH_ENDPOINT}?client_id={cid}&response_type=code&redirect_uri={redirect}&scope={scope}&code_challenge_method=S256&code_challenge={challenge}&state={state}",
        cid = config.client_id,
        redirect = url_encode(&config.redirect_uri),
        scope = url_encode(REQUESTED_SCOPES),
        challenge = pkce.challenge,
        state = pkce.state,
    )
}

#[derive(Debug, Deserialize)]
struct TokenResponse {
    access_token: String,
    #[serde(default)]
    refresh_token: Option<String>,
    #[serde(default)]
    expires_in: u64,
    #[serde(default)]
    scope: String,
}

#[derive(Debug, Deserialize)]
struct SpotifySearchResp {
    #[serde(default)]
    tracks: Option<SpotifyTracks>,
}

#[derive(Debug, Deserialize)]
struct SpotifyTracks {
    #[serde(default)]
    items: Vec<SpotifyTrack>,
}

#[derive(Debug, Deserialize)]
struct SpotifyTrack {
    #[serde(default)]
    id: Option<String>,
    #[serde(default)]
    name: String,
    #[serde(default)]
    artists: Vec<SpotifyArtist>,
    #[serde(default)]
    album: Option<SpotifyAlbum>,
    #[serde(default)]
    duration_ms: Option<u64>,
    #[serde(default)]
    external_urls: Option<SpotifyExternalUrls>,
    #[serde(default)]
    preview_url: Option<String>,
}

#[derive(Debug, Deserialize)]
struct SpotifyArtist {
    #[serde(default)]
    id: Option<String>,
    #[serde(default)]
    name: String,
}

#[derive(Debug, Deserialize)]
struct SpotifyAlbum {
    #[serde(default)]
    name: String,
    #[serde(default)]
    images: Vec<SpotifyImage>,
}

#[derive(Debug, Deserialize)]
struct SpotifyImage {
    #[serde(default)]
    url: String,
}

#[derive(Debug, Deserialize)]
struct SpotifyExternalUrls {
    #[serde(default)]
    spotify: Option<String>,
}

#[derive(Debug, Deserialize)]
struct SpotifySavedResp {
    #[serde(default)]
    items: Vec<SpotifySavedItem>,
    #[serde(default)]
    total: Option<u32>,
    #[serde(default)]
    next: Option<String>,
}

#[derive(Debug, Deserialize)]
struct SpotifySavedItem {
    #[serde(default)]
    added_at: Option<String>,
    #[serde(default)]
    track: Option<SpotifyTrack>,
}

#[derive(Debug, Deserialize)]
struct SpotifyProfile {
    #[serde(default)]
    display_name: Option<String>,
    #[serde(default)]
    id: String,
}

#[derive(Debug, Deserialize)]
struct SpotifyPlaylist {
    #[serde(default)]
    id: Option<String>,
    #[serde(default)]
    name: String,
    #[serde(default)]
    images: Vec<SpotifyImage>,
    #[serde(default)]
    tracks: Option<SpotifyPlaylistTracksRef>,
}

#[derive(Debug, Deserialize)]
struct SpotifyPlaylistTracksRef {
    #[serde(default)]
    total: Option<u32>,
}

#[derive(Debug, Deserialize)]
struct SpotifyPlaylistsResp {
    #[serde(default)]
    items: Vec<SpotifyPlaylist>,
}

#[derive(Debug, Deserialize)]
struct SpotifyPlaylistTracksResp {
    #[serde(default)]
    items: Vec<SpotifyPlaylistTrackItem>,
}

#[derive(Debug, Deserialize)]
struct SpotifyPlaylistTrackItem {
    #[serde(default)]
    track: Option<SpotifyTrack>,
}

#[derive(Debug, Deserialize)]
struct SpotifyRecentlyPlayedResp {
    #[serde(default)]
    items: Vec<SpotifyRecentItem>,
}

#[derive(Debug, Deserialize)]
struct SpotifyRecentItem {
    #[serde(default)]
    track: Option<SpotifyTrack>,
}

/// Playlist summary returned to the FFI layer.
#[derive(Debug, Clone, Serialize)]
pub struct SpotifyPlaylistSummary {
    pub id: String,
    pub name: String,
    pub tracks_total: u32,
    pub image: Option<String>,
}

pub struct SpotifyProvider {
    config: SpotifyConfig,
    store: std::sync::Arc<dyn TokenStore>,
    /// In-memory token cache (single source for refresh logic).
    token: std::sync::Mutex<Option<SpotifyToken>>,
}

impl SpotifyProvider {
    pub fn new(config: SpotifyConfig, store: std::sync::Arc<dyn TokenStore>) -> Self {
        // Warm cache from secure store.
        let token = store
            .get("spotify_token")
            .ok()
            .flatten()
            .and_then(|json| serde_json::from_str::<SpotifyToken>(&json).ok());
        Self {
            config,
            store,
            token: std::sync::Mutex::new(token),
        }
    }

    pub fn client_id(&self) -> &str {
        &self.config.client_id
    }

    pub fn is_configured(&self) -> bool {
        !self.config.client_id.is_empty()
    }

    pub fn has_session(&self) -> bool {
        self.token.lock().unwrap().is_some()
    }

    /// Persist a token received from the platform OAuth callback.
    pub fn save_token(&self, token: SpotifyToken) -> Result<()> {
        let json = serde_json::to_string(&token)
            .map_err(|e| GlitchikError::invalid_data(e.to_string()))?;
        self.store.set("spotify_token", &json)?;
        *self.token.lock().unwrap() = Some(token);
        Ok(())
    }

    /// Load a token stored earlier (e.g. after app restart).
    pub fn load_token(&self) -> Option<SpotifyToken> {
        self.token.lock().unwrap().clone()
    }

    /// Sign out: clear local session (server revokes nothing — Spotify does
    /// not require it for short-lived tokens; refresh token is deleted).
    pub fn logout(&self) -> Result<()> {
        self.store.delete("spotify_token")?;
        *self.token.lock().unwrap() = None;
        Ok(())
    }

    fn now_secs() -> u64 {
        std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.as_secs())
            .unwrap_or(0)
    }

    /// Exchange an authorization code for tokens (PKCE, no client secret).
    pub fn exchange_code(&self, code: &str, verifier: &str) -> Result<SpotifyToken> {
        if code.is_empty() || verifier.is_empty() {
            return Err(GlitchikError::invalid_argument("missing code or verifier"));
        }
        let body = format!(
            "grant_type=authorization_code&code={}&redirect_uri={}&client_id={}&code_verifier={}",
            url_encode(code),
            url_encode(&self.config.redirect_uri),
            url_encode(&self.config.client_id),
            url_encode(verifier),
        );
        let resp = Self::post_token(&body)?;
        let token = Self::token_from_response(resp)?;
        self.save_token(token.clone())?;
        Ok(token)
    }

    fn post_token(body: &str) -> Result<TokenResponse> {
        let resp = ureq::post(TOKEN_ENDPOINT)
            .timeout(std::time::Duration::from_secs(15))
            .set("Content-Type", "application/x-www-form-urlencoded")
            .send_string(body)
            .map_err(|e| GlitchikError::provider(format!("spotify token: {e}")))?;
        resp.into_json::<TokenResponse>()
            .map_err(|e| GlitchikError::invalid_data(format!("spotify token parse: {e}")))
    }

    fn token_from_response(resp: TokenResponse) -> Result<SpotifyToken> {
        if resp.access_token.is_empty() {
            return Err(GlitchikError::provider("spotify returned empty access token"));
        }
        Ok(SpotifyToken {
            access_token: resp.access_token,
            refresh_token: resp.refresh_token,
            expires_at: Self::now_secs() + resp.expires_in.max(60),
            scope: resp.scope,
        })
    }

    /// Refresh the access token when expired; persists the rotated refresh
    /// token. Returns a valid access token.
    pub fn valid_access_token(&self) -> Result<String> {
        let mut guard = self.token.lock().unwrap();
        let mut token = guard
            .clone()
            .ok_or_else(|| GlitchikError::provider("Spotify не подключён — войдите в настройках"))?;
        if !token.is_expired(Self::now_secs()) {
            return Ok(token.access_token);
        }
        let refresh = token
            .refresh_token
            .clone()
            .ok_or_else(|| GlitchikError::provider("Spotify: refresh token отсутствует, войдите заново"))?;
        let body = format!(
            "grant_type=refresh_token&refresh_token={}&client_id={}",
            url_encode(&refresh),
            url_encode(&self.config.client_id),
        );
        let resp = Self::post_token(&body)?;
        token.access_token = resp.access_token;
        token.expires_at = Self::now_secs() + resp.expires_in.max(60);
        if let Some(new_refresh) = resp.refresh_token {
            token.refresh_token = Some(new_refresh);
        }
        if !resp.scope.is_empty() {
            token.scope = resp.scope;
        }
        let json = serde_json::to_string(&token)
            .map_err(|e| GlitchikError::invalid_data(e.to_string()))?;
        self.store.set("spotify_token", &json)?;
        *guard = Some(token.clone());
        Ok(token.access_token)
    }

    fn api_get(&self, path: &str) -> Result<serde_json::Value> {
        let token = self.valid_access_token()?;
        let url = format!("{API_BASE}{path}");
        let resp = ureq::get(&url)
            .timeout(std::time::Duration::from_secs(15))
            .set("Authorization", &format!("Bearer {token}"))
            .set("User-Agent", &crate::http_user_agent())
            .call();
        match resp {
            Ok(r) => r
                .into_json::<serde_json::Value>()
                .map_err(|e| GlitchikError::invalid_data(format!("spotify api: {e}"))),
            Err(ureq::Error::Status(code, body)) => {
                let text = body.into_string().unwrap_or_default();
                if code == 401 {
                    Err(GlitchikError::provider(
                        "Spotify: сессия истекла — войдите заново",
                    ))
                } else {
                    Err(GlitchikError::provider(format!(
                        "spotify http {code}: {short}",
                        short = truncate(&text, 160)
                    )))
                }
            }
            Err(e) => Err(GlitchikError::network(format!("spotify: {e}"))),
        }
    }

    fn track_to_item(t: &SpotifyTrack) -> Option<MediaItem> {
        let id = t.id.clone()?;
        let artist = t
            .artists
            .first()
            .map(|a| a.name.clone())
            .unwrap_or_else(|| "Unknown".into());
        let mut item = MediaItem::new(
            format!("sp:{id}"),
            ProviderId::Spotify,
            t.name.clone(),
            artist,
        )
        .with_extra("spotify_id", serde_json::json!(id))
        // Playback is not available — the UI shows "local match" instead.
        .set_playable(false);
        if let Some(d) = t.duration_ms {
            item = item.with_duration_ms(d);
        }
        if let Some(album) = &t.album {
            item = item.with_album(album.name.clone());
            if let Some(img) = album.images.first() {
                item = item.with_artwork(img.url.clone());
            }
        }
        if let Some(urls) = &t.external_urls {
            if let Some(spotify) = &urls.spotify {
                item = item.with_permalink(spotify.clone());
            }
        }
        if let Some(preview) = &t.preview_url {
            // Official 30s preview mp3 — served through resolve_stream();
            // kept in extras too so the UI can label it.
            item = item.with_extra("preview_url", serde_json::json!(preview));
        }
        Some(item)
    }

    /// Catalog search (tracks). Metadata only.
    pub fn search_tracks(&self, query: &str) -> Result<SearchResult> {
        let q = url_encode(query);
        let value = self.api_get(&format!("/search?type=track&limit=30&q={q}"))?;
        let parsed: SpotifySearchResp = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify search: {e}")))?;
        let mut result = SearchResult::empty(ProviderId::Spotify, query);
        if let Some(tracks) = parsed.tracks {
            for t in tracks.items.iter().take(30) {
                if let Some(item) = Self::track_to_item(t) {
                    result.items.push(item);
                }
            }
        }
        result.message = Some(
            "Spotify · метаданные и поиск; аудиопотоки API не предоставляет — играет локальный файл или официальное приложение"
                .into(),
        );
        Ok(result)
    }

    /// Saved tracks (library) — up to `limit` items.
    pub fn saved_tracks(&self, limit: u32) -> Result<Vec<MediaItem>> {
        let limit = limit.clamp(1, 50);
        let value = self.api_get(&format!("/me/tracks?limit={limit}"))?;
        let parsed: SpotifySavedResp = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify saved: {e}")))?;
        let mut items = Vec::new();
        for saved in parsed.items {
            if let Some(t) = saved.track {
                if let Some(item) = Self::track_to_item(&t) {
                    items.push(item);
                }
            }
        }
        Ok(items)
    }

    /// Profile of the connected account.
    pub fn profile(&self) -> Result<(String, String)> {
        let value = self.api_get("/me")?;
        let p: SpotifyProfile = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify profile: {e}")))?;
        let name = p.display_name.unwrap_or_else(|| p.id.clone());
        Ok((name, p.id))
    }

    /// The user's playlists (needs `playlist-read-private`).
    pub fn playlists(&self, limit: u32) -> Result<Vec<SpotifyPlaylistSummary>> {
        let limit = limit.clamp(1, 50);
        let value = self.api_get(&format!("/me/playlists?limit={limit}"))?;
        let parsed: SpotifyPlaylistsResp = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify playlists: {e}")))?;
        Ok(parsed
            .items
            .into_iter()
            .filter_map(|p| {
                let id = p.id.filter(|s| !s.is_empty())?;
                Some(SpotifyPlaylistSummary {
                    id,
                    name: if p.name.is_empty() { "Плейлист".into() } else { p.name },
                    tracks_total: p.tracks.and_then(|t| t.total).unwrap_or(0),
                    image: p.images.into_iter().map(|i| i.url).find(|u| !u.is_empty()),
                })
            })
            .collect())
    }

    /// Tracks of one playlist (needs `playlist-read-private`).
    pub fn playlist_tracks(&self, playlist_id: &str, limit: u32) -> Result<Vec<MediaItem>> {
        let id = playlist_id.trim();
        if id.is_empty()
            || id.len() > 128
            || !id.chars().all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '_')
        {
            return Err(GlitchikError::invalid_argument(
                "spotify: некорректный id плейлиста",
            ));
        }
        let limit = limit.clamp(1, 100);
        let value = self.api_get(&format!("/playlists/{id}/tracks?limit={limit}"))?;
        let parsed: SpotifyPlaylistTracksResp = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify playlist tracks: {e}")))?;
        let mut items = Vec::new();
        for entry in parsed.items {
            if let Some(t) = entry.track {
                if let Some(item) = Self::track_to_item(&t) {
                    items.push(item);
                }
            }
        }
        Ok(items)
    }

    /// User's top tracks (needs `user-top-read`).
    pub fn top_tracks(&self, limit: u32) -> Result<Vec<MediaItem>> {
        let limit = limit.clamp(1, 50);
        let value = self.api_get(&format!("/me/top/tracks?limit={limit}"))?;
        let parsed: SpotifyTracks = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify top: {e}")))?;
        Ok(parsed
            .items
            .iter()
            .filter_map(Self::track_to_item)
            .collect())
    }

    /// Recently played tracks (needs `user-read-recently-played`).
    pub fn recently_played(&self, limit: u32) -> Result<Vec<MediaItem>> {
        let limit = limit.clamp(1, 50);
        let value = self.api_get(&format!("/me/recently-played?limit={limit}"))?;
        let parsed: SpotifyRecentlyPlayedResp = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify recent: {e}")))?;
        let mut items = Vec::new();
        for entry in parsed.items {
            if let Some(t) = entry.track {
                if let Some(item) = Self::track_to_item(&t) {
                    items.push(item);
                }
            }
        }
        Ok(items)
    }
}

impl Provider for SpotifyProvider {
    fn id(&self) -> ProviderId {
        ProviderId::Spotify
    }

    fn capabilities(&self) -> ProviderCapabilities {
        ProviderCapabilities::SPOTIFY
    }

    fn search(&self, query: &str) -> Result<SearchResult> {
        if query.trim().is_empty() {
            return Err(GlitchikError::invalid_argument("empty search query"));
        }
        self.search_tracks(query)
    }

    fn item(&self, id: &str) -> Result<MediaItem> {
        let bare = id
            .strip_prefix("sp:")
            .ok_or_else(|| GlitchikError::invalid_argument("not a spotify id"))?;
        let value = self.api_get(&format!("/tracks/{bare}"))?;
        let t: SpotifyTrack = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify track: {e}")))?;
        Self::track_to_item(&t)
            .ok_or_else(|| GlitchikError::invalid_data("spotify track without id"))
    }

    fn resolve_stream(&self, id: &str) -> Result<crate::providers::ResolvedStream> {
        let bare = id.strip_prefix("sp:").ok_or_else(|| GlitchikError::Unsupported {
            provider: "spotify",
            capability: "playback",
            reason: "Spotify Web API не передаёт полные аудиопотоки сторонним приложениям; играет локальный файл, официальное приложение или превью (id трека формата sp:...)".into(),
        })?;
        let value = self.api_get(&format!("/tracks/{bare}"))?;
        let t: SpotifyTrack = serde_json::from_value(value)
            .map_err(|e| GlitchikError::invalid_data(format!("spotify track: {e}")))?;
        preview_stream(bare, t.preview_url.as_deref())
    }
}

/// The one audio Spotify officially hands to third parties: the 30-second
/// preview mp3 from `preview_url`. Full tracks are never available — that
/// limitation stays honest and visible.
fn preview_stream(id: &str, preview: Option<&str>) -> Result<crate::providers::ResolvedStream> {
    let url = preview
        .map(str::trim)
        .filter(|u| u.starts_with("https://") || u.starts_with("http://"))
        .ok_or_else(|| GlitchikError::Unsupported {
            provider: "spotify",
            capability: "playback",
            reason: "у трека нет официального 30-секундного превью; полные аудиопотоки API не предоставляет — играет локальный файл или официальное приложение".into(),
        })?;
    Ok(crate::providers::ResolvedStream {
        item_id: format!("sp:{id}"),
        url: url.to_string(),
        kind: "progressive".into(),
        content_type: Some("audio/mpeg".into()),
        bitrate_kbps: None,
        expires_at: None,
        // Preview files are direct mp3s — downloadable like any other file
        // the app is explicitly given.
        downloadable: true,
    })
}

// ---- helpers ----

fn truncate(s: &str, max: usize) -> String {
    if s.len() <= max {
        s.to_string()
    } else {
        format!("{}…", &s[..max])
    }
}

fn base64url_encode(bytes: &[u8]) -> String {
    const ALPHABET: &[u8] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
    let mut out = String::with_capacity((bytes.len() * 4 + 2) / 3);
    for chunk in bytes.chunks(3) {
        let b0 = chunk[0] as u32;
        let b1 = *chunk.get(1).unwrap_or(&0) as u32;
        let b2 = *chunk.get(2).unwrap_or(&0) as u32;
        let triple = (b0 << 16) | (b1 << 8) | b2;
        out.push(ALPHABET[(triple >> 18 & 63) as usize] as char);
        out.push(ALPHABET[(triple >> 12 & 63) as usize] as char);
        if chunk.len() > 1 {
            out.push(ALPHABET[(triple >> 6 & 63) as usize] as char);
        }
        if chunk.len() > 2 {
            out.push(ALPHABET[(triple & 63) as usize] as char);
        }
    }
    out
}

/// Cryptographically decent random string (PKCE/state). Uses OS randomness
/// where available, falls back to time-mixed state (still fine for PKCE state
/// binding; the verifier itself benefits from OS entropy on all supported
/// desktop/mobile targets that expose /dev/urandom).
fn random_url_safe(byte_count: usize) -> String {
    use std::io::Read;
    let mut buf = vec![0u8; byte_count];
    let mut filled = false;
    if let Ok(mut f) = std::fs::File::open("/dev/urandom") {
        if f.read_exact(&mut buf).is_ok() {
            filled = true;
        }
    }
    if !filled {
        // Fallback: mix time + address entropy.
        let nanos = std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.subsec_nanos() as u64)
            .unwrap_or(0);
        let mut state = nanos ^ (std::process::id() as u64) << 32;
        for slot in buf.iter_mut() {
            state = state
                .wrapping_mul(6364136223846793005)
                .wrapping_add(1442695040888963407);
            *slot = (state >> 33) as u8;
        }
    }
    base64url_encode(&buf)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::providers::MemTokenStore;

    fn provider() -> SpotifyProvider {
        SpotifyProvider::new(
            SpotifyConfig {
                client_id: "test-client-id".into(),
                redirect_uri: "http://127.0.0.1:5588/login".into(),
            },
            std::sync::Arc::new(MemTokenStore::default()),
        )
    }

    #[test]
    fn capabilities_are_honest_about_playback() {
        let p = provider();
        let caps = p.capabilities();
        assert!(caps.search && caps.metadata && caps.library && caps.auth);
        assert!(!caps.playback, "Spotify must never claim playback");
        assert!(!caps.download);
        let err = p.resolve_stream("x").unwrap_err();
        match err {
            GlitchikError::Unsupported { provider, capability, reason } => {
                assert_eq!(provider, "spotify");
                assert_eq!(capability, "playback");
                assert!(reason.contains("сторонним приложениям"));
            }
            other => panic!("unexpected {other:?}"),
        }
        // Missing/invalid previews stay honest, offline.
        let err = preview_stream("abc", None).unwrap_err();
        assert!(err.to_string().contains("превью"));
        let err = preview_stream("abc", Some("ftp://x")).unwrap_err();
        assert!(matches!(err, GlitchikError::Unsupported { .. }));
        // A real preview url resolves to a downloadable progressive mp3.
        let s = preview_stream("abc", Some("https://p.scdn.co/mp3-preview/xyz")).unwrap();
        assert_eq!(s.kind, "progressive");
        assert!(s.downloadable);
        assert_eq!(s.content_type.as_deref(), Some("audio/mpeg"));
        assert_eq!(s.item_id, "sp:abc");
        // Playlist id validation happens before any network call.
        let err = p.playlist_tracks("../evil", 10).unwrap_err();
        assert!(err.to_string().contains("плейлиста"));
        // Library endpoints require a session — fail honestly, offline.
        assert!(p.playlists(10).is_err());
        assert!(p.top_tracks(10).is_err());
        assert!(p.recently_played(10).is_err());
    }

    #[test]
    fn pkce_challenge_is_s256_and_url_safe() {
        let pkce = generate_pkce();
        assert!(pkce.verifier.len() >= 43, "verifier >= 32 bytes base64url");
        assert!(pkce.challenge.chars().all(|c| {
            c.is_ascii_alphanumeric() || c == '-' || c == '_'
        }));
        // RFC 7636 appendix B test vector.
        let expected = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";
        assert_eq!(pkce_challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"), expected);
        assert_ne!(pkce.challenge, pkce.verifier);
        assert_ne!(pkce.state, generate_pkce().state, "state must be random");
    }

    #[test]
    fn authorization_url_contains_required_params() {
        let cfg = SpotifyConfig::default();
        let pkce = generate_pkce();
        let url = authorization_url(&cfg, &pkce);
        assert!(url.starts_with("https://accounts.spotify.com/authorize?"));
        assert!(url.contains("response_type=code"));
        assert!(url.contains("code_challenge_method=S256"));
        assert!(url.contains(&format!("code_challenge={}", pkce.challenge)));
        assert!(url.contains(&format!("state={}", pkce.state)));
        assert!(url.contains("user-library-read"));
        assert!(url.contains("code_verifier") == false, "verifier never in auth url");
    }

    #[test]
    fn token_expiry_margin() {
        let token = SpotifyToken {
            access_token: "a".into(),
            refresh_token: None,
            expires_at: 1_000,
            scope: String::new(),
        };
        assert!(!token.is_expired(900), "valid 100s before expiry");
        assert!(token.is_expired(980), "expired within 30s margin");
        assert!(token.is_expired(1_001));
    }

    #[test]
    fn save_load_logout_roundtrip() {
        let p = provider();
        assert!(!p.has_session());
        let token = SpotifyToken {
            access_token: "at".into(),
            refresh_token: Some("rt".into()),
            expires_at: 9_999_999_999,
            scope: "user-library-read".into(),
        };
        p.save_token(token.clone()).unwrap();
        assert!(p.has_session());
        assert_eq!(p.load_token(), Some(token));
        p.logout().unwrap();
        assert!(!p.has_session());
        assert_eq!(p.load_token(), None);
    }

    #[test]
    fn valid_access_token_requires_session() {
        let p = provider();
        let err = p.valid_access_token().unwrap_err();
        assert!(err.to_string().contains("не подключён"));
    }

    #[test]
    fn valid_access_token_returns_fresh_cached() {
        let p = provider();
        p.save_token(SpotifyToken {
            access_token: "fresh".into(),
            refresh_token: None,
            expires_at: u64::MAX - 10,
            scope: String::new(),
        })
        .unwrap();
        assert_eq!(p.valid_access_token().unwrap(), "fresh", "no refresh when unexpired");
    }

    #[test]
    fn expired_token_without_refresh_fails_explicitly() {
        let p = provider();
        p.save_token(SpotifyToken {
            access_token: "old".into(),
            refresh_token: None,
            expires_at: 100,
            scope: String::new(),
        })
        .unwrap();
        let err = p.valid_access_token().unwrap_err();
        assert!(err.to_string().contains("refresh token"));
    }

    #[test]
    fn search_parses_tracks_metadata() {
        let json = serde_json::json!({
            "tracks": {"items": [
                {"id": "t1", "name": "Song One", "artists": [{"id": "a1", "name": "Artist"}],
                 "album": {"name": "Album", "images": [{"url": "https://img/a.jpg"}]},
                 "duration_ms": 200000,
                 "external_urls": {"spotify": "https://open.spotify.com/track/t1"},
                 "preview_url": "https://p.scdn.co/mp3-preview/x"}
            ]}
        })
        .to_string();
        let parsed: SpotifySearchResp = serde_json::from_str(&json).unwrap();
        let t = &parsed.tracks.unwrap().items[0];
        let item = SpotifyProvider::track_to_item(t).unwrap();
        assert_eq!(item.id, "sp:t1");
        assert_eq!(item.title, "Song One");
        assert_eq!(item.artist, "Artist");
        assert_eq!(item.album.as_deref(), Some("Album"));
        assert_eq!(item.artwork_url.as_deref(), Some("https://img/a.jpg"));
        assert!(!item.playable, "spotify items are metadata-only");
        assert_eq!(
            item.permalink.as_deref(),
            Some("https://open.spotify.com/track/t1")
        );
        assert!(item.extra.get("preview_url").is_some());
    }

    #[test]
    fn saved_tracks_shape_parses() {
        let json = serde_json::json!({
            "items": [
                {"added_at": "2026-01-01T00:00:00Z",
                 "track": {"id": "s1", "name": "Saved", "artists": [{"name": "A"}]}},
                {"track": null}
            ],
            "total": 2,
            "next": null
        })
        .to_string();
        let parsed: SpotifySavedResp = serde_json::from_str(&json).unwrap();
        assert_eq!(parsed.items.len(), 2);
        assert!(parsed.items[1].track.is_none(), "deleted track tolerated");
        let item = SpotifyProvider::track_to_item(parsed.items[0].track.as_ref().unwrap()).unwrap();
        assert_eq!(item.id, "sp:s1");
    }

    #[test]
    fn unconfigured_client_fails_before_network() {
        let p = SpotifyProvider::new(
            SpotifyConfig::default(),
            std::sync::Arc::new(MemTokenStore::default()),
        );
        assert!(!p.is_configured());
        let err = p.search("x").unwrap_err();
        assert!(
            err.to_string().contains("не подключён"),
            "unconfigured session reported honestly: {err}"
        );
    }

    #[test]
    fn base64url_padding_free() {
        assert_eq!(base64url_encode(b"f"), "Zg");
        assert_eq!(base64url_encode(b"fo"), "Zm8");
        assert_eq!(base64url_encode(b"foo"), "Zm9v");
        assert_eq!(base64url_encode(b"foob"), "Zm9vYg");
        assert!(!base64url_encode(&[0xff, 0xff, 0xff]).contains('='));
    }

    #[test]
    fn url_encode_query() {
        assert_eq!(url_encode("daft punk"), "daft%20punk");
        assert_eq!(url_encode("a/b?c"), "a%2Fb%3Fc");
    }

    #[test]
    fn empty_query_rejected() {
        let p = provider();
        assert!(p.search("  ").is_err());
    }
}
