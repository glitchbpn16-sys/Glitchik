//! Cobalt resolver integration (cobalt.tools API family).
//!
//! A cobalt instance turns a media link (YouTube, SoundCloud, ...) into a
//! direct stream URL. This is an unofficial path: Glitchik ships no instance
//! and extracts nothing itself — the user configures their own instance base
//! URL (and optional API key) in Settings, exactly like the SoundCloud
//! gateway. Nothing is configured by default and every failure is reported
//! with the real reason.

use crate::error::{GlitchikError, Result};
use crate::providers::ResolvedStream;
use serde::{Deserialize, Serialize};

/// User-supplied cobalt instance settings.
#[derive(Debug, Clone, Default, PartialEq, Eq, Serialize, Deserialize)]
pub struct CobaltConfig {
    /// Instance base url, e.g. `https://cobalt.example.com` (trailing slash
    /// optional). `None` = resolver disabled.
    pub base_url: Option<String>,
    /// Optional instance API key. Only accepted together with an `https://`
    /// instance — keys never travel over plaintext.
    pub api_key: Option<String>,
}

#[derive(Debug, Clone, Default)]
pub struct CobaltResolver {
    config: CobaltConfig,
}

/// Response shape shared by cobalt v10+ (`/`) and legacy v7 (`/api/json`).
#[derive(Debug, Deserialize)]
struct CobaltApiResponse {
    status: String,
    #[serde(default)]
    url: String,
    #[serde(default)]
    message: Option<String>,
    /// Legacy v7 error field.
    #[serde(default)]
    reason: Option<String>,
    #[serde(default)]
    picker: Option<Vec<CobaltPickerItem>>,
}

#[derive(Debug, Deserialize)]
struct CobaltPickerItem {
    #[serde(default)]
    url: String,
}

impl CobaltResolver {
    pub fn new(config: CobaltConfig) -> Result<Self> {
        let mut resolver = Self::default();
        resolver.set_config(config)?;
        Ok(resolver)
    }

    /// Validate and store instance settings.
    pub fn set_config(&mut self, config: CobaltConfig) -> Result<()> {
        let mut cfg = CobaltConfig {
            base_url: config
                .base_url
                .as_deref()
                .map(str::trim)
                .filter(|s| !s.is_empty())
                .map(|s| s.trim_end_matches('/').to_string()),
            api_key: config
                .api_key
                .as_deref()
                .map(str::trim)
                .filter(|s| !s.is_empty())
                .map(str::to_string),
        };
        if let Some(base) = &cfg.base_url {
            let scheme_ok = base.starts_with("https://") || base.starts_with("http://");
            let rest = base.split_once("://").map(|(_, r)| r).unwrap_or("");
            let host = rest.split('/').next().unwrap_or("");
            if !scheme_ok || host.is_empty() || base.contains(' ') {
                return Err(GlitchikError::invalid_argument(
                    "cobalt: base_url должен быть http(s)-адресом инстанса, например https://cobalt.example.com",
                ));
            }
        }
        if cfg.api_key.is_some()
            && cfg
                .base_url
                .as_deref()
                .map(|b| !b.starts_with("https://"))
                .unwrap_or(true)
        {
            return Err(GlitchikError::invalid_argument(
                "cobalt: API-ключ можно передавать только вместе с HTTPS-адресом инстанса",
            ));
        }
        self.config = cfg;
        Ok(())
    }

    pub fn config(&self) -> &CobaltConfig {
        &self.config
    }

    pub fn is_configured(&self) -> bool {
        self.config.base_url.is_some()
    }

    fn instance(&self) -> Result<&str> {
        self.config
            .base_url
            .as_deref()
            .ok_or_else(|| {
                GlitchikError::invalid_argument(
                    "cobalt instance не настроен: укажите адрес своего cobalt-инстанса в настройках",
                )
            })
    }

