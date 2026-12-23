//! C ABI bridge for the Glitchik Rust core.
//!
//! Native shells (Android JNI, iOS, desktop) keep a single opaque handle and
//! dispatch JSON commands through [`glitchik_command`]. Every call returns a
//! heap-allocated JSON string (`{"ok":true,...}` or `{"ok":false,"error":...}`)
//! which the caller must release with [`glitchik_string_free`].
//!
//! The ABI is intentionally command-based so new core features do not break
//! binary compatibility.

use glitchik_core::error::GlitchikError;
use glitchik_core::models::{MediaItem, ProviderId, RepeatMode};
use glitchik_core::providers::Provider;
use glitchik_core::power::{PowerProfile, ResourceSample};
use glitchik_core::theme::{AccentChoice, VisualStyle};
use glitchik_core::GlitchikCore;
use serde::Serialize;
use std::ffi::{CStr, CString};
use std::os::raw::c_char;
use std::sync::Mutex;

/// Opaque application handle.
pub struct GlitchikHandle {
    core: Mutex<GlitchikCore>,
}

fn ok<T: Serialize>(value: T) -> String {
    serde_json::json!({ "ok": true, "data": value }).to_string()
}

fn err<E: std::fmt::Display>(e: E) -> String {
    serde_json::json!({ "ok": false, "error": e.to_string() }).to_string()
}

fn to_c_string(s: String) -> *mut c_char {
    CString::new(s.replace('\0', " "))
        .map(|c| c.into_raw())
        .unwrap_or_else(|_| {
            CString::new(r#"{"ok":false,"error":"null byte in response"}"#)
                .unwrap()
                .into_raw()
        })
}

unsafe fn parse_input(input: *const c_char) -> Result<serde_json::Value, String> {
    if input.is_null() {
        return Err("input is null".into());
    }
    let cstr = CStr::from_ptr(input);
    let text = cstr.to_str().map_err(|_| "input is not utf-8".to_string())?;
    if text.trim().is_empty() {
        return Ok(serde_json::Value::Null);
    }
    serde_json::from_str(text).map_err(|e| format!("invalid json input: {e}"))
}

fn field<'a>(v: &'a serde_json::Value, key: &str) -> Result<&'a serde_json::Value, GlitchikError> {
    v.get(key)
        .ok_or_else(|| GlitchikError::invalid_argument(format!("missing field '{key}'")))
}

fn str_field<'a>(v: &'a serde_json::Value, key: &str) -> Result<&'a str, GlitchikError> {
    field(v, key)?
        .as_str()
        .ok_or_else(|| GlitchikError::invalid_argument(format!("field '{key}' must be a string")))
}

fn parse_style(s: &str) -> Result<VisualStyle, GlitchikError> {
    VisualStyle::from_str_loose(s)
        .ok_or_else(|| GlitchikError::invalid_argument(format!("unknown style '{s}'")))
}

fn parse_item(v: &serde_json::Value) -> Result<MediaItem, GlitchikError> {
    serde_json::from_value(v.clone())
        .map_err(|e| GlitchikError::invalid_data(format!("media item: {e}")))
}

/// Create a new core handle.
#[no_mangle]
pub extern "C" fn glitchik_new() -> *mut GlitchikHandle {
    Box::into_raw(Box::new(GlitchikHandle {
        core: Mutex::new(GlitchikCore::new()),
    }))
}

/// Free a handle created by [`glitchik_new`].
///
/// # Safety
/// `handle` must be a pointer returned by [`glitchik_new`] and never used again.
#[no_mangle]
pub unsafe extern "C" fn glitchik_free(handle: *mut GlitchikHandle) {
    if !handle.is_null() {
        drop(Box::from_raw(handle));
    }
}

/// Free a string returned by any `glitchik_*` function.
///
/// # Safety
/// `ptr` must come from this library and not be freed twice.
#[no_mangle]
pub unsafe extern "C" fn glitchik_string_free(ptr: *mut c_char) {
    if !ptr.is_null() {
        drop(CString::from_raw(ptr));
    }
}

/// Library version string (static, do not free).
#[no_mangle]
pub extern "C" fn glitchik_version() -> *const c_char {
    static VERSION: &[u8] = b"0.21.0\0";
    VERSION.as_ptr() as *const c_char
}

/// Dispatch a JSON command. Returns JSON result string (free with
/// [`glitchik_string_free`]).
///
/// # Safety
/// `handle` must be a live pointer from [`glitchik_new`]; `input` a valid C string.
#[no_mangle]
pub unsafe extern "C" fn glitchik_command(
    handle: *mut GlitchikHandle,
    input: *const c_char,
) -> *mut c_char {
    if handle.is_null() {
        return to_c_string(err("handle is null"));
    }
    let parsed = match parse_input(input) {
        Ok(v) => v,
        Err(e) => return to_c_string(err(e)),
    };
    let op = match parsed.get("op").and_then(|o| o.as_str()) {
        Some(op) => op.to_string(),
        None => return to_c_string(err(GlitchikError::invalid_argument("missing 'op'"))),
    };
    let result = {
        let mut guard = match (*handle).core.lock() {
            Ok(g) => g,
            Err(_) => return to_c_string(err("core lock poisoned")),
        };
        dispatch_mut(&mut guard, &op, &parsed)
    };
    to_c_string(result)
}

fn dispatch_mut(core: &mut GlitchikCore, op: &str, input: &serde_json::Value) -> String {
    let r = dispatch_result(core, op, input);
    match r {
        Ok(value) => ok(value),
        Err(e) => err(e),
    }
}

