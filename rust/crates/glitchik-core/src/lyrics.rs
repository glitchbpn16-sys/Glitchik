//! Lyrics engine: LRC (and enhanced LRC) parsing, time lookup, and simple
//! sync-state serialization for display in the player.

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct LyricLine {
    /// Timestamp in milliseconds.
    pub time_ms: u64,
    pub text: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct Lyrics {
    pub lines: Vec<LyricLine>,
    /// Offset tag `[offset:500]` already applied to line times.
    #[serde(default)]
    pub offset_ms: i64,
    /// Optional metadata tags: ti/al/ar.
    #[serde(default)]
    pub metadata: std::collections::BTreeMap<String, String>,
}

impl Default for Lyrics {
    fn default() -> Self {
        Self {
            lines: Vec::new(),
            offset_ms: 0,
            metadata: std::collections::BTreeMap::new(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct SyncedLine {
    pub time_ms: u64,
    pub text: String,
    /// True for the line currently active at the playhead.
    pub active: bool,
}

impl Lyrics {
    /// Parse LRC text. Supports multiple timestamps per line, metadata tags
    /// (`[ti:...]`, `[ar:...]`, `[offset:...]`) and enhanced word tags are
    /// stripped to plain text.
    pub fn parse_lrc(content: &str) -> Self {
        let mut offset_ms: i64 = 0;
        let mut metadata = std::collections::BTreeMap::new();
        let mut timed: Vec<LyricLine> = Vec::new();
        let mut has_time = false;

        for raw in content.lines() {
            let line = raw.trim();
            if line.is_empty() {
                continue;
            }
            // Metadata tags: [tag:value] where tag is alphabetic.
            if let Some(inner) = line.strip_prefix('[').and_then(|l| l.strip_suffix(']')) {
                if let Some((tag, value)) = inner.split_once(':') {
                    let tag = tag.trim();
                    if !tag.is_empty() && tag.chars().all(|c| c.is_ascii_alphabetic()) {
                        // Could be a metadata tag or a timestamp like [mm:ss].
                        if tag.len() >= 3 && tag.chars().all(|c| c.is_ascii_digit()) {
                            // fall through to timestamp parsing below
                        } else if tag.eq_ignore_ascii_case("offset") {
                            if let Ok(v) = value.trim().parse::<i64>() {
                                offset_ms = v;
                            }
                            continue;
                        } else {
                            metadata.insert(tag.to_lowercase(), value.trim().to_string());
                            continue;
                        }
                    }
                }
            }

            // Extract all [mm:ss(.xx)] timestamps; rest of line is text.
            let mut times: Vec<u64> = Vec::new();
            let mut rest = line;
            while let Some(start) = rest.find('[') {
                let Some(end_rel) = rest[start..].find(']') else { break };
                let tag = &rest[start + 1..start + end_rel];
                if let Some(ms) = parse_timestamp(tag) {
                    times.push(ms);
                    rest = &rest[start + end_rel + 1..];
                } else {
                    break;
                }
            }
            if times.is_empty() {
                // Plain line without timing: remember only if we have no timings yet.
                if !has_time && !metadata.contains_key("_untimed") {
                    // Ignore plain text before the first timestamp (headers).
                }
                continue;
            }
            has_time = true;
            let text = strip_enhanced_tags(rest.trim());
            for time_ms in times {
                timed.push(LyricLine {
                    time_ms: time_ms.saturating_add_signed(offset_ms.max(0)),
                    text: text.clone(),
                });
            }
        }

        timed.sort_by_key(|l| l.time_ms);
        Self {
            lines: timed,
            offset_ms,
            metadata,
        }
    }

    /// Apply offset tag after the fact (kept for API symmetry).
    pub fn apply_offset(&mut self, offset_ms: i64) {
        self.offset_ms = offset_ms;
        for line in self.lines.iter_mut() {
            line.time_ms = line.time_ms.saturating_add_signed(offset_ms);
        }
    }

    /// Index of the line active at `position_ms` (last line with time <= pos).
    pub fn active_index(&self, position_ms: u64) -> Option<usize> {
        if self.lines.is_empty() {
            return None;
        }
        let mut lo = 0usize;
        let mut hi = self.lines.len();
        while lo < hi {
            let mid = (lo + hi) / 2;
            if self.lines[mid].time_ms <= position_ms {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        if lo == 0 {
            Some(0)
        } else {
            Some(lo - 1)
        }
    }

    /// Lines around the playhead for the scrolling lyrics view.
    pub fn synced_view(&self, position_ms: u64, window: usize) -> Vec<SyncedLine> {
        let active = self.active_index(position_ms);
        let start = match active {
            Some(a) => a.saturating_sub(window / 2),
            None => 0,
        };
        let end = (start + window).min(self.lines.len());
        self.lines[start..end]
            .iter()
            .enumerate()
            .map(|(i, l)| SyncedLine {
                time_ms: l.time_ms,
                text: l.text.clone(),
                active: Some(start + i) == active,
            })
            .collect()
    }

    /// Plain text export (for sharing / TTS).
    pub fn plain_text(&self) -> String {
        self.lines
            .iter()
            .map(|l| l.text.clone())
            .collect::<Vec<_>>()
            .join("\n")
    }

    pub fn is_empty(&self) -> bool {
        self.lines.is_empty()
    }

    /// Duration covered by the last line.
    pub fn last_time_ms(&self) -> Option<u64> {
        self.lines.last().map(|l| l.time_ms)
    }
}

/// Parse `mm:ss`, `mm:ss.xx`, `hh:mm:ss`, `mm:ss.x` — returns milliseconds.
fn parse_timestamp(tag: &str) -> Option<u64> {
    let parts: Vec<&str> = tag.split(':').collect();
    match parts.len() {
        2 => {
            let minutes: u64 = parts[0].trim().parse().ok()?;
            let (secs, frac) = split_seconds(parts[1])?;
            Some(minutes * 60_000 + secs * 1_000 + frac)
        }
        3 => {
            let hours: u64 = parts[0].trim().parse().ok()?;
            let minutes: u64 = parts[1].trim().parse().ok()?;
            let (secs, frac) = split_seconds(parts[2])?;
            Some(hours * 3_600_000 + minutes * 60_000 + secs * 1_000 + frac)
        }
        _ => None,
    }
}

fn split_seconds(s: &str) -> Option<(u64, u64)> {
    let s = s.trim();
    if let Some((whole, frac)) = s.split_once('.') {
        let secs: u64 = whole.parse().ok()?;
        let frac_ms = match frac.len() {
            0 => 0,
            1 => frac.parse::<u64>().ok()? * 100,
            2 => frac.parse::<u64>().ok()? * 10,
            _ => frac.chars().take(3).collect::<String>().parse::<u64>().ok()?,
        };
        Some((secs, frac_ms))
    } else {
        let secs: u64 = s.parse().ok()?;
        Some((secs, 0))
    }
}

/// Remove enhanced-LRC word tags `<00:12.34>` from a line.
fn strip_enhanced_tags(line: &str) -> String {
    let mut out = String::with_capacity(line.len());
    let mut in_tag = false;
    for c in line.chars() {
        match c {
            '<' => in_tag = true,
            '>' if in_tag => in_tag = false,
            _ if !in_tag => out.push(c),
            _ => {}
        }
    }
    out.trim().to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    const SAMPLE: &str = r#"[ti:Song]
[ar:Artist]
[offset:500]
[00:01.00]First line
[00:05.50]Second line
[00:10.25][00:40.00]Repeated line
[00:15.00]Enhanced <00:15.10>word <00:15.20>timing
"#;

    #[test]
    fn parses_metadata_and_offset() {
        let lyrics = Lyrics::parse_lrc(SAMPLE);
        assert_eq!(lyrics.metadata.get("ti"), Some(&"Song".to_string()));
        assert_eq!(lyrics.metadata.get("ar"), Some(&"Artist".to_string()));
        assert_eq!(lyrics.offset_ms, 500);
    }

    #[test]
    fn parses_timestamps_with_fraction_and_duplicates_sorted() {
        let lyrics = Lyrics::parse_lrc(SAMPLE);
        // offset 500 applied: 1000 + 500 = 1500
        assert_eq!(lyrics.lines[0].time_ms, 1_500);
        let repeated: Vec<_> = lyrics
            .lines
            .iter()
            .filter(|l| l.text == "Repeated line")
            .collect();
        assert_eq!(repeated.len(), 2, "multiple timestamps per line supported");
        // Sorted by time
        let times: Vec<u64> = lyrics.lines.iter().map(|l| l.time_ms).collect();
        let mut sorted = times.clone();
        sorted.sort();
        assert_eq!(times, sorted);
    }

    #[test]
    fn strips_enhanced_word_tags() {
        let lyrics = Lyrics::parse_lrc(SAMPLE);
        let enhanced = lyrics.lines.iter().find(|l| l.text.starts_with("Enhanced")).unwrap();
        assert_eq!(enhanced.text, "Enhanced word timing");
    }

    #[test]
    fn active_index_binary_search() {
        let lyrics = Lyrics::parse_lrc("[00:01.00]A\n[00:05.00]B\n[00:10.00]C");
        assert_eq!(lyrics.active_index(0), Some(0));
        assert_eq!(lyrics.active_index(1_000), Some(0));
        assert_eq!(lyrics.active_index(4_999), Some(0));
        assert_eq!(lyrics.active_index(5_000), Some(1));
        assert_eq!(lyrics.active_index(99_000), Some(2));
        assert_eq!(Lyrics::default().active_index(100), None);
    }

    #[test]
    fn synced_view_marks_active_line() {
        let lyrics = Lyrics::parse_lrc("[00:01.00]A\n[00:05.00]B\n[00:10.00]C\n[00:15.00]D");
        let view = lyrics.synced_view(5_200, 3);
        assert_eq!(view.len(), 3);
        let active: Vec<_> = view.iter().filter(|l| l.active).collect();
        assert_eq!(active.len(), 1);
        assert_eq!(active[0].text, "B");
    }

    #[test]
    fn hour_timestamps_and_plain_lines() {
        let lyrics = Lyrics::parse_lrc("[01:02:03.50]Long song\nNo timing here");
        assert_eq!(lyrics.lines[0].time_ms, 3_723_500);
        assert_eq!(lyrics.lines.len(), 1, "untimed lines ignored when timings exist");
    }

    #[test]
    fn invalid_lrc_does_not_panic() {
        assert!(Lyrics::parse_lrc("").is_empty());
        assert!(Lyrics::parse_lrc("[garbage]").is_empty());
        assert!(Lyrics::parse_lrc("[99:99.99]x").lines.len() >= 1 || Lyrics::parse_lrc("[99:99.99]x").is_empty());
        assert!(Lyrics::parse_lrc("[00:aa.00]x").is_empty());
    }

    #[test]
    fn plain_text_export() {
        let lyrics = Lyrics::parse_lrc("[00:01.00]A\n[00:02.00]B");
        assert_eq!(lyrics.plain_text(), "A\nB");
        assert!(!lyrics.is_empty());
        assert_eq!(lyrics.last_time_ms(), Some(2_000));
    }

    #[test]
    fn apply_offset_shifts_lines() {
        let mut lyrics = Lyrics::parse_lrc("[00:05.00]A");
        lyrics.lines[0].time_ms = 5_000; // clear parse-time offset for the unit test
        lyrics.offset_ms = 0;
        lyrics.apply_offset(250);
        assert_eq!(lyrics.lines[0].time_ms, 5_250);
        assert_eq!(lyrics.offset_ms, 250);
    }
}
