use reqwest::blocking::Client;
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::time::Duration;
use url::Url;

const YOUTUBE_SEARCH: &str = "https://www.googleapis.com/youtube/v3/search";
const USER_AGENT: &str = "Glitchik-Android/0.20";

#[derive(Clone, Copy, Debug, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum CatalogSource {
    Spotify,
    Youtube,
    Soundcloud,
}

#[derive(Clone, Copy, Debug, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum CatalogItemKind {
    Track,
    Video,
}

#[derive(Clone, Debug, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct OnlineCatalogItem {
    pub source: CatalogSource,
    pub kind: CatalogItemKind,
    pub id: String,
    pub title: String,
    pub creator: String,
    pub collection: Option<String>,
    pub artwork_url: Option<String>,
    pub duration_ms: Option<u64>,
    pub permalink_url: String,
    pub playable: bool,
    pub attribution: Option<String>,
}

#[derive(Clone, Debug, Eq, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ResolvedStream {
    pub url: String,
    pub mime_type: String,
}

fn non_empty_string(value: Option<&Value>) -> Option<String> {
    value
        .and_then(Value::as_str)
        .map(str::trim)
        .filter(|value| !value.is_empty())
        .map(str::to_owned)
}

pub fn parse_youtube_search(payload: &Value) -> Vec<OnlineCatalogItem> {
    payload
        .get("items")
        .and_then(Value::as_array)
        .into_iter()
        .flatten()
        .filter_map(|item| {
            let id = non_empty_string(item.get("id").and_then(|id| id.get("videoId")))?;
            let snippet = item.get("snippet")?;
            let title = non_empty_string(snippet.get("title"))?;
            let creator = non_empty_string(snippet.get("channelTitle"))
                .unwrap_or_else(|| "YouTube".to_owned());

            let thumbnails = snippet.get("thumbnails");
            let artwork_url = thumbnails
                .and_then(|thumbs| thumbs.get("high"))
                .and_then(|high| non_empty_string(high.get("url")))
                .or_else(|| {
                    thumbnails
                        .and_then(|thumbs| thumbs.get("medium"))
                        .and_then(|medium| non_empty_string(medium.get("url")))
                });

            Some(OnlineCatalogItem {
                source: CatalogSource::Youtube,
                kind: CatalogItemKind::Video,
                id: id.clone(),
                title,
                creator,
                collection: None,
                artwork_url,
                duration_ms: None,
                permalink_url: format!("https://www.youtube.com/watch?v={id}"),
                playable: false,
                attribution: Some(
                    "Видео YouTube · просмотр через официальный плеер".to_owned(),
                ),
            })
        })
        .collect()
}

pub fn parse_soundcloud_search(payload: &Value) -> Vec<OnlineCatalogItem> {
    payload
        .get("items")
        .and_then(Value::as_array)
        .into_iter()
        .flatten()
        .filter_map(|item| {
            let id = non_empty_string(item.get("id"))?;
            let title = non_empty_string(item.get("title"))?;
            let creator = non_empty_string(item.get("artist"))
                .unwrap_or_else(|| "SoundCloud creator".to_owned());
            let artwork_url = non_empty_string(item.get("artwork_url"));
            let duration_ms = item.get("duration_ms").and_then(Value::as_u64);
            let permalink_url = item
                .get("permalink_url")
                .and_then(Value::as_str)
                .unwrap_or_default()
                .to_owned();
            let playable = item
                .get("playable")
                .and_then(Value::as_bool)
                .unwrap_or(false);

            Some(OnlineCatalogItem {
                source: CatalogSource::Soundcloud,
                kind: CatalogItemKind::Track,
                id,
                title,
                creator: creator.clone(),
                collection: None,
                artwork_url,
                duration_ms,
                permalink_url,
                playable,
                attribution: Some(format!("SoundCloud · {creator}")),
            })
        })
        .collect()
}

pub fn parse_soundcloud_stream(payload: &Value) -> Result<ResolvedStream, String> {
    let url = non_empty_string(payload.get("stream_url"))
        .filter(|url| is_https_url(url))
        .ok_or_else(|| {
            "SoundCloud не вернул разрешённый поток для этого трека.".to_owned()
        })?;
    let mime_type = non_empty_string(payload.get("mime_type"))
        .unwrap_or_else(|| "audio/*".to_owned());

    Ok(ResolvedStream { url, mime_type })
}

