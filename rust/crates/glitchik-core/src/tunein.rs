//! TuneIn radio client — a Rust port of tizonia's `libtiztunein` connector
//! (github.com/tizonia/tizonia-openmax-il), speaking the same public
//! RadioTime/OPML API: `Search.ashx` for stations and `Tune.ashx` for the
//! live stream list. No API key, no account: internet radio is free.

use crate::error::{GlitchikError, Result};
use crate::providers::ResolvedStream;
use serde::{Deserialize, Serialize};

const BASE: &str = "https://opml.radiotime.com";
/// Stream formats requested from TuneIn, best first (aac before mp3).
const FORMATS: &str = "aac,mp3";

/// One station returned by `Search.ashx`.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct TuneInStation {
    /// TuneIn guide id, e.g. `s309354` — also the `resolve` input.
    pub guide_id: String,
    pub name: String,
    #[serde(default)]
    pub description: Option<String>,
    #[serde(default)]
    pub image: Option<String>,
    #[serde(default)]
    pub bitrate_kbps: Option<u32>,
}

#[derive(Debug, Clone, Default)]
pub struct TuneInClient;

// ---- response shapes (lenient: every field optional, unknown fields ignored) ----

#[derive(Debug, Deserialize)]
struct OpmlResponse {
    #[serde(default)]
    head: Option<OpmlHead>,
    #[serde(default)]
    body: Option<Vec<serde_json::Value>>,
    #[serde(default)]
    fault: Option<String>,
}

#[derive(Debug, Deserialize)]
struct OpmlHead {
    #[serde(default)]
    status: Option<String>,
}

#[derive(Debug, Deserialize)]
struct SearchOutline {
    #[serde(rename = "type", default)]
    kind: Option<String>,
    #[serde(default)]
    item: Option<String>,
    #[serde(default)]
    key: Option<String>,
    #[serde(default)]
    text: Option<String>,
    #[serde(rename = "URL", default)]
    url: Option<String>,
    #[serde(default)]
    guide_id: Option<String>,
    #[serde(default)]
    subtext: Option<String>,
    #[serde(default)]
    image: Option<String>,
    #[serde(default)]
    bitrate: Option<serde_json::Value>,
}

#[derive(Debug, Deserialize)]
struct TuneAudio {
    #[serde(default)]
    url: Option<String>,
    #[serde(default)]
    bitrate: Option<serde_json::Value>,
}

fn value_to_u32(v: Option<&serde_json::Value>) -> Option<u32> {
    match v {
        Some(serde_json::Value::Number(n)) => n.as_u64().map(|x| x as u32),
        Some(serde_json::Value::String(s)) => s.trim().parse().ok(),
        _ => None,
    }
}

impl TuneInClient {
    /// Search stations/shows. Returns up to 20 usable audio stations,
    /// skipping `key="unavailable"` stubs (the rule from tizonia clients).
    pub fn search(&self, query: &str) -> Result<Vec<TuneInStation>> {
        let q = query.trim();
        if q.is_empty() {
            return Err(GlitchikError::invalid_argument("tunein: пустой запрос"));
        }
        let url = format!(
            "{BASE}/Search.ashx?query={}&render=json&formats={FORMATS}",
            crate::url_encode(q)
        );
        let body = http_get(&url)?;
        parse_search_body(&body)
    }

    /// Resolve a guide id into a live stream url. TuneIn returns either a
    /// JSON document (`render=json`) or a plain newline-separated url list;
    /// both shapes are accepted, JSON first.
    pub fn resolve(&self, guide_id: &str) -> Result<ResolvedStream> {
        let id = guide_id.trim();
        if id.is_empty()
            || !id
                .chars()
                .all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '_')
        {
            return Err(GlitchikError::invalid_argument(
                "tunein: некорректный station id",
            ));
        }
        let url = format!("{BASE}/Tune.ashx?id={id}&formats={FORMATS}&render=json");
        let body = http_get(&url)?;
        let stream_url = parse_tune_body(&body)
            .or_else(|_| parse_tune_text(&body))
            .map_err(|_| {
                GlitchikError::provider(format!(
                    "tunein: инстанция не вернула поток для {id} (станция недоступна или удалена)"
                ))
            })?;
        Ok(stream_to_resolved(id, &stream_url))
    }
}

