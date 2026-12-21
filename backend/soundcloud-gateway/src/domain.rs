use percent_encoding::percent_decode_str;

const TRACK_URN_PREFIX: &str = "soundcloud:tracks:";

pub fn normalize_search_query(raw: Option<&str>) -> Result<String, &'static str> {
    let trimmed = raw.unwrap_or_default().trim();
    let query: String = trimmed.chars().take(120).collect();

    if query.is_empty() {
        return Err("A search query is required.");
    }

    Ok(query)
}

pub fn is_valid_track_urn(value: &str) -> bool {
    let Some(id) = value.strip_prefix(TRACK_URN_PREFIX) else {
        return false;
    };

    !id.is_empty() && id.len() <= 24 && id.bytes().all(|byte| byte.is_ascii_digit())
}

pub fn decode_track_urn(segment: &str) -> Option<String> {
    let decoded = percent_decode_str(segment).decode_utf8().ok()?.into_owned();
    is_valid_track_urn(&decoded).then_some(decoded)
}

pub fn is_https_stream_url(value: &str) -> bool {
    let Some(authority) = value.strip_prefix("https://") else {
        return false;
    };

    let host = authority.split('/').next().unwrap_or_default();
    !host.is_empty()
        && !host.starts_with(':')
        && !value.chars().any(char::is_whitespace)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn search_query_is_trimmed() {
        assert_eq!(
            normalize_search_query(Some("  Massive Attack  ")).unwrap(),
            "Massive Attack"
        );
    }

    #[test]
    fn search_query_is_limited_to_120_characters() {
        let query = "x".repeat(150);
        assert_eq!(normalize_search_query(Some(&query)).unwrap().len(), 120);
    }

    #[test]
    fn search_query_rejects_empty_values() {
        assert_eq!(
            normalize_search_query(Some("  ")),
            Err("A search query is required.")
        );
        assert_eq!(
            normalize_search_query(None),
            Err("A search query is required.")
        );
    }

    #[test]
    fn track_urn_requires_numeric_id_between_one_and_twenty_four_digits() {
        assert!(is_valid_track_urn("soundcloud:tracks:1"));
        assert!(is_valid_track_urn("soundcloud:tracks:123456789012345678901234"));
        assert!(!is_valid_track_urn("soundcloud:tracks:"));
        assert!(!is_valid_track_urn("soundcloud:tracks:1234567890123456789012345"));
        assert!(!is_valid_track_urn("soundcloud:tracks:12x"));
        assert!(!is_valid_track_urn("spotify:tracks:123"));
    }

    #[test]
    fn route_accepts_encoded_and_literal_track_urns() {
        assert_eq!(
            decode_track_urn("soundcloud%3Atracks%3A321").as_deref(),
            Some("soundcloud:tracks:321")
        );
        assert_eq!(
            decode_track_urn("soundcloud:tracks:321").as_deref(),
            Some("soundcloud:tracks:321")
        );
        assert!(decode_track_urn("soundcloud%3Atracks%3Abad").is_none());
    }

    #[test]
    fn only_https_urls_with_a_host_are_accepted() {
        assert!(is_https_stream_url("https://cdn.example/track.m3u8"));
        assert!(!is_https_stream_url("http://cdn.example/track.m3u8"));
        assert!(!is_https_stream_url("https:///track.m3u8"));
        assert!(!is_https_stream_url("https://"));
        assert!(!is_https_stream_url("https://cdn.example/a b.m3u8"));
    }
}