pub fn validate_youtube_request(query: &str, api_key: &str) -> Result<(), String> {
    if query.trim().is_empty() {
        return Err("Введи название трека или исполнителя.".to_owned());
    }
    if api_key.trim().is_empty() {
        return Err("Добавь YouTube Data API key в Настройках.".to_owned());
    }
    Ok(())
}

pub fn validate_soundcloud_track_id(item_id: &str) -> Result<(), String> {
    let valid = item_id
        .strip_prefix("soundcloud:tracks:")
        .map(|id| {
            !id.is_empty()
                && id.len() <= 24
                && id.bytes().all(|byte| byte.is_ascii_digit())
        })
        .unwrap_or(false);

    if valid {
        Ok(())
    } else {
        Err("Некорректный идентификатор SoundCloud.".to_owned())
    }
}

pub fn validate_gateway_base(value: &str) -> Result<Url, String> {
    let mut url = Url::parse(value.trim())
        .map_err(|_| "Для SoundCloud gateway нужен HTTPS-адрес.".to_owned())?;
    if url.scheme() != "https" || url.host_str().unwrap_or_default().is_empty() {
        return Err("Для SoundCloud gateway нужен HTTPS-адрес.".to_owned());
    }
    let base_path = url.path().trim_end_matches('/');
    url.set_path(&format!("{base_path}/"));
    Ok(url)
}

fn http_client() -> Result<Client, String> {
    Client::builder()
        .connect_timeout(Duration::from_secs(15))
        .timeout(Duration::from_secs(20))
        .user_agent(USER_AGENT)
        .build()
        .map_err(|_| "Не удалось создать HTTP-клиент.".to_owned())
}

fn request_json(url: Url) -> Result<Value, String> {
    let response = http_client()?
        .get(url)
        .header(reqwest::header::ACCEPT, "application/json")
        .send()
        .map_err(|_| "Не удалось подключиться к музыкальному источнику.".to_owned())?;

    let status = response.status();
    let body = response
        .text()
        .map_err(|_| "Не удалось прочитать ответ музыкального источника.".to_owned())?;

    if !status.is_success() {
        let detail = serde_json::from_str::<Value>(&body)
            .ok()
            .and_then(|value| non_empty_string(value.get("error_description")));
        return Err(detail.unwrap_or_else(|| {
            format!("Источник вернул HTTP {}.", status.as_u16())
        }));
    }

    serde_json::from_str(&body)
        .map_err(|_| "Источник вернул некорректный JSON.".to_owned())
}

pub fn search_youtube_videos(
    query: &str,
    api_key: &str,
) -> Result<Vec<OnlineCatalogItem>, String> {
    validate_youtube_request(query, api_key)?;
    let mut url = Url::parse(YOUTUBE_SEARCH)
        .map_err(|_| "Некорректный адрес YouTube Data API.".to_owned())?;
    url.query_pairs_mut()
        .append_pair("part", "snippet")
        .append_pair("type", "video")
        .append_pair("videoEmbeddable", "true")
        .append_pair("videoCategoryId", "10")
        .append_pair("maxResults", "20")
        .append_pair("q", query.trim())
        .append_pair("key", api_key.trim());

    let payload = request_json(url)?;
    Ok(parse_youtube_search(&payload))
}

pub fn search_soundcloud_tracks(
    query: &str,
    gateway_base: &str,
) -> Result<Vec<OnlineCatalogItem>, String> {
    if query.trim().is_empty() {
        return Err("Введи название трека или исполнителя.".to_owned());
    }
    let base = validate_gateway_base(gateway_base)?;
    let mut url = base
        .join("api/soundcloud/search")
        .map_err(|_| "Для SoundCloud gateway нужен HTTPS-адрес.".to_owned())?;
    url.query_pairs_mut().append_pair("q", query.trim());

    let payload = request_json(url)?;
    Ok(parse_soundcloud_search(&payload))
}

pub fn resolve_soundcloud_stream(
    item_id: &str,
    gateway_base: &str,
) -> Result<ResolvedStream, String> {
    validate_soundcloud_track_id(item_id)?;
    let base = validate_gateway_base(gateway_base)?;
    let encoded_id = item_id.replace(':', "%3A");
    let url = base
        .join(&format!("api/soundcloud/tracks/{encoded_id}/stream"))
        .map_err(|_| "Для SoundCloud gateway нужен HTTPS-адрес.".to_owned())?;

    let payload = request_json(url)?;
    parse_soundcloud_stream(&payload)
}

