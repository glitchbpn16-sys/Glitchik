use std::cell::RefCell;

use base64::engine::general_purpose::STANDARD as BASE64;
use base64::Engine;
use serde::de::DeserializeOwned;
use serde::{Deserialize, Serialize};
use worker::{
    wasm_bindgen::JsValue, Context, Env, Fetch, Headers, Method, Request, RequestInit,
    Response, Result as WorkerResult,
};

use crate::domain::{decode_track_urn, is_https_stream_url, normalize_search_query};

const SOUNDCLOUD_API: &str = "https://api.soundcloud.com";
const SOUNDCLOUD_OAUTH: &str = "https://secure.soundcloud.com/oauth/token";
const SEARCH_PATH: &str = "/api/soundcloud/search";
const TRACK_PATH_PREFIX: &str = "/api/soundcloud/tracks/";
const STREAM_PATH_SUFFIX: &str = "/stream";

#[derive(Clone, Debug)]
struct CachedToken {
    value: String,
    expires_at_ms: f64,
}

thread_local! {
    static TOKEN_CACHE: RefCell<Option<CachedToken>> = const { RefCell::new(None) };
}

#[derive(Debug)]
struct GatewayError {
    status: u16,
    message: String,
}

impl GatewayError {
    fn new(status: u16, message: impl Into<String>) -> Self {
        Self {
            status,
            message: message.into(),
        }
    }

    fn bad_request(message: impl Into<String>) -> Self {
        Self::new(400, message)
    }

    fn not_found(message: impl Into<String>) -> Self {
        Self::new(404, message)
    }

    fn upstream(message: impl Into<String>) -> Self {
        Self::new(502, message)
    }
}

impl From<worker::Error> for GatewayError {
    fn from(_: worker::Error) -> Self {
        Self::upstream("Gateway error")
    }
}

type GatewayResult<T> = std::result::Result<T, GatewayError>;

#[derive(Serialize)]
struct ErrorBody<'a> {
    error: &'a str,
}

#[derive(Deserialize)]
struct TokenResponse {
    access_token: Option<String>,
    expires_in: Option<u64>,
}

#[derive(Deserialize, Default)]
struct SoundCloudSearchResponse {
    #[serde(default)]
    collection: Vec<SoundCloudTrack>,
}

#[derive(Deserialize, Default)]
struct SoundCloudTrack {
    urn: Option<String>,
    title: Option<String>,
    metadata_artist: Option<String>,
    artwork_url: Option<String>,
    duration: Option<u64>,
    permalink_url: Option<String>,
    access: Option<String>,
    user: Option<SoundCloudUser>,
}

#[derive(Deserialize, Default)]
struct SoundCloudUser {
    username: Option<String>,
    avatar_url: Option<String>,
}

#[derive(Serialize)]
struct SearchItem {
    id: String,
    title: String,
    artist: String,
    artwork_url: Option<String>,
    duration_ms: u64,
    permalink_url: String,
    playable: bool,
}

#[derive(Serialize)]
struct SearchResponse {
    items: Vec<SearchItem>,
}

#[derive(Deserialize, Default)]
struct SoundCloudStreamsResponse {
    hls_aac_160_url: Option<String>,
    hls_mp3_128_url: Option<String>,
}

#[derive(Serialize)]
struct StreamResponse<'a> {
    stream_url: &'a str,
    mime_type: &'static str,
}

fn json_response<T: Serialize>(value: &T, status: u16) -> WorkerResult<Response> {
    let mut headers = Headers::new();
    headers.set("content-type", "application/json; charset=utf-8")?;
    headers.set("cache-control", "no-store")?;
    headers.set("x-content-type-options", "nosniff")?;

    Ok(Response::from_json(value)?
        .with_status(status)
        .with_headers(headers))
}

fn options_response() -> WorkerResult<Response> {
    let mut headers = Headers::new();
    headers.set("access-control-allow-origin", "*")?;
    headers.set("access-control-allow-methods", "GET, OPTIONS")?;
    headers.set("access-control-allow-headers", "content-type")?;
    headers.set("access-control-max-age", "86400")?;

    Ok(Response::empty()?
        .with_status(204)
        .with_headers(headers))
}

fn cached_access_token() -> Option<String> {
    let now = worker::js_sys::Date::now();

    TOKEN_CACHE.with(|cache| {
        cache
            .borrow()
            .as_ref()
            .filter(|token| now < token.expires_at_ms - 60_000.0)
            .map(|token| token.value.clone())
    })
}

fn store_access_token(value: String, expires_in_seconds: u64) {
    let lifetime = expires_in_seconds.max(60) as f64 * 1_000.0;
    let token = CachedToken {
        value,
        expires_at_ms: worker::js_sys::Date::now() + lifetime,
    };

    TOKEN_CACHE.with(|cache| {
        *cache.borrow_mut() = Some(token);
    });
}