    /// Resolve `source_url` into a playable stream via the configured
    /// instance. Tries the modern v10 endpoint first (`POST {base}/`), then
    /// falls back to the legacy v7 endpoint (`POST {base}/api/json`).
    pub fn resolve(&self, source_url: &str) -> Result<ResolvedStream> {
        let source = source_url.trim();
        let source_ok =
            (source.starts_with("https://") || source.starts_with("http://")) && !source.contains(' ');
        if !source_ok {
            return Err(GlitchikError::invalid_argument(
                "cobalt: нужен http(s)-адрес источника",
            ));
        }
        let base = self.instance()?;
        let ua = crate::http_user_agent();
        let key = self.config.api_key.as_deref();

        let modern_body = serde_json::json!({
            "url": source,
            "downloadMode": "audio",
            "audioFormat": "best",
        })
        .to_string();
        let mut modern = ureq::post(&format!("{base}/"))
            .timeout(std::time::Duration::from_secs(20))
            .set("Content-Type", "application/json")
            .set("User-Agent", &ua);
        if let Some(k) = key {
            modern = modern.set("Authorization", &format!("API-KEY {k}"));
        }
        let body = match modern.send_string(&modern_body) {
            Ok(resp) => resp,
            Err(ureq::Error::Status(404, _)) => {
                // Legacy v7 instances expose /api/json.
                let legacy_body =
                    serde_json::json!({ "url": source, "isAudioOnly": true }).to_string();
                let mut legacy = ureq::post(&format!("{base}/api/json"))
                    .timeout(std::time::Duration::from_secs(20))
                    .set("Content-Type", "application/json")
                    .set("User-Agent", &ua);
                if let Some(k) = key {
                    legacy = legacy.set("Authorization", &format!("API-KEY {k}"));
                }
                match legacy.send_string(&legacy_body) {
                    Ok(resp) => resp,
                    Err(ureq::Error::Status(code, _)) => {
                        return Err(GlitchikError::provider(format!(
                            "cobalt: инстанс вернула HTTP {code}"
                        )));
                    }
                    Err(e) => {
                        return Err(GlitchikError::network(format!("cobalt: {e}")));
                    }
                }
            }
            Err(ureq::Error::Status(code, _)) => {
                return Err(GlitchikError::provider(format!(
                    "cobalt: инстанс вернула HTTP {code}"
                )));
            }
            Err(e) => return Err(GlitchikError::network(format!("cobalt: {e}"))),
        };
        let text = body
            .into_string()
            .map_err(|e| GlitchikError::network(format!("cobalt read: {e}")))?;
        parse_cobalt_body(&text, source)
    }
}