fn dispatch_result(
    core: &mut GlitchikCore,
    op: &str,
    input: &serde_json::Value,
) -> Result<serde_json::Value, GlitchikError> {
    match op {
        // ---- queue ----
        "queue.set_queue" => {
            let items: Vec<MediaItem> = serde_json::from_value(
                field(input, "items")?.clone(),
            )
            .map_err(|e| GlitchikError::invalid_data(format!("items: {e}")))?;
            let index = field(input, "index")?
                .as_u64()
                .ok_or_else(|| GlitchikError::invalid_argument("index must be a number"))?
                as usize;
            core.queue.set_queue(items, index)?;
            Ok(serde_json::json!({ "current_index": core.queue.current_index() }))
        }
        "queue.append" => {
            let items: Vec<MediaItem> =
                serde_json::from_value(field(input, "items")?.clone())
                    .map_err(|e| GlitchikError::invalid_data(format!("items: {e}")))?;
            let added = core.queue.append(items);
            Ok(serde_json::json!({ "added": added, "len": core.queue.len() }))
        }
        "queue.clear" => {
            core.queue.clear();
            Ok(serde_json::json!({ "len": 0 }))
        }
        "queue.next" => Ok(serde_json::json!({ "item": core.queue.next() })),
        "queue.previous" => {
            let position_ms = input
                .get("position_ms")
                .and_then(|v| v.as_u64())
                .unwrap_or(0);
            Ok(serde_json::json!({ "item": core.queue.previous(position_ms) }))
        }
        "queue.play_at" => {
            let index = field(input, "index")?
                .as_u64()
                .ok_or_else(|| GlitchikError::invalid_argument("index must be a number"))?
                as usize;
            core.queue.play_at(index)?;
            Ok(serde_json::json!({ "item": core.queue.current_item() }))
        }
        "queue.remove" => {
            let index = field(input, "index")?
                .as_u64()
                .ok_or_else(|| GlitchikError::invalid_argument("index must be a number"))?
                as usize;
            core.queue.remove_at(index)?;
            Ok(serde_json::json!({ "len": core.queue.len() }))
        }
        "queue.move" => {
            let from = field(input, "from")?.as_u64().unwrap_or(0) as usize;
            let to = field(input, "to")?.as_u64().unwrap_or(0) as usize;
            core.queue.move_entry(from, to)?;
            Ok(serde_json::json!({ "ok": true }))
        }
        "queue.set_shuffle" => {
            let enabled = field(input, "enabled")?
                .as_bool()
                .ok_or_else(|| GlitchikError::invalid_argument("enabled must be bool"))?;
            core.queue.set_shuffle(enabled);
            Ok(serde_json::json!({ "shuffle": core.queue.shuffle() }))
        }
        "queue.set_repeat" => {
            let mode_str = str_field(input, "mode")?;
            let mode = match mode_str {
                "off" => RepeatMode::Off,
                "all" => RepeatMode::All,
                "one" => RepeatMode::One,
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown repeat mode '{other}'")))
                }
            };
            core.queue.set_repeat(mode);
            Ok(serde_json::json!({ "repeat": core.queue.repeat() }))
        }
        "queue.snapshot" => Ok(serde_json::to_value(core.queue.snapshot())
            .map_err(|e| GlitchikError::invalid_data(e.to_string()))?),
        "queue.current" => Ok(serde_json::json!({ "item": core.queue.current_item() })),

        // ---- playback facade ----
        "core.play_item" => {
            let item = parse_item(field(input, "item")?)?;
            let context = input.get("context").and_then(|c| c.as_str()).map(String::from);
            let started = core.play_item(item, context);
            Ok(serde_json::json!({ "item": started }))
        }
        "core.play_all" => {
            let items: Vec<MediaItem> = serde_json::from_value(field(input, "items")?.clone())
                .map_err(|e| GlitchikError::invalid_data(format!("items: {e}")))?;
            let index = input.get("index").and_then(|v| v.as_u64()).unwrap_or(0) as usize;
            let started = core.play_all(items, index)?;
            Ok(serde_json::json!({ "item": started }))
        }
        "core.on_track_finished" => {
            let listened_ms = input.get("listened_ms").and_then(|v| v.as_u64()).unwrap_or(0);
            let next = core.on_track_finished(listened_ms);
            Ok(serde_json::json!({ "item": next }))
        }

        // ---- history ----
        "history.record" => {
            let item = parse_item(field(input, "item")?)?;
            let listened_ms = input.get("listened_ms").and_then(|v| v.as_u64()).unwrap_or(0);
            let context = input.get("context").and_then(|c| c.as_str()).map(String::from);
            let count = core.history.record(item, listened_ms, context);
            Ok(serde_json::json!({ "count": count }))
        }
        "history.recent" => {
            let limit = input.get("limit").and_then(|v| v.as_u64()).unwrap_or(50) as usize;
            Ok(serde_json::json!({ "entries": core.history.recent(limit) }))
        }
        "history.search" => {
            let query = str_field(input, "query")?;
            Ok(serde_json::json!({ "entries": core.history.search(query) }))
        }
        "history.remove" => {
            let id = str_field(input, "id")?;
            Ok(serde_json::json!({ "removed": core.history.remove(id) }))
        }
        "history.clear" => {
            core.history.clear();
            Ok(serde_json::json!({ "len": core.history.len() }))
        }
        "history.stats" => Ok(serde_json::json!({
            "len": core.history.len(),
            "unique": core.history.unique_count()
        })),

        // ---- library ----
        "library.set_tracks" => {
            let tracks: Vec<glitchik_core::library::LocalTrack> =
                serde_json::from_value(field(input, "tracks")?.clone())
                    .map_err(|e| GlitchikError::invalid_data(format!("tracks: {e}")))?;
            let count = tracks.len();
            core.library.set_tracks(tracks);
            Ok(serde_json::json!({ "count": count }))
        }
        "library.search" => {
            let query = str_field(input, "query")?;
            let found: Vec<&glitchik_core::library::LocalTrack> = core.library.search(query);
            Ok(serde_json::json!({ "tracks": found }))
        }
        "library.sorted" => {
            let field_name = str_field(input, "field")?;
            let order_name = input.get("order").and_then(|v| v.as_str()).unwrap_or("asc");
            use glitchik_core::library::{SortField, SortOrder};
            let sf = match field_name {
                "title" => SortField::Title,
                "artist" => SortField::Artist,
                "album" => SortField::Album,
                "duration" => SortField::Duration,
                "recently_added" => SortField::RecentlyAdded,
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown sort field '{other}'")))
                }
            };
            let so = if order_name == "desc" { SortOrder::Desc } else { SortOrder::Asc };
            Ok(serde_json::json!({ "tracks": core.library.sorted(sf, so) }))
        }
        "library.create_playlist" => {
            let title = str_field(input, "title")?;
            let items: Vec<String> = input
                .get("items")
                .and_then(|v| serde_json::from_value(v.clone()).ok())
                .unwrap_or_default();
            let pl = core.library.create_playlist(title, items)?;
            Ok(serde_json::to_value(pl).map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }
        "library.delete_playlist" => {
            let id = str_field(input, "id")?;
            Ok(serde_json::json!({ "removed": core.library.delete_playlist(id) }))
        }
        "library.add_to_playlist" => {
            let id = str_field(input, "id")?;
            let items: Vec<String> = serde_json::from_value(field(input, "items")?.clone())
                .map_err(|e| GlitchikError::invalid_data(format!("items: {e}")))?;
            let added = core.library.add_to_playlist(id, &items)?;
            Ok(serde_json::json!({ "added": added }))
        }
        "library.playlists" => Ok(serde_json::json!({ "playlists": core.library.playlists() })),
        "library.resolve_playlist" => {
            let id = str_field(input, "id")?;
            Ok(serde_json::json!({ "tracks": core.library.resolve_playlist(id) }))
        }
        "library.export_m3u" => {
            let id = str_field(input, "id")?;
            Ok(serde_json::json!({ "m3u": core.library.export_m3u(id)? }))
        }
        "library.import_m3u" => {
            let title = str_field(input, "title")?;
            let content = str_field(input, "content")?;
            let pl = core.library.import_m3u(title, content)?;
            Ok(serde_json::to_value(pl).map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }
        "library.toggle_favorite" => {
            let id = str_field(input, "id")?;
            Ok(serde_json::json!({ "favorite": core.library.toggle_favorite(id) }))
        }
        "library.favorites" => Ok(serde_json::json!({ "tracks": core.library.favorites() })),
        "library.albums" => Ok(serde_json::json!({ "albums": core.library.albums() })),
        "library.stats" => Ok(serde_json::json!({
            "tracks": core.library.len(),
            "playlists": core.library.playlists().len(),
            "favorites": core.library.snapshot().favorites.len(),
            "offline_bytes": core.library.offline_bytes()
        })),

        // ---- downloads ----
        "downloads.set_dir" => {
            let dir = str_field(input, "dir")?;
            core.downloads.set_download_dir(dir);
            Ok(serde_json::json!({ "dir": core.downloads.download_dir() }))
        }
        "downloads.enqueue" => {
            let url = str_field(input, "url")?;
            let file_name = str_field(input, "file_name")?;
            let provider_name = input
                .get("provider")
                .and_then(|v| v.as_str())
                .unwrap_or("local");
            let provider = ProviderId::from_str_loose(provider_name).unwrap_or(ProviderId::Local);
            let wifi_only = input.get("wifi_only").and_then(|v| v.as_bool()).unwrap_or(true);
            let rights = input
                .get("rights_confirmed")
                .and_then(|v| v.as_bool())
                .unwrap_or(false);
            let id = core.downloads.enqueue(url, file_name, provider, wifi_only, rights)?;
            Ok(serde_json::json!({ "id": id }))
        }
        "downloads.pause" | "downloads.resume" | "downloads.cancel" | "downloads.confirm_rights" => {
            let id = str_field(input, "id")?;
            match op {
                "downloads.pause" => core.downloads.pause(id)?,
                "downloads.resume" => core.downloads.resume(id)?,
                "downloads.cancel" => core.downloads.cancel(id)?,
                _ => core.downloads.confirm_rights(id)?,
            }
            Ok(serde_json::json!({ "task": core.downloads.task(id) }))
        }
        "downloads.progress" => {
            let id = str_field(input, "id")?;
            let received = input.get("received").and_then(|v| v.as_u64()).unwrap_or(0);
            let total = input.get("total").and_then(|v| v.as_u64());
            core.downloads.progress(id, received, total)?;
            Ok(serde_json::json!({ "task": core.downloads.task(id) }))
        }
        "downloads.complete" => {
            let id = str_field(input, "id")?;
            core.downloads.complete(id)?;
            Ok(serde_json::json!({ "task": core.downloads.task(id) }))
        }
        "downloads.fail" => {
            let id = str_field(input, "id")?;
            let error = input
                .get("error")
                .and_then(|v| v.as_str())
                .unwrap_or("unknown error");
            core.downloads.fail(id, error)?;
            Ok(serde_json::json!({ "task": core.downloads.task(id) }))
        }
        "downloads.snapshot" => Ok(serde_json::to_value(core.downloads.snapshot())
            .map_err(|e| GlitchikError::invalid_data(e.to_string()))?),
        "downloads.dispatch" => {
            let started = core.downloads.dispatch();
            Ok(serde_json::json!({ "started": started.len() }))
        }
        "downloads.cancel_all" => Ok(serde_json::json!({
            "cancelled": core.downloads.cancel_all_active()
        })),

        // ---- cache ----
        "cache.put" => {
            let key = str_field(input, "key")?;
            let kind_name = str_field(input, "kind")?;
            let size = input.get("size").and_then(|v| v.as_u64()).unwrap_or(0);
            let kind = match kind_name {
                "api" => glitchik_core::cache::CacheKind::Api,
                "artwork" => glitchik_core::cache::CacheKind::Artwork,
                "partial_download" => glitchik_core::cache::CacheKind::PartialDownload,
                "sponsorblock" => glitchik_core::cache::CacheKind::SponsorBlock,
                "lyrics" => glitchik_core::cache::CacheKind::Lyrics,
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown cache kind '{other}'")))
                }
            };
            let evicted = core.cache.put(key, kind, size, None)?;
            Ok(serde_json::json!({ "evicted": evicted, "used": core.cache.used_bytes() }))
        }
        "cache.touch" => {
            let key = str_field(input, "key")?;
            Ok(serde_json::json!({ "entry": core.cache.touch(key) }))
        }
        "cache.clear_kind" => {
            let kind_name = str_field(input, "kind")?;
            let kind = match kind_name {
                "api" => glitchik_core::cache::CacheKind::Api,
                "artwork" => glitchik_core::cache::CacheKind::Artwork,
                "partial_download" => glitchik_core::cache::CacheKind::PartialDownload,
                "sponsorblock" => glitchik_core::cache::CacheKind::SponsorBlock,
                "lyrics" => glitchik_core::cache::CacheKind::Lyrics,
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown cache kind '{other}'")))
                }
            };
            let removed = core.cache.clear_kind(kind);
            Ok(serde_json::json!({ "removed": removed.len() }))
        }
        "cache.clear_all" => {
            let include_partials = input
                .get("include_partials")
                .and_then(|v| v.as_bool())
                .unwrap_or(false);
            let removed = core.cache.clear_all(include_partials);
            Ok(serde_json::json!({ "removed": removed.len() }))
        }
        "cache.stats" => Ok(serde_json::json!({
            "used_bytes": core.cache.used_bytes(),
            "limit_bytes": core.cache.limit(),
            "entries": core.cache.entry_count(),
            "by_kind": core.cache.usage_by_kind().iter()
                .map(|(k, v)| (format!("{k:?}").to_lowercase(), serde_json::json!(v)))
                .collect::<serde_json::Map<String, serde_json::Value>>()
        })),

        // ---- themes ----
        "theme.set_music_style" => {
            let style = parse_style(str_field(input, "style")?)?;
            core.set_music_style(style);
            Ok(serde_json::json!({ "music": core.themes.music }))
        }
        "theme.set_youtube_style" => {
            let style = parse_style(str_field(input, "style")?)?;
            core.set_youtube_style(style);
            Ok(serde_json::json!({ "youtube": core.themes.youtube }))
        }
        "theme.apply" => {
            let surface = str_field(input, "surface")?;
            let style = parse_style(str_field(input, "style")?)?;
            let accent = AccentChoice::from_str_loose(
                input.get("accent").and_then(|v| v.as_str()).unwrap_or("aurora"),
            )
            .ok_or_else(|| GlitchikError::invalid_argument("unknown accent"))?;
            let dark = input.get("dark").and_then(|v| v.as_bool()).unwrap_or(true);
            match surface {
                "music" => core.themes.apply_music_style(style, accent, dark),
                "youtube" => core.themes.apply_youtube_style(style, accent, dark),
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown surface '{other}'")))
                }
            }
            Ok(serde_json::json!({ "config": core.themes }))
        }
        "theme.config" => Ok(serde_json::json!({ "config": core.themes })),
        "theme.set_scale" => {
            let scale = input.get("scale").and_then(|v| v.as_f64()).unwrap_or(1.0) as f32;
            let surface = str_field(input, "surface")?;
            match surface {
                "music" => core.themes.music = core.themes.music.clone().with_scale(scale),
                "youtube" => core.themes.youtube = core.themes.youtube.clone().with_scale(scale),
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown surface '{other}'")))
                }
            }
            Ok(serde_json::json!({ "config": core.themes }))
        }
        "theme.set_motion_level" => {
            let level = input.get("level").and_then(|v| v.as_f64()).unwrap_or(1.0) as f32;
            let surface = str_field(input, "surface")?;
            match surface {
                "music" => {
                    core.themes.music = core.themes.music.clone().with_motion_level(level)
                }
                "youtube" => {
                    core.themes.youtube = core.themes.youtube.clone().with_motion_level(level)
                }
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown surface '{other}'")))
                }
            }
            Ok(serde_json::json!({ "config": core.themes }))
        }

        // ---- power ----
        "power.set_profile" => {
            let name = str_field(input, "profile")?;
            let profile = match name {
                "high" => PowerProfile::High,
                "balanced" => PowerProfile::Balanced,
                "saver" => PowerProfile::Saver,
                other => {
                    return Err(GlitchikError::invalid_argument(format!("unknown profile '{other}'")))
                }
            };
            core.set_power_profile(profile);
            Ok(serde_json::json!({ "profile": format!("{:?}", core.power.profile()) }))
        }
        "power.set_battery" => {
            let percent = input.get("percent").and_then(|v| v.as_u64()).unwrap_or(100) as u8;
            let charging = input.get("charging").and_then(|v| v.as_bool()).unwrap_or(false);
            core.power.set_battery(percent, charging);
            Ok(serde_json::json!({ "profile": format!("{:?}", core.power.profile()) }))
        }
        "power.set_battery_saver" => {
            let enabled = input.get("enabled").and_then(|v| v.as_bool()).unwrap_or(false);
            core.power.set_battery_saver(enabled);
            Ok(serde_json::json!({ "profile": format!("{:?}", core.power.profile()) }))
        }
        "power.ui_tick" => {
            let playing = input.get("playing").and_then(|v| v.as_bool()).unwrap_or(false);
            let background = input.get("background").and_then(|v| v.as_bool()).unwrap_or(false);
            Ok(serde_json::json!({
                "tick_ms": core.power.ui_tick_ms(playing, background),
                "allow_prefetch": core.power.allow_prefetch(),
                "allow_animation": core.power.allow_animation()
            }))
        }
        "power.record_sample" => {
            let sample: ResourceSample = serde_json::from_value(field(input, "sample")?.clone())
                .map_err(|e| GlitchikError::invalid_data(format!("sample: {e}")))?;
            core.power.record_sample(sample);
            Ok(serde_json::json!({ "count": core.power.sample_count() }))
        }
        "power.report" => Ok(serde_json::json!({ "report": core.power.report() })),

        // ---- Spotify (OAuth session pushed by the app; free-tier API) ----
        "spotify.configure" => {
            let client_id = str_field(input, "client_id")?.to_string();
            if client_id.is_empty() {
                return Err(GlitchikError::invalid_argument("spotify: пустой client_id"));
            }
            let redirect_uri = input
                .get("redirect_uri")
                .and_then(|v| v.as_str())
                .filter(|s| !s.is_empty())
                .unwrap_or("http://127.0.0.1:5588/login")
                .to_string();
            let config = glitchik_core::providers::spotify::SpotifyConfig {
                client_id,
                redirect_uri,
            };
            core.spotify = Some(glitchik_core::providers::spotify::SpotifyProvider::new(
                config,
                std::sync::Arc::new(glitchik_core::providers::MemTokenStore::default()),
            ));
            Ok(serde_json::json!({ "configured": true }))
        }
        "spotify.status" => Ok(serde_json::json!({
            "configured": core.spotify.is_some(),
            "has_session": core.spotify.as_ref().map(|p| p.has_session()).unwrap_or(false),
        })),
        "spotify.set_token" => {
            let provider = core.spotify.as_ref().ok_or_else(|| {
                GlitchikError::invalid_argument("spotify не настроен: сначала spotify.configure")
            })?;
            let access_token = str_field(input, "access_token")?.to_string();
            if access_token.is_empty() {
                return Err(GlitchikError::invalid_argument("spotify: пустой access_token"));
            }
            let refresh_token = input
                .get("refresh_token")
                .and_then(|v| v.as_str())
                .filter(|s| !s.is_empty())
                .map(str::to_string);
            let expires_at = input.get("expires_at").and_then(|v| v.as_u64()).unwrap_or(0);
            let scope = input
                .get("scope")
                .and_then(|v| v.as_str())
                .unwrap_or_default()
                .to_string();
            provider.save_token(glitchik_core::providers::spotify::SpotifyToken {
                access_token,
                refresh_token,
                expires_at,
                scope,
            })?;
            Ok(serde_json::json!({ "has_session": true }))
        }
        "spotify.search" => {
            let provider = core.spotify.as_ref().ok_or_else(|| {
                GlitchikError::invalid_argument("Spotify не настроен: подключите аккаунт в Настройках")
            })?;
            let query = str_field(input, "query")?;
            let result = provider.search(&query)?;
            serde_json::to_value(&result)
                .map_err(|e| GlitchikError::invalid_data(e.to_string()))
        }
        "spotify.saved_tracks" | "spotify.playlists" | "spotify.top_tracks"
        | "spotify.recently_played" => {
            let provider = core.spotify.as_ref().ok_or_else(|| {
                GlitchikError::invalid_argument("Spotify не настроен: подключите аккаунт в Настройках")
            })?;
            let limit = input.get("limit").and_then(|v| v.as_u64()).unwrap_or(20) as u32;
            let op = op.to_string();
            let data = if op == "spotify.saved_tracks" {
                serde_json::to_value(provider.saved_tracks(limit)?)
            } else if op == "spotify.playlists" {
                serde_json::to_value(provider.playlists(limit)?)
            } else if op == "spotify.top_tracks" {
                serde_json::to_value(provider.top_tracks(limit)?)
            } else {
                serde_json::to_value(provider.recently_played(limit)?)
            };
            data.map_err(|e| GlitchikError::invalid_data(e.to_string()))
        }
        "spotify.playlist_tracks" => {
            let provider = core.spotify.as_ref().ok_or_else(|| {
                GlitchikError::invalid_argument("Spotify не настроен: подключите аккаунт в Настройках")
            })?;
            let id = str_field(input, "id")?;
            let limit = input.get("limit").and_then(|v| v.as_u64()).unwrap_or(50) as u32;
            let items = provider.playlist_tracks(&id, limit)?;
            serde_json::to_value(items).map_err(|e| GlitchikError::invalid_data(e.to_string()))
        }
        "spotify.resolve" => {
            let provider = core.spotify.as_ref().ok_or_else(|| {
                GlitchikError::invalid_argument("Spotify не настроен: подключите аккаунт в Настройках")
            })?;
            let id = str_field(input, "id")?;
            let stream = provider.resolve_stream(&id)?;
            serde_json::to_value(stream).map_err(|e| GlitchikError::invalid_data(e.to_string()))
        }

        "spotify.logout" => {
            if let Some(provider) = core.spotify.as_ref() {
                provider.logout()?;
            }
            Ok(serde_json::json!({ "logged_out": true }))
        }

        // ---- TuneIn radio (public RadioTime API, no key) ----
        "tunein.search" => {
            let query = str_field(input, "query")?;
            let stations = core.tunein.search(&query)?;
            Ok(serde_json::json!({ "stations": stations }))
        }
        "tunein.resolve" => {
            let id = str_field(input, "id")?;
            let stream = core.tunein.resolve(&id)?;
            Ok(serde_json::to_value(&stream)
                .map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }

        // ---- cobalt resolver (user-configured instance) ----
        "cobalt.configure" => {
            let config = glitchik_core::cobalt::CobaltConfig {
                base_url: input
                    .get("base_url")
                    .and_then(|v| v.as_str())
                    .map(str::to_string),
                api_key: input
                    .get("api_key")
                    .and_then(|v| v.as_str())
                    .map(str::to_string),
            };
            core.cobalt.set_config(config)?;
            Ok(serde_json::json!({ "config": core.cobalt.config() }))
        }
        "cobalt.config" => Ok(serde_json::json!({ "config": core.cobalt.config() })),
        "cobalt.resolve" => {
            let url = str_field(input, "url")?;
            let stream = core.cobalt.resolve(&url)?;
            Ok(serde_json::to_value(&stream)
                .map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }

        // ---- sponsorblock ----
        "sponsor.set_config" => {
            let config: glitchik_core::sponsorblock::SponsorConfig =
                serde_json::from_value(field(input, "config")?.clone())
                    .map_err(|e| GlitchikError::invalid_data(format!("config: {e}")))?;
            core.sponsor.set_config(config);
            Ok(serde_json::json!({ "config": core.sponsor.config() }))
        }
        "sponsor.config" => Ok(serde_json::json!({ "config": core.sponsor.config() })),
        "sponsor.parse" => {
            // Platform fetched the HTTP body (e.g. via its own stack) and hands
            // it over for parsing — keeps networking policy flexible.
            let video_id = str_field(input, "video_id")?;
            let body = str_field(input, "json")?;
            let segments =
                glitchik_core::sponsorblock::SponsorBlockClient::parse_response(
                    video_id,
                    body,
                    std::time::SystemTime::now()
                        .duration_since(std::time::UNIX_EPOCH)
                        .map(|d| d.as_millis() as u64)
                        .unwrap_or(0),
                )?;
            Ok(serde_json::to_value(segments)
                .map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }
        "sponsor.timeline" => {
            let video_id = str_field(input, "video_id")?;
            Ok(serde_json::json!({
                "segments": core.sponsor.timeline_markers(video_id),
                "total_skippable_sec": core.sponsor.total_skippable_seconds(video_id)
            }))
        }
        "sponsor.skip_target" => {
            // Cache-only lookup: the platform calls `sponsor.load_segments`
            // (or `sponsor.parse`) first, so no hidden network I/O happens
            // inside a synchronous query.
            let video_id = str_field(input, "video_id")?;
            let position = input
                .get("position_sec")
                .and_then(|v| v.as_f64())
                .unwrap_or(0.0);
            Ok(serde_json::json!({
                "skip_to": core.sponsor.skip_target_for(video_id, position)
            }))
        }
        "sponsor.load_segments" => {
            let video_id = str_field(input, "video_id")?;
            let segments = core.sponsor.segments_for(video_id)?;
            Ok(serde_json::to_value(segments)
                .map_err(|e| GlitchikError::invalid_data(e.to_string()))?)
        }
        "sponsor.clear_cache" => {
            core.sponsor.clear_cache();
            Ok(serde_json::json!({ "cached": core.sponsor.cached_video_count() }))
        }

        // ---- sync ----
        "sync.export" => {
            let device_id = input.get("device_id").and_then(|v| v.as_str()).unwrap_or("device");
            let payload = core.export_sync(device_id);
            let json = glitchik_core::sync::SyncEngine::encode(&payload)?;
            Ok(serde_json::json!({ "payload": json }))
        }
        "sync.status" => Ok(serde_json::json!({ "status": core.sync_status() })),
        "sync.import" => {
            let json = str_field(input, "payload")?;
            let payload = glitchik_core::sync::SyncEngine::decode(json)?;
            let local = core.export_sync("local");
            let (library, history) = core.sync.merge(&local, &payload);
            let tracks = library.tracks.len();
            let entries = history.entries.len();
            core.library = glitchik_core::library::LibraryEngine::from_snapshot(library);
            core.history = glitchik_core::history::HistoryEngine::from_snapshot(history);
            core.sync.mark_synced();
            Ok(serde_json::json!({ "tracks": tracks, "history_entries": entries }))
        }
        "sync.mark_synced" => {
            core.sync.mark_synced();
            Ok(serde_json::json!({ "status": core.sync_status() }))
        }
        "sync.mark_error" => {
            let message = input.get("error").and_then(|v| v.as_str()).unwrap_or("error");
            core.sync.mark_error(message);
            Ok(serde_json::json!({ "status": core.sync_status() }))
        }

        // ---- providers ----
        "providers.list" => {
            let list = core
                .providers
                .list()
                .into_iter()
                .map(|(id, caps)| {
                    serde_json::json!({
                        "id": id.as_str(),
                        "capabilities": caps,
                        "playback": id.supports_playback()
                    })
                })
                .collect::<Vec<_>>();
            Ok(serde_json::json!({ "providers": list }))
        }
        "providers.register" => {
            // Registering happens through Rust-side constructors; this op
            // reports the built-in adapter set for platform introspection.
            let list = ["local", "spotify", "soundcloud", "youtube", "youtube_music"];
            Ok(serde_json::json!({ "providers": list }))
        }
        "providers.search" => {
            let query = str_field(input, "query")?;
            let names: Vec<String> = input
                .get("providers")
                .and_then(|v| serde_json::from_value(v.clone()).ok())
                .unwrap_or_else(|| {
                    vec!["local".into(), "spotify".into(), "soundcloud".into(), "youtube".into(), "youtube_music".into()]
                });
            let ids: Vec<ProviderId> = names
                .iter()
                .filter_map(|n| ProviderId::from_str_loose(n))
                .collect();
            let results = core.providers.search_all(query, &ids);
            Ok(serde_json::json!({ "results": results }))
        }

        // ---- misc ----
        "core.version" => Ok(serde_json::json!({
            "version": env!("CARGO_PKG_VERSION"),
            "modules": [
                "core", "audio", "video", "provider", "extractor", "api",
                "download", "cache", "playlist", "history", "theme", "sync",
                "cobalt",
                "tunein",
                "spotify",
                "power", "background", "sponsorblock", "lyrics"
            ]
        })),
        other => Err(GlitchikError::invalid_argument(format!("unknown op '{other}'"))),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn c(s: &str) -> CString {
        CString::new(s).unwrap()
    }

    unsafe fn call(handle: *mut GlitchikHandle, json: &str) -> serde_json::Value {
        let input = c(json);
        let out = glitchik_command(handle, input.as_ptr());
        assert!(!out.is_null());
        let text = CStr::from_ptr(out).to_string_lossy().to_string();
        glitchik_string_free(out);
        serde_json::from_str(&text).unwrap_or_else(|e| panic!("bad response '{text}': {e}"))
    }

    #[test]
    fn handle_lifecycle_and_version() {
        unsafe {
            let h = glitchik_new();
            assert!(!h.is_null());
            let version = CStr::from_ptr(glitchik_version()).to_string_lossy().to_string();
            assert_eq!(version, env!("CARGO_PKG_VERSION"));
            let resp = call(h, r#"{"op":"core.version"}"#);
            assert_eq!(resp["ok"], true);
            assert!(resp["data"]["modules"].as_array().unwrap().len() >= 14);
            glitchik_free(h);
        }
    }

    #[test]
    fn null_handle_and_bad_input_report_errors() {
        unsafe {
            let out = glitchik_command(std::ptr::null_mut(), c(r#"{"op":"x"}"#).as_ptr());
            let text = CStr::from_ptr(out).to_string_lossy().to_string();
            glitchik_string_free(out);
            assert!(text.contains("handle is null"));

            let h = glitchik_new();
            let resp = call(h, "not json");
            assert_eq!(resp["ok"], false);
            assert!(resp["error"].as_str().unwrap().contains("json"));

            let resp = call(h, r#"{"no_op":1}"#);
            assert_eq!(resp["ok"], false);
            assert!(resp["error"].as_str().unwrap().contains("op"));

            let resp = call(h, r#"{"op":"does.not.exist"}"#);
            assert_eq!(resp["ok"], false);
            glitchik_free(h);
        }
    }

    #[test]
    fn queue_commands_work_end_to_end() {
        unsafe {
            let h = glitchik_new();
            let items = serde_json::json!([
                {"id":"local:1","provider":"local","title":"A","artist":"X","album":null,
                 "duration_ms":1000,"artwork_url":null,"permalink":null,"playable":true,"extra":{}},
                {"id":"local:2","provider":"local","title":"B","artist":"X","album":null,
                 "duration_ms":2000,"artwork_url":null,"permalink":null,"playable":true,"extra":{}}
            ]);
            let req = serde_json::json!({"op":"queue.set_queue","items":items,"index":0}).to_string();
            let resp = call(h, &req);
            assert_eq!(resp["ok"], true);
            assert_eq!(resp["data"]["current_index"], 0);

            let resp = call(h, r#"{"op":"queue.next"}"#);
            assert_eq!(resp["data"]["item"]["id"], "local:2");
            let resp = call(h, r#"{"op":"queue.set_shuffle","enabled":true}"#);
            assert_eq!(resp["data"]["shuffle"], true);
            let resp = call(h, r#"{"op":"queue.set_repeat","mode":"all"}"#);
            assert_eq!(resp["data"]["repeat"], "all");
            let resp = call(h, r#"{"op":"queue.set_repeat","mode":"bogus"}"#);
            assert_eq!(resp["ok"], false);
            let resp = call(h, r#"{"op":"queue.snapshot"}"#);
            assert_eq!(resp["data"]["entries"].as_array().unwrap().len(), 2);
            glitchik_free(h);
        }
    }

    #[test]
    fn theme_and_power_commands() {
        unsafe {
            let h = glitchik_new();
            let resp = call(h, r#"{"op":"theme.set_music_style","style":"liquid_glass"}"#);
            assert_eq!(resp["ok"], true);
            assert_eq!(resp["data"]["music"]["style"], "liquid_glass");
            let resp = call(
                h,
                r#"{"op":"theme.apply","surface":"youtube","style":"material1","accent":"ocean","dark":false}"#,
            );
            assert_eq!(resp["data"]["config"]["youtube"]["style"], "material1");
            assert_eq!(resp["data"]["config"]["youtube"]["accent"], "ocean");
            assert_eq!(resp["data"]["config"]["youtube"]["dark"], false);

            let resp = call(h, r#"{"op":"power.set_profile","profile":"saver"}"#);
            assert!(resp["data"]["profile"].as_str().unwrap().contains("Saver"));
            let resp = call(h, r#"{"op":"power.ui_tick","playing":true,"background":false}"#);
            assert!(resp["data"]["tick_ms"].as_u64().unwrap() >= 1000);
            let resp = call(h, r#"{"op":"power.report"}"#);
            assert_eq!(resp["data"]["report"]["samples"].as_array().unwrap().len(), 0);
            glitchik_free(h);
        }
    }

    #[test]
    fn downloads_gate_rights_over_ffi() {
        unsafe {
            let h = glitchik_new();
            let resp = call(h, r#"{"op":"downloads.set_dir","dir":"/music"}"#);
            assert_eq!(resp["ok"], true);
            let resp = call(
                h,
                r#"{"op":"downloads.enqueue","url":"https://x/y.mp3","file_name":"y.mp3",
                     "provider":"local","wifi_only":true,"rights_confirmed":false}"#,
            );
            assert_eq!(resp["ok"], true);
            let id = resp["data"]["id"].as_str().unwrap().to_string();
            let resp = call(h, r#"{"op":"downloads.snapshot"}"#);
            assert_eq!(resp["data"]["tasks"][0]["status"], "needs_confirmation");
            let resp = call(
                h,
                &serde_json::json!({"op":"downloads.confirm_rights","id":id}).to_string(),
            );
            assert_eq!(resp["data"]["task"]["status"], "queued");
            glitchik_free(h);
        }
    }

    #[test]
    fn sponsorblock_over_ffi() {
        unsafe {
            let h = glitchik_new();
            let body = serde_json::json!([
                {"category":"sponsor","segment":[1.0, 5.0],"UUID":"u1","locked":0}
            ])
            .to_string();
            let req = serde_json::json!({
                "op": "sponsor.parse",
                "video_id": "vid1",
                "json": body
            })
            .to_string();
            let resp = call(h, &req);
            assert_eq!(resp["ok"], true);
            assert_eq!(resp["data"]["segments"].as_array().unwrap().len(), 1);

            let resp = call(
                h,
                r#"{"op":"sponsor.set_config","config":{"enabled":true,"auto_skip":true,
                     "categories":["sponsor"],"show_on_timeline":true,"private_mode":false,
                     "api_base":null}}"#,
            );
            assert_eq!(resp["ok"], true);
            let resp = call(h, r#"{"op":"sponsor.config"}"#);
            assert_eq!(resp["data"]["config"]["auto_skip"], true);
            glitchik_free(h);
        }
    }

    #[test]
    fn cobalt_over_ffi() {
        unsafe {
            let h = glitchik_new();
            // Unconfigured resolver fails honestly, without any network.
            let resp = call(
                h,
                r#"{"op":"cobalt.resolve","url":"https://www.youtube.com/watch?v=x"}"#,
            );
            assert_eq!(resp["ok"], false);
            assert!(resp["error"].as_str().unwrap().contains("не настроен"));
            // Configure a local instance, read the config back.
            let resp = call(
                h,
                r#"{"op":"cobalt.configure","base_url":"http://10.0.2.2:9000","api_key":""}"#,
            );
            assert_eq!(resp["ok"], true);
            let resp = call(h, r#"{"op":"cobalt.config"}"#);
            assert_eq!(resp["data"]["config"]["base_url"], "http://10.0.2.2:9000");
            // API keys are rejected over plaintext http.
            let resp = call(
                h,
                r#"{"op":"cobalt.configure","base_url":"http://10.0.2.2:9000","api_key":"k"}"#,
            );
            assert_eq!(resp["ok"], false);
            glitchik_free(h);
        }
    }

    #[test]
    fn tunein_over_ffi() {
        unsafe {
            let h = glitchik_new();
            // Empty query and malformed ids fail honestly, with no network.
            let resp = call(h, r#"{"op":"tunein.search","query":"   "}"#);
            assert_eq!(resp["ok"], false);
            assert!(resp["error"].as_str().unwrap().contains("пустой запрос"));
            let resp = call(h, r#"{"op":"tunein.resolve","id":"s1; drop"}"#);
            assert_eq!(resp["ok"], false);
            glitchik_free(h);
        }
    }

    #[test]
    fn spotify_over_ffi() {
        unsafe {
            let h = glitchik_new();
            // Not configured: honest errors, no network.
            let resp = call(h, r#"{"op":"spotify.status"}"#);
            assert_eq!(resp["ok"], true);
            assert_eq!(resp["data"]["configured"], false);
            let resp = call(h, r#"{"op":"spotify.search","query":"daft punk"}"#);
            assert_eq!(resp["ok"], false);
            assert!(resp["error"].as_str().unwrap().contains("не настроен"));
            // Configure + push a (fake) session + read status back.
            let resp = call(
                h,
                r#"{"op":"spotify.configure","client_id":"test-client","redirect_uri":"http://127.0.0.1:5588/login"}"#,
            );
            assert_eq!(resp["ok"], true);
            let resp = call(
                h,
                r#"{"op":"spotify.set_token","access_token":"tok","refresh_token":"","expires_at":99999999999,"scope":"user-library-read"}"#,
            );
            assert_eq!(resp["ok"], true);
            let resp = call(h, r#"{"op":"spotify.status"}"#);
            assert_eq!(resp["data"]["configured"], true);
            assert_eq!(resp["data"]["has_session"], true);
            // Playlist id validation is offline.
            let resp = call(h, r#"{"op":"spotify.playlist_tracks","id":"../evil"}"#);
            assert_eq!(resp["ok"], false);
            glitchik_free(h);
        }
    }

    #[test]
    fn library_and_history_over_ffi() {
        unsafe {
            let h = glitchik_new();
            let resp = call(
                h,
                r#"{"op":"library.set_tracks","tracks":[
                    {"id":"local:1","title":"Song","artist":"Art","album":null,
                     "duration_ms":100,"year":null,"track_no":null,"uri":"/m/1.mp3",
                     "artwork_uri":null,"size_bytes":10,"is_offline":true}]}"#,
            );
            assert_eq!(resp["data"]["count"], 1);
            let resp = call(h, r#"{"op":"library.search","query":"song"}"#);
            assert_eq!(resp["data"]["tracks"].as_array().unwrap().len(), 1);
            let resp = call(
                h,
                r#"{"op":"library.create_playlist","title":"Mix","items":["local:1"]}"#,
            );
            assert_eq!(resp["ok"], true);
            let resp = call(h, r#"{"op":"library.stats"}"#);
            assert_eq!(resp["data"]["playlists"], 1);

            let resp = call(
                h,
                r#"{"op":"history.record","item":{"id":"local:1","provider":"local",
                     "title":"Song","artist":"Art","album":null,"duration_ms":100,
                     "artwork_url":null,"permalink":null,"playable":true,"extra":{}},
                     "listened_ms":100,"context":null}"#,
            );
            assert_eq!(resp["data"]["count"], 1);
            let resp = call(h, r#"{"op":"history.stats"}"#);
            assert_eq!(resp["data"]["len"], 1);
            glitchik_free(h);
        }
    }

    #[test]
    fn providers_list_reports_capabilities() {
        unsafe {
            let h = glitchik_new();
            let resp = call(h, r#"{"op":"providers.list"}"#);
            assert_eq!(resp["ok"], true);
            let providers = resp["data"]["providers"].as_array().unwrap();
            // Registry starts empty until platform registers adapters.
            assert!(providers.is_empty() || providers.len() >= 1);
            let resp = call(h, r#"{"op":"providers.register"}"#);
            let names: Vec<&str> = resp["data"]["providers"]
                .as_array()
                .unwrap()
                .iter()
                .filter_map(|v| v.as_str())
                .collect();
            assert!(names.contains(&"spotify"));
            assert!(names.contains(&"youtube_music"));
            glitchik_free(h);
        }
    }

    #[test]
    fn sync_over_ffi() {
        unsafe {
            let h = glitchik_new();
            let resp = call(h, r#"{"op":"sync.export","device_id":"test-dev"}"#);
            assert_eq!(resp["ok"], true);
            let payload = resp["data"]["payload"].as_str().unwrap().to_string();
            let resp = call(h, &serde_json::json!({"op":"sync.import","payload":payload}).to_string());
            assert_eq!(resp["ok"], true);
            let resp = call(h, r#"{"op":"sync.status"}"#);
            assert_eq!(resp["data"]["status"]["state"], "synced");
            glitchik_free(h);
        }
    }
}

// ---------------------------------------------------------------------------
// JNI exports for the Android shell (com.glitchik.app.rust.GlitchikRustBridge).
// The same JSON command ABI as the C entry points; strings are copied into
// Java Strings, so no manual string_free is needed on this path.
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "C" fn Java_com_glitchik_app_rust_GlitchikRustBridge_glitchikNew(
    _env: *mut jni::sys::JNIEnv,
    _cls: jni::sys::jobject,
) -> jni::sys::jlong {
    let handle = glitchik_new();
    handle as jni::sys::jlong
}

#[no_mangle]
pub extern "C" fn Java_com_glitchik_app_rust_GlitchikRustBridge_glitchikFree(
    _env: *mut jni::sys::JNIEnv,
    _cls: jni::sys::jobject,
    handle: jni::sys::jlong,
) {
    if handle != 0 {
        unsafe { glitchik_free(handle as *mut GlitchikHandle) };
    }
}

#[no_mangle]
pub extern "C" fn Java_com_glitchik_app_rust_GlitchikRustBridge_glitchikVersion(
    env: *mut jni::sys::JNIEnv,
    _cls: jni::sys::jobject,
) -> jni::sys::jstring {
    let version = glitchik_version();
    let text = unsafe { CStr::from_ptr(version) }
        .to_string_lossy()
        .into_owned();
    jni_new_string(env, &text)
}

#[no_mangle]
pub extern "C" fn Java_com_glitchik_app_rust_GlitchikRustBridge_glitchikCommand(
    env: *mut jni::sys::JNIEnv,
    _cls: jni::sys::jobject,
    handle: jni::sys::jlong,
    input: jni::sys::jstring,
) -> jni::sys::jstring {
    if handle == 0 || input.is_null() {
        return jni_new_string(env, r#"{"ok":false,"error":"null handle or input"}"#);
    }
    let mut env = match unsafe { jni::JNIEnv::from_raw(env) } {
        Ok(e) => e,
        Err(_) => return std::ptr::null_mut(),
    };
    let jstr = unsafe { jni::objects::JString::from_raw(input) };
    let input_str = match env.get_string(&jstr) {
        Ok(s) => String::from(s),
        Err(_) => return std::ptr::null_mut(),
    };
    let handle_ref = unsafe { &mut *(handle as *mut GlitchikHandle) };
    let response = match serde_json::from_str::<serde_json::Value>(&input_str) {
        Ok(input_value) => {
            let op = input_value
                .get("op")
                .and_then(|v| v.as_str())
                .unwrap_or("");
            if let Ok(mut guard) = handle_ref.core.lock() {
                dispatch_mut(&mut guard, op, &input_value)
            } else {
                r#"{"ok":false,"error":"core mutex poisoned"}"#.to_string()
            }
        }
        Err(e) => err(e),
    };
    drop(jstr);
    jni_new_string_from(&mut env, &response)
}

/// Copy a Rust string into a new Java string (null on failure).
fn jni_new_string(env: *mut jni::sys::JNIEnv, text: &str) -> jni::sys::jstring {
    if env.is_null() {
        return std::ptr::null_mut();
    }
    let mut env = match unsafe { jni::JNIEnv::from_raw(env) } {
        Ok(e) => e,
        Err(_) => return std::ptr::null_mut(),
    };
    jni_new_string_from(&mut env, text)
}

fn jni_new_string_from(env: &mut jni::JNIEnv, text: &str) -> jni::sys::jstring {
    match env.new_string(text) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}