fn http_get(url: &str) -> Result<String> {
    ureq::get(url)
        .timeout(std::time::Duration::from_secs(12))
        .set("User-Agent", &crate::http_user_agent())
        .call()
        .map_err(|e| GlitchikError::network(format!("tunein: {e}")))?
        .into_string()
        .map_err(|e| GlitchikError::network(format!("tunein read: {e}")))
}

/// Live radio streams are progressive endpoints (mp3/aac/pls-like redirects),
/// never downloadable files and never HLS playlists in practice; the kind is
/// still derived from the url so a future .m3u8 station is classified right.
fn stream_to_resolved(guide_id: &str, url: &str) -> ResolvedStream {
    let kind = if url.contains(".m3u8") { "hls" } else { "progressive" };
    ResolvedStream {
        item_id: format!("tunein:{guide_id}"),
        url: url.to_string(),
        kind: kind.into(),
        content_type: None,
        bitrate_kbps: None,
        expires_at: None,
        // Live radio has no file to download.
        downloadable: false,
    }
}

/// Parse `Search.ashx?render=json` into stations. Pure — unit-tested offline.
pub fn parse_search_body(body: &str) -> Result<Vec<TuneInStation>> {
    let parsed: OpmlResponse = serde_json::from_str(body)
        .map_err(|e| GlitchikError::invalid_data(format!("tunein search: {e}")))?;
    let status = parsed.head.as_ref().and_then(|h| h.status.as_deref());
    let fault = parsed.fault.filter(|f| !f.is_empty());
    if let Some(status) = status {
        if status.starts_with('4') || status.starts_with('5') {
            let detail = fault
                .as_deref()
                .map(|f| format!(" — {f}"))
                .unwrap_or_default();
            return Err(GlitchikError::provider(format!(
                "tunein: API вернула статус {status}{detail}"
            )));
        }
    }
    if let Some(fault) = fault {
        return Err(GlitchikError::provider(format!("tunein: {fault}")));
    }
    let items = parsed.body.unwrap_or_default();
    let mut stations = Vec::new();
    for value in items {
        let outline: SearchOutline = match serde_json::from_value(value) {
            Ok(o) => o,
            Err(_) => continue,
        };
        // Audio stations only; skip unavailable stubs (tizonia rule).
        let is_audio = outline.kind.as_deref() == Some("audio")
            || outline.item.as_deref() == Some("station");
        let unavailable = outline.key.as_deref() == Some("unavailable");
        if !is_audio || unavailable {
            continue;
        }
        let guide_id = outline
            .guide_id
            .filter(|s| !s.is_empty())
            .or_else(|| {
                // Fall back to the id embedded in the Tune.ashx url.
                outline
                    .url
                    .as_deref()
                    .and_then(|u| u.split("id=").nth(1))
                    .map(|rest| rest.split('&').next().unwrap_or(rest).to_string())
            });
        let (Some(guide_id), Some(text)) = (guide_id, outline.text.filter(|s| !s.is_empty())) else {
            continue;
        };
        stations.push(TuneInStation {
            guide_id,
            name: text,
            description: outline.subtext.filter(|s| !s.is_empty()),
            image: outline.image.filter(|s| !s.is_empty()),
            bitrate_kbps: value_to_u32(outline.bitrate.as_ref()),
        });
        if stations.len() >= 20 {
            break;
        }
    }
    Ok(stations)
}

/// Parse `Tune.ashx?render=json`: pick the best audio url (highest bitrate).
/// Pure — unit-tested offline.
pub fn parse_tune_body(body: &str) -> Result<String> {
    let parsed: OpmlResponse = serde_json::from_str(body)
        .map_err(|e| GlitchikError::invalid_data(format!("tunein tune: {e}")))?;
    let items = parsed.body.unwrap_or_default();
    let mut best: Option<(u32, String)> = None;
    for value in items {
        let audio: TuneAudio = match serde_json::from_value(value) {
            Ok(a) => a,
            Err(_) => continue,
        };
        let url = audio.url.filter(|u| u.starts_with("http"));
        let (Some(url), bitrate) = (url, value_to_u32(audio.bitrate.as_ref()).unwrap_or(0)) else {
            continue;
        };
        if best.as_ref().map(|(b, _)| bitrate > *b).unwrap_or(true) {
            best = Some((bitrate, url));
        }
    }
    best.map(|(_, url)| url)
        .ok_or_else(|| GlitchikError::provider("tunein: пустой список потоков"))
}