async fn get_access_token(env: &Env) -> GatewayResult<String> {
    if let Some(token) = cached_access_token() {
        return Ok(token);
    }

    let client_id = env
        .secret("SC_CLIENT_ID")
        .map_err(|_| {
            GatewayError::upstream("SoundCloud server credentials are not configured.")
        })?
        .to_string();
    let client_secret = env
        .secret("SC_CLIENT_SECRET")
        .map_err(|_| {
            GatewayError::upstream("SoundCloud server credentials are not configured.")
        })?
        .to_string();

    if client_id.trim().is_empty() || client_secret.trim().is_empty() {
        return Err(GatewayError::upstream(
            "SoundCloud server credentials are not configured.",
        ));
    }

    let credentials = BASE64.encode(format!("{client_id}:{client_secret}"));
    let mut headers = Headers::new();
    headers.set("authorization", &format!("Basic {credentials}"))?;
    headers.set("content-type", "application/x-www-form-urlencoded")?;
    headers.set("accept", "application/json")?;

    let mut init = RequestInit::new();
    init.with_method(Method::Post)
        .with_headers(headers)
        .with_body(Some(JsValue::from_str("grant_type=client_credentials")));

    let request = Request::new_with_init(SOUNDCLOUD_OAUTH, &init)?;
    let mut response = Fetch::Request(request).send().await?;
    let status = response.status_code();

    if !(200..300).contains(&status) {
        return Err(GatewayError::upstream(format!(
            "SoundCloud token request failed with HTTP {status}"
        )));
    }

    let payload = response.json::<TokenResponse>().await?;
    let token = payload
        .access_token
        .filter(|value| !value.trim().is_empty())
        .ok_or_else(|| {
            GatewayError::upstream("SoundCloud token response did not contain an access token.")
        })?;

    store_access_token(token.clone(), payload.expires_in.unwrap_or(3_600));
    Ok(token)
}

async fn soundcloud_get<T: DeserializeOwned>(
    path: &str,
    token: &str,
) -> GatewayResult<T> {
    let url = format!("{SOUNDCLOUD_API}{path}");
    let mut request = Request::new(&url, Method::Get)?;
    request
        .headers_mut()?
        .set("authorization", &format!("OAuth {token}"))?;
    request
        .headers_mut()?
        .set("accept", "application/json; charset=utf-8")?;

    let mut response = Fetch::Request(request).send().await?;
    let status = response.status_code();

    if !(200..300).contains(&status) {
        return Err(GatewayError::upstream(format!(
            "SoundCloud API returned HTTP {status}"
        )));
    }

    response.json::<T>().await.map_err(Into::into)
}

async fn search_tracks(env: &Env, query: &str) -> GatewayResult<Response> {
    let token = get_access_token(env).await?;

    let mut params = worker::url::form_urlencoded::Serializer::new(String::new());
    params
        .append_pair("q", query)
        .append_pair("access", "playable")
        .append_pair("limit", "20")
        .append_pair("linked_partitioning", "true");
    let path = format!("/tracks?{}", params.finish());

    let result: SoundCloudSearchResponse = soundcloud_get(&path, &token).await?;
    let items = result
        .collection
        .into_iter()
        .filter_map(|track| {
            if track.access.as_deref() != Some("playable") {
                return None;
            }

            let id = track.urn.filter(|value| !value.is_empty())?;
            let title = track.title.filter(|value| !value.trim().is_empty())?;
            let artist = track
                .metadata_artist
                .filter(|value| !value.trim().is_empty())
                .or_else(|| {
                    track
                        .user
                        .as_ref()
                        .and_then(|user| user.username.clone())
                })
                .unwrap_or_else(|| "SoundCloud creator".to_owned());
            let artwork_url = track
                .artwork_url
                .filter(|value| !value.trim().is_empty())
                .or_else(|| {
                    track
                        .user
                        .as_ref()
                        .and_then(|user| user.avatar_url.clone())
                        .filter(|value| !value.trim().is_empty())
                });

            Some(SearchItem {
                id,
                title,
                artist,
                artwork_url,
                duration_ms: track.duration.unwrap_or_default(),
                permalink_url: track.permalink_url.unwrap_or_default(),
                playable: true,
            })
        })
        .collect();

    json_response(&SearchResponse { items }, 200).map_err(Into::into)
}

async fn resolve_stream(env: &Env, urn: &str) -> GatewayResult<Response> {
    let token = get_access_token(env).await?;
    let encoded_urn = urn.replace(':', "%3A");
    let path = format!("/tracks/{encoded_urn}/streams");
    let streams: SoundCloudStreamsResponse = soundcloud_get(&path, &token).await?;

    let stream_url = streams
        .hls_aac_160_url
        .or(streams.hls_mp3_128_url)
        .filter(|value| is_https_stream_url(value))
        .ok_or_else(|| {
            GatewayError::not_found("This track has no available off-platform stream.")
        })?;

    json_response(
        &StreamResponse {
            stream_url: &stream_url,
            mime_type: "application/x-mpegURL",
        },
        200,
    )
    .map_err(Into::into)
}

async fn route(request: &Request, env: &Env) -> GatewayResult<Response> {
    let path = request.path();

    if path == SEARCH_PATH {
        let url = request.url()?;
        let raw_query = url
            .query_pairs()
            .find(|(key, _)| key == "q")
            .map(|(_, value)| value.into_owned());
        let query = normalize_search_query(raw_query.as_deref())
            .map_err(GatewayError::bad_request)?;

        return search_tracks(env, &query).await;
    }

    if let Some(segment) = path
        .strip_prefix(TRACK_PATH_PREFIX)
        .and_then(|rest| rest.strip_suffix(STREAM_PATH_SUFFIX))
    {
        let urn = decode_track_urn(segment)
            .ok_or_else(|| GatewayError::bad_request("Invalid track URN."))?;
        return resolve_stream(env, &urn).await;
    }

    Err(GatewayError::not_found("Not found"))
}

#[worker::event(fetch)]
pub async fn main(
    request: Request,
    env: Env,
    _ctx: Context,
) -> WorkerResult<Response> {
    if request.method().to_string() == "OPTIONS" {
        return options_response();
    }

    if request.method().to_string() != "GET" {
        return json_response(
            &ErrorBody {
                error: "Method not allowed",
            },
            405,
        );
    }

    match route(&request, &env).await {
        Ok(response) => Ok(response),
        Err(error) => json_response(
            &ErrorBody {
                error: &error.message,
            },
            error.status,
        ),
    }
}