fn is_https_url(value: &str) -> bool {
    let Ok(url) = Url::parse(value) else {
        return false;
    };
    url.scheme() == "https"
        && !url.host_str().unwrap_or_default().is_empty()
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn youtube_results_are_normalized_and_never_marked_playable() {
        let payload = json!({
            "items": [
                {
                    "id": {"videoId": "video-123"},
                    "snippet": {
                        "title": "  Track title ",
                        "channelTitle": "Artist",
                        "thumbnails": {
                            "high": {"url": "https://img.example/high.jpg"},
                            "medium": {"url": "https://img.example/medium.jpg"}
                        }
                    }
                },
                {
                    "id": {"videoId": ""},
                    "snippet": {"title": "No id"}
                },
                {
                    "id": {"videoId": "video-456"},
                    "snippet": {"title": "Fallback thumbnail", "thumbnails": {
                        "high": {"url": ""},
                        "medium": {"url": "https://img.example/medium.jpg"}
                    }}
                }
            ]
        });

        let items = parse_youtube_search(&payload);
        assert_eq!(items.len(), 2);
        assert_eq!(items[0].source, CatalogSource::Youtube);
        assert_eq!(items[0].kind, CatalogItemKind::Video);
        assert_eq!(items[0].title, "Track title");
        assert_eq!(items[0].creator, "Artist");
        assert!(!items[0].playable);
        assert_eq!(items[0].artwork_url.as_deref(), Some("https://img.example/high.jpg"));
        assert_eq!(items[1].artwork_url.as_deref(), Some("https://img.example/medium.jpg"));
    }

    #[test]
    fn youtube_validation_rejects_missing_query_or_key() {
        assert!(validate_youtube_request("track", "key").is_ok());
        assert!(validate_youtube_request(" ", "key").is_err());
        assert!(validate_youtube_request("track", " ").is_err());
    }

    #[test]
    fn soundcloud_results_keep_unplayable_metadata_without_enabling_playback() {
        let payload = json!({
            "items": [
                {
                    "id": "soundcloud:tracks:1",
                    "title": "Track",
                    "artist": "",
                    "playable": false,
                    "duration_ms": 1500,
                    "artwork_url": null
                },
                {
                    "id": "",
                    "title": "Invalid"
                }
            ]
        });

        let items = parse_soundcloud_search(&payload);
        assert_eq!(items.len(), 1);
        assert_eq!(items[0].creator, "SoundCloud creator");
        assert_eq!(items[0].duration_ms, Some(1500));
        assert!(!items[0].playable);
        assert_eq!(items[0].attribution.as_deref(), Some("SoundCloud · SoundCloud creator"));
    }

    #[test]
    fn soundcloud_stream_requires_https_and_defaults_mime_type() {
        assert_eq!(
            parse_soundcloud_stream(&json!({"stream_url":"http://media.example/stream"}))
                .unwrap_err(),
            "SoundCloud не вернул разрешённый поток для этого трека."
        );
        let stream = parse_soundcloud_stream(&json!({
            "stream_url": "https://media.example/stream.m3u8"
        })).unwrap();
        assert_eq!(stream.url, "https://media.example/stream.m3u8");
        assert_eq!(stream.mime_type, "audio/*");
    }

    #[test]
    fn gateway_requires_https_and_host() {
        assert!(validate_gateway_base("https://gateway.example/").is_ok());
        assert!(validate_gateway_base("http://gateway.example").is_err());
        assert!(validate_gateway_base("not a url").is_err());
    }

    #[test]
    fn gateway_join_preserves_a_configured_base_path() {
        let base = validate_gateway_base("https://gateway.example/music/api/").unwrap();
        let url = base.join("api/soundcloud/search").unwrap();
        assert_eq!(
            url.as_str(),
            "https://gateway.example/music/api/api/soundcloud/search"
        );
    }

    #[test]
    fn soundcloud_track_ids_are_strictly_validated() {
        assert!(validate_soundcloud_track_id("soundcloud:tracks:123").is_ok());
        assert!(validate_soundcloud_track_id("soundcloud:tracks:").is_err());
        assert!(validate_soundcloud_track_id("soundcloud:tracks:12x").is_err());
        assert!(validate_soundcloud_track_id(
            "soundcloud:tracks:1234567890123456789012345"
        ).is_err());
    }
}