/// Fallback: TuneIn answers with a plain newline-separated url list
/// (`#`-comments allowed) when `render=json` is ignored.
pub fn parse_tune_text(body: &str) -> Result<String> {
    body.lines()
        .map(str::trim)
        .find(|line| line.starts_with("http://") || line.starts_with("https://"))
        .map(str::to_string)
        .ok_or_else(|| GlitchikError::provider("tunein: текстовый ответ без ссылок"))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn search_parses_stations_and_skips_unavailable() {
        let body = r#"{
            "head": {"status": "200"},
            "body": [
                {"type": "audio", "item": "station", "text": "Times Radio",
                 "URL": "http://opml.radiotime.com/Tune.ashx?id=s309354",
                 "guide_id": "s309354", "subtext": "News", "bitrate": "128",
                 "image": "http://cdn-profiles.tunein.com/x.jpg"},
                {"type": "audio", "item": "station", "text": "Dead stub",
                 "key": "unavailable", "guide_id": "s1"},
                {"type": "link", "text": "Music", "URL": "http://opml.radiotime.com/Browse.ashx?c=music"}
            ]
        }"#;
        let stations = parse_search_body(body).unwrap();
        assert_eq!(stations.len(), 1);
        assert_eq!(stations[0].guide_id, "s309354");
        assert_eq!(stations[0].name, "Times Radio");
        assert_eq!(stations[0].description.as_deref(), Some("News"));
        assert_eq!(stations[0].bitrate_kbps, Some(128));
        assert_eq!(stations[0].image.as_deref(), Some("http://cdn-profiles.tunein.com/x.jpg"));
    }

    #[test]
    fn search_derives_guide_id_from_url_when_missing() {
        let body = r#"{"head":{"status":"200"},"body":[
            {"type":"audio","text":"X","URL":"http://opml.radiotime.com/Tune.ashx?id=s42&formats=mp3"}
        ]}"#;
        let stations = parse_search_body(body).unwrap();
        assert_eq!(stations[0].guide_id, "s42");
    }

    #[test]
    fn search_surfaces_fault_status() {
        let body = r#"{"head":{"status":"404"},"fault":"Invalid method"}"#;
        let err = parse_search_body(body).unwrap_err();
        assert!(err.to_string().contains("404"));
    }

    #[test]
    fn search_garbage_is_invalid_data() {
        let err = parse_search_body("<opml>not json</opml>").unwrap_err();
        assert!(err.to_string().contains("invalid data"));
    }

    #[test]
    fn tune_json_picks_highest_bitrate() {
        let body = r#"{"head":{"status":"200"},"body":[
            {"element":"audio","url":"http://low.example.com/a.mp3","bitrate":48},
            {"element":"audio","url":"http://high.example.com/a.aac","bitrate":128},
            {"element":"audio","url":"","bitrate":320}
        ]}"#;
        assert_eq!(parse_tune_body(body).unwrap(), "http://high.example.com/a.aac");
    }

    #[test]
    fn tune_text_fallback_takes_first_http_line() {
        let body = "# comment\nhttp://stream.example.com/live\nhttp://backup.example.com/live\n";
        assert_eq!(parse_tune_text(body).unwrap(), "http://stream.example.com/live");
    }

    #[test]
    fn resolve_rejects_bad_ids_without_network() {
        let c = TuneInClient::default();
        assert!(c.resolve("").is_err());
        assert!(c.resolve("s1 drop table").is_err());
        assert!(c.resolve("../../etc/passwd").is_err());
    }

    #[test]
    fn search_rejects_empty_query_without_network() {
        let c = TuneInClient::default();
        assert!(c.search("   ").is_err());
    }

    #[test]
    fn resolved_live_stream_is_not_downloadable() {
        let s = stream_to_resolved("s42", "http://stream.example.com/live");
        assert_eq!(s.kind, "progressive");
        assert!(!s.downloadable);
        assert_eq!(s.item_id, "tunein:s42");
        let hls = stream_to_resolved("s42", "http://stream.example.com/index.m3u8");
        assert_eq!(hls.kind, "hls");
    }
}