/// Parse a cobalt instance response into a [`ResolvedStream`]. Pure function
/// so the contract is testable without any network access.
pub fn parse_cobalt_body(body: &str, source: &str) -> Result<ResolvedStream> {
    let parsed: CobaltApiResponse = serde_json::from_str(body)
        .map_err(|e| GlitchikError::invalid_data(format!("cobalt: {e}")))?;
    let url = match parsed.status.as_str() {
        "redirect" | "tunnel" => parsed.url,
        "picker" => parsed
            .picker
            .and_then(|items| items.into_iter().find(|i| !i.url.is_empty()))
            .map(|i| i.url)
            .unwrap_or_default(),
        "error" => {
            let reason = parsed
                .message
                .or(parsed.reason)
                .unwrap_or_else(|| "cobalt instance отклонила запрос".into());
            return Err(GlitchikError::provider(format!("cobalt: {reason}")));
        }
        other => {
            if !parsed.url.is_empty() {
                parsed.url
            } else {
                return Err(GlitchikError::invalid_data(format!(
                    "cobalt: неизвестный статус ответа {other}"
                )));
            }
        }
    };
    if url.is_empty() {
        return Err(GlitchikError::provider(
            "cobalt не вернул ссылку на поток (ссылка может быть приватной или удалённой)",
        ));
    }
    let kind = if url.contains(".m3u8") { "hls" } else { "progressive" };
    // HLS playlists are playback-only; the Download Manager accepts direct
    // progressive files, mirroring the SoundCloud gateway rule.
    let downloadable = kind == "progressive";
    Ok(ResolvedStream {
        item_id: source.to_string(),
        url,
        kind: kind.into(),
        content_type: None,
        bitrate_kbps: None,
        expires_at: None,
        downloadable,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn default_resolver_is_disabled_with_honest_error() {
        let r = CobaltResolver::default();
        assert!(!r.is_configured());
        let err = r
            .resolve("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
            .unwrap_err();
        assert!(err.to_string().contains("не настроен"));
    }

    #[test]
    fn configure_validates_url_and_normalizes_trailing_slash() {
        let mut r = CobaltResolver::default();
        assert!(r
            .set_config(CobaltConfig {
                base_url: Some("not-a-url".into()),
                api_key: None
            })
            .is_err());
        assert!(r
            .set_config(CobaltConfig {
                base_url: Some("https://cobalt.example.com/".into()),
                api_key: None
            })
            .is_ok());
        assert_eq!(r.config().base_url.as_deref(), Some("https://cobalt.example.com"));
        assert!(r.is_configured());
    }

    #[test]
    fn api_key_requires_https_instance() {
        let mut r = CobaltResolver::default();
        // Plain-http instance + key is rejected in both call orders.
        let err = r.set_config(CobaltConfig {
            base_url: Some("http://10.0.2.2:9000".into()),
            api_key: Some("secret".into()),
        });
        assert!(err.is_err());
        // Key first (no instance yet) is rejected too.
        let err = r.set_config(CobaltConfig {
            base_url: None,
            api_key: Some("secret".into()),
        });
        assert!(err.is_err());
        // Http instance without a key stays allowed for local use.
        assert!(r
            .set_config(CobaltConfig {
                base_url: Some("http://10.0.2.2:9000".into()),
                api_key: None
            })
            .is_ok());
        // Https + key works.
        assert!(r
            .set_config(CobaltConfig {
                base_url: Some("https://cobalt.example.com".into()),
                api_key: Some("secret".into()),
            })
            .is_ok());
    }

    #[test]
    fn resolve_rejects_non_http_source() {
        let mut r = CobaltResolver::default();
        r.set_config(CobaltConfig {
            base_url: Some("https://cobalt.example.com".into()),
            api_key: None,
        })
        .unwrap();
        let err = r.resolve("ftp://example.com/file.mp3").unwrap_err();
        assert!(err.to_string().contains("http(s)"));
    }

    #[test]
    fn parse_redirect_yields_progressive_stream() {
        let body = r#"{"status":"redirect","url":"https://cdn.example.com/audio.mp3"}"#;
        let s = parse_cobalt_body(body, "https://youtu.be/x").unwrap();
        assert_eq!(s.url, "https://cdn.example.com/audio.mp3");
        assert_eq!(s.kind, "progressive");
        assert!(s.downloadable);
        assert_eq!(s.item_id, "https://youtu.be/x");
    }

    #[test]
    fn parse_tunnel_hls_is_playback_only() {
        let body = r#"{"status":"tunnel","url":"https://cdn.example.com/stream/index.m3u8?x=1"}"#;
        let s = parse_cobalt_body(body, "https://youtu.be/x").unwrap();
        assert_eq!(s.kind, "hls");
        assert!(!s.downloadable);
    }

    #[test]
    fn parse_picker_takes_first_non_empty_url() {
        let body = r#"{"status":"picker","picker":[{"url":""},{"url":"https://cdn.example.com/a.mp3"}]}"#;
        let s = parse_cobalt_body(body, "https://youtu.be/x").unwrap();
        assert_eq!(s.url, "https://cdn.example.com/a.mp3");
    }

    #[test]
    fn parse_error_status_surfaces_instance_reason() {
        let body = r#"{"status":"error","message":"link is unavailable"}"#;
        let err = parse_cobalt_body(body, "https://youtu.be/x").unwrap_err();
        assert!(err.to_string().contains("link is unavailable"));
        // Legacy v7 error shape uses `reason`.
        let legacy = r#"{"status":"error","reason":"invalid url"}"#;
        let err = parse_cobalt_body(legacy, "https://youtu.be/x").unwrap_err();
        assert!(err.to_string().contains("invalid url"));
    }

    #[test]
    fn parse_legacy_v7_redirect_shape() {
        let body = r#"{"status":"redirect","url":"https://cdn.example.com/file.ogg"}"#;
        let s = parse_cobalt_body(body, "https://youtu.be/x").unwrap();
        assert_eq!(s.kind, "progressive");
    }

    #[test]
    fn parse_garbage_body_is_invalid_data() {
        let err = parse_cobalt_body("not json", "https://youtu.be/x").unwrap_err();
        assert!(err.to_string().contains("invalid data"));
    }
}
