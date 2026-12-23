//! Glitchik CLI shell — diagnostics and scripting over the Rust core.
//!
//! All local commands are fully functional offline. Network-backed provider
//! commands report real errors instead of pretending to succeed.

use glitchik_core::models::{MediaItem, ProviderId, RepeatMode};
use glitchik_core::power::{PowerProfile, ResourceSample};
use glitchik_core::theme::{AccentChoice, VisualStyle};
use glitchik_core::GlitchikCore;
use std::io::{Read, Write};

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let code = run(&args);
    std::process::exit(code);
}

fn run(args: &[String]) -> i32 {
    if args.is_empty() {
        print_help();
        return 0;
    }
    let mut core = GlitchikCore::new();
    // Seed with a tiny demo library so local flows are usable immediately.
    seed_library(&mut core);

    match args[0].as_str() {
        "version" => {
            println!("glitchik-cli {}", env!("CARGO_PKG_VERSION"));
            0
        }
        "help" | "--help" | "-h" => {
            print_help();
            0
        }
        "providers" => cmd_providers(&core),
        "theme" => cmd_theme(&mut core, &args[1..]),
        "power" => cmd_power(&mut core, &args[1..]),
        "library" => cmd_library(&mut core, &args[1..]),
        "queue" => cmd_queue(&mut core, &args[1..]),
        "history" => cmd_history(&mut core, &args[1..]),
        "downloads" => cmd_downloads(&mut core, &args[1..]),
        "sponsor" => cmd_sponsor(&mut core, &args[1..]),
        "selftest" => selftest(),
        other => {
            eprintln!("unknown command: {other}");
            print_help();
            2
        }
    }
}

fn print_help() {
    println!(
        "glitchik-cli {} — Glitchik Rust core shell

USAGE:
  glitchik-cli version
  glitchik-cli providers                 Show registered providers + capabilities
  glitchik-cli theme show                Current music/YouTube theme tokens
  glitchik-cli theme set-music <style>   material1|material2|material3|material_you|material3_expressive|liquid_glass
  glitchik-cli theme set-youtube <style>
  glitchik-cli theme accent <accent>     aurora|sunset|ocean|lime|mono
  glitchik-cli power profile <p>         high|balanced|saver
  glitchik-cli power battery <pct> [charging]
  glitchik-cli power report              Aggregated measurement report (empty if none)
  glitchik-cli library list              Tracks in the local library
  glitchik-cli library search <query>
  glitchik-cli library playlist-create <title>
  glitchik-cli library export-m3u <playlist-id>
  glitchik-cli queue list|next|prev|clear|shuffle|repeat <off|all|one>
  glitchik-cli history [limit]           Recent listening history
  glitchik-cli downloads list|cancel-all
  glitchik-cli sponsor config|parse <file> [video_id]
  glitchik-cli selftest                 Offline verification of all core flows",
        env!("CARGO_PKG_VERSION")
    );
}

fn seed_library(core: &mut GlitchikCore) {
    if core.library.is_empty() {
        let tracks = vec![
            glitchik_core::library::LocalTrack {
                id: "local:demo-1".into(),
                title: "Neon Drift".into(),
                artist: "Glitchik Demo".into(),
                album: Some("Test Bench".into()),
                duration_ms: Some(210_000),
                year: Some(2026),
                track_no: Some(1),
                uri: "file:///demo/neon_drift.mp3".into(),
                artwork_uri: None,
                size_bytes: Some(5_040_000),
                is_offline: true,
            },
            glitchik_core::library::LocalTrack {
                id: "local:demo-2".into(),
                title: "Glass Harbor".into(),
                artist: "Glitchik Demo".into(),
                album: Some("Test Bench".into()),
                duration_ms: Some(184_000),
                year: Some(2026),
                track_no: Some(2),
                uri: "file:///demo/glass_harbor.mp3".into(),
                artwork_uri: None,
                size_bytes: Some(4_416_000),
                is_offline: true,
            },
        ];
        core.library.set_tracks(tracks);
    }
}

fn cmd_providers(core: &GlitchikCore) -> i32 {
    let caps = [
        ("spotify", glitchik_core::providers::ProviderCapabilities::SPOTIFY),
        ("youtube", glitchik_core::providers::ProviderCapabilities::YOUTUBE),
        ("youtube_music", glitchik_core::providers::ProviderCapabilities::YOUTUBE),
        ("soundcloud", glitchik_core::providers::ProviderCapabilities::SOUNDCLOUD),
        ("local", glitchik_core::providers::ProviderCapabilities::LOCAL),
    ];
    println!(
        "{:<16} {:>6} {:>8} {:>10} {:>6} {:>7} {:>10} {:>6}",
        "provider", "search", "metadata", "playback", "download", "library", "sponsorblock", "video"
    );
    for (name, c) in caps {
        println!(
            "{:<16} {:>6} {:>8} {:>10} {:>6} {:>7} {:>10} {:>6}",
            name,
            yes(c.search),
            yes(c.metadata),
            yes(c.playback),
            yes(c.download),
            yes(c.library),
            yes(c.sponsorblock),
            yes(c.video)
        );
    }
    println!(
        "\nregistered adapters in this process: {}",
        core.providers.list().len()
    );
    println!("note: Spotify/YouTube playback/download are NOT offered by their public APIs — that is a documented limitation, not a missing button.");
    0
}

fn yes(v: bool) -> &'static str {
    if v { "yes" } else { "no" }
}

fn cmd_theme(core: &mut GlitchikCore, args: &[String]) -> i32 {
    if args.is_empty() {
        eprintln!("theme: expected subcommand (show|set-music|set-youtube|accent)");
        return 2;
    }
    match args[0].as_str() {
        "show" => {
            println!("music   : {} / {} / dark={} / radius={}dp / motion={}ms",
                core.themes.music.style.title(),
                core.themes.music.accent.as_str(),
                core.themes.music.dark,
                core.themes.music.corner_radius_dp,
                core.themes.music.effective_duration_ms());
            println!("youtube : {} / {} / dark={} / radius={}dp / motion={}ms",
                core.themes.youtube.style.title(),
                core.themes.youtube.accent.as_str(),
                core.themes.youtube.dark,
                core.themes.youtube.corner_radius_dp,
                core.themes.youtube.effective_duration_ms());
            0
        }
        "set-music" | "set-youtube" => {
            let Some(style_arg) = args.get(1) else {
                eprintln!("theme: missing style");
                return 2;
            };
            let Ok(style) = parse_style(style_arg) else {
                eprintln!("theme: unknown style '{style_arg}'");
                return 2;
            };
            if args[0] == "set-music" {
                core.set_music_style(style);
                println!("music style -> {}", core.themes.music.style.title());
            } else {
                core.set_youtube_style(style);
                println!("youtube style -> {}", core.themes.youtube.style.title());
            }
            0
        }
        "accent" => {
            let Some(accent_arg) = args.get(1) else {
                eprintln!("theme: missing accent");
                return 2;
            };
            let Some(accent) = AccentChoice::from_str_loose(accent_arg) else {
                eprintln!("theme: unknown accent '{accent_arg}'");
                return 2;
            };
            core.themes.music = core.themes.music.clone().with_accent(accent);
            core.themes.youtube = core.themes.youtube.clone().with_accent(accent);
            println!("accent -> {} ({})", accent.as_str(), accent.primary_hex());
            0
        }
        other => {
            eprintln!("theme: unknown subcommand '{other}'");
            2
        }
    }
}

fn parse_style(s: &str) -> Result<VisualStyle, ()> {
    VisualStyle::from_str_loose(s).ok_or(())
}

fn cmd_power(core: &mut GlitchikCore, args: &[String]) -> i32 {
    if args.is_empty() {
        eprintln!("power: expected subcommand (profile|battery|report|tick)");
        return 2;
    }
    match args[0].as_str() {
        "profile" => {
            let p = match args.get(1).map(|s| s.as_str()) {
                Some("high") => PowerProfile::High,
                Some("balanced") => PowerProfile::Balanced,
                Some("saver") => PowerProfile::Saver,
                _ => {
                    eprintln!("power profile: high|balanced|saver");
                    return 2;
                }
            };
            core.set_power_profile(p);
            println!("profile -> {:?}, cache limit {} MiB",
                core.power.profile(),
                core.cache.limit() / (1024 * 1024));
            0
        }
        "battery" => {
            let pct: u8 = args.get(1).and_then(|s| s.parse().ok()).unwrap_or(100);
            let charging = args.get(2).map(|s| s == "charging").unwrap_or(false);
            core.power.set_battery(pct, charging);
            println!("battery {pct}% charging={charging} -> profile {:?}",
                core.power.profile());
            0
        }
        "report" => {
            let r = core.power.report();
            if r.samples.is_empty() {
                println!("no samples recorded yet — run platform instrumentation first");
            } else {
                println!("samples={} avg_cpu={:.1}% max_rss={} KiB avg_temp={:?}C",
                    r.samples.len(),
                    r.avg_cpu_percent,
                    r.max_rss_kb,
                    r.avg_temperature_c);
            }
            0
        }
        "tick" => {
            let playing = args.iter().any(|a| a == "playing");
            let background = args.iter().any(|a| a == "background");
            core.power.record_sample(ResourceSample::default());
            println!("ui tick = {} ms (playing={playing} background={background})",
                core.power.ui_tick_ms(playing, background));
            0
        }
        other => {
            eprintln!("power: unknown subcommand '{other}'");
            2
        }
    }
}

fn cmd_library(core: &mut GlitchikCore, args: &[String]) -> i32 {
    match args.first().map(|s| s.as_str()) {
        Some("list") => {
            let tracks = core.library.sorted(
                glitchik_core::library::SortField::Title,
                glitchik_core::library::SortOrder::Asc,
            );
            println!("{} tracks, {} playlists, {} favorites, {} bytes offline",
                tracks.len(),
                core.library.playlists().len(),
                core.library.snapshot().favorites.len(),
                core.library.offline_bytes());
            for t in tracks {
                println!("  [{}] {} — {} ({:?})",
                    t.id,
                    t.title,
                    t.artist,
                    t.duration_ms.map(|d| d / 1000)
                );
            }
            0
        }
        Some("search") => {
            let query = args.get(1).cloned().unwrap_or_default();
            let found = core.library.search(&query);
            println!("{} matches for '{query}'", found.len());
            for t in &found {
                println!("  {} — {}", t.title, t.artist);
            }
            if found.is_empty() { 1 } else { 0 }
        }
        Some("playlist-create") => {
            let title = args.get(1).map(|s| s.as_str()).unwrap_or("");
            let ids: Vec<String> = core
                .library
                .snapshot()
                .tracks
                .iter()
                .map(|t| t.id.clone())
                .collect();
            match core.library.create_playlist(title, ids) {
                Ok(pl) => {
                    println!("created playlist '{}' ({}) with {} items",
                        pl.title, pl.id, pl.items.len());
                    0
                }
                Err(e) => {
                    eprintln!("error: {e}");
                    1
                }
            }
        }
        Some("export-m3u") => {
            let Some(id) = args.get(1) else {
                eprintln!("library export-m3u <playlist-id>");
                return 2;
            };
            match core.library.export_m3u(id) {
                Ok(m3u) => {
                    print!("{m3u}");
                    let _ = std::io::stdout().flush();
                    0
                }
                Err(e) => {
                    eprintln!("error: {e}");
                    1
                }
            }
        }
        _ => {
            eprintln!("library: list|search <q>|playlist-create <title>|export-m3u <id>");
            2
        }
    }
}

fn cmd_queue(core: &mut GlitchikCore, args: &[String]) -> i32 {
    match args.first().map(|s| s.as_str()) {
        None | Some("list") => {
            let snap = core.queue.snapshot();
            println!("queue: {} entries, current={:?}, shuffle={}, repeat={:?}",
                snap.entries.len(),
                snap.current_index,
                snap.shuffle,
                snap.repeat);
            for (i, e) in snap.entries.iter().enumerate() {
                let marker = if Some(i) == snap.current_index { ">" } else { " " };
                println!(" {marker} [{}] {} — {}", i, e.item.title, e.item.artist);
            }
            0
        }
        Some("next") => match core.queue.next() {
            Some(item) => {
                println!("next -> {} — {}", item.title, item.artist);
                0
            }
            None => {
                println!("queue is empty");
                1
            }
        },
        Some("prev") => match core.queue.previous(0) {
            Some(item) => {
                println!("prev -> {} — {}", item.title, item.artist);
                0
            }
            None => {
                println!("queue is empty");
                1
            }
        },
        Some("clear") => {
            core.queue.clear();
            println!("queue cleared");
            0
        }
        Some("shuffle") => {
            core.queue.set_shuffle(!core.queue.shuffle());
            println!("shuffle = {}", core.queue.shuffle());
            0
        }
        Some("repeat") => {
            let mode = match args.get(1).map(|s| s.as_str()) {
                Some("off") => RepeatMode::Off,
                Some("all") => RepeatMode::All,
                Some("one") => RepeatMode::One,
                _ => {
                    eprintln!("queue repeat off|all|one");
                    return 2;
                }
            };
            core.queue.set_repeat(mode);
            println!("repeat = {:?}", core.queue.repeat());
            0
        }
        Some("play") => {
            // Play all local tracks through the core facade.
            let items: Vec<MediaItem> = core
                .library
                .snapshot()
                .tracks
                .iter()
                .map(|t| t.to_media_item())
                .collect();
            let index: usize = args.get(1).and_then(|s| s.parse().ok()).unwrap_or(0);
            match core.play_all(items, index) {
                Ok(Some(item)) => {
                    println!("playing {} — {}", item.title, item.artist);
                    0
                }
                Ok(None) => {
                    println!("nothing to play");
                    1
                }
                Err(e) => {
                    eprintln!("error: {e}");
                    1
                }
            }
        }
        Some(other) => {
            eprintln!("queue: unknown subcommand '{other}'");
            2
        }
    }
}

fn cmd_history(core: &mut GlitchikCore, args: &[String]) -> i32 {
    if args.first().map(|s| s.as_str()) == Some("clear") {
        core.history.clear();
        println!("history cleared");
        return 0;
    }
    let limit: usize = args
        .first()
        .and_then(|s| s.parse().ok())
        .unwrap_or(20);
    let entries = core.history.recent(limit);
    println!("{} entries ({} unique total)",
        entries.len(),
        core.history.unique_count());
    for e in entries {
        println!("  {} — {} @{}ms listened",
            e.item.title, e.item.artist, e.listened_ms);
    }
    0
}

fn cmd_downloads(core: &mut GlitchikCore, args: &[String]) -> i32 {
    match args.first().map(|s| s.as_str()) {
        None | Some("list") => {
            let snap = core.downloads.snapshot();
            println!("download dir: {:?}, {} tasks",
                snap.download_dir,
                snap.tasks.len());
            for t in core.downloads.tasks() {
                println!("  [{}] {} {:?} {}/{} bytes",
                    t.id,
                    t.file_name,
                    t.status,
                    t.received_bytes,
                    t.total_bytes.unwrap_or(0));
            }
            0
        }
        Some("cancel-all") => {
            let n = core.downloads.cancel_all_active();
            println!("cancelled {n} active tasks");
            0
        }
        Some(other) => {
            eprintln!("downloads: unknown subcommand '{other}'");
            2
        }
    }
}

fn cmd_sponsor(core: &mut GlitchikCore, args: &[String]) -> i32 {
    match args.first().map(|s| s.as_str()) {
        Some("config") => {
            let cfg = core.sponsor.config();
            println!("enabled={} auto_skip={} show_timeline={} categories={:?}",
                cfg.enabled,
                cfg.auto_skip,
                cfg.show_on_timeline,
                cfg.categories.iter().map(|c| c.as_str()).collect::<Vec<_>>());
            0
        }
        Some("parse") => {
            // Reads a saved SponsorBlock API response from stdin or file.
            let body = match args.get(1) {
                Some(path) => std::fs::read_to_string(path).unwrap_or_default(),
                None => {
                    let mut buf = String::new();
                    std::io::stdin().read_to_string(&mut buf).unwrap_or_default();
                    buf
                }
            };
            let video_id = args.get(2).cloned().unwrap_or_else(|| "unknown".into());
            match glitchik_core::sponsorblock::SponsorBlockClient::parse_response(
                &video_id,
                &body,
                0,
            ) {
                Ok(segs) => {
                    println!("{} segments for {video_id}", segs.segments.len());
                    for s in &segs.segments {
                        println!("  {:?} {:.1}s..{:.1}s", s.category, s.start, s.end);
                    }
                    0
                }
                Err(e) => {
                    eprintln!("error: {e}");
                    1
                }
            }
        }
        Some(other) => {
            eprintln!("sponsor: unknown subcommand '{other}'");
            2
        }
        None => {
            println!("sponsor: config | parse <file> [video_id]");
            2
        }
    }
}

/// Offline self-test: exercises core flows without any network access.
fn selftest() -> i32 {
    let mut failures = 0;
    let mut check = |name: &str, ok: bool| {
        println!("  {:<48} {}", name, if ok { "PASS" } else { "FAIL" });
        if !ok {
            failures += 1;
        }
    };

    println!("glitchik selftest (offline)");
    let mut core = GlitchikCore::new();
    seed_library(&mut core);

    check("library seeded", core.library.len() >= 2);
    check("library search", core.library.search("neon").len() == 1);

    let items: Vec<MediaItem> = core
        .library
        .snapshot()
        .tracks
        .iter()
        .map(|t| t.to_media_item())
        .collect();
    let started = core.play_all(items, 0).is_ok();
    check("queue accepts library", started);
    check("queue has current track", core.queue.current_item().is_some());

    core.queue.set_shuffle(true);
    check("shuffle toggles", core.queue.shuffle());
    core.queue.set_repeat(RepeatMode::All);
    check("repeat set", core.queue.repeat() == RepeatMode::All);

    let next = core.on_track_finished(30_000);
    check("advance after finish", next.is_some());
    check("history recorded", core.history.len() >= 1);

    let pl = core.library.create_playlist("Selftest", vec!["local:demo-1".into()]);
    check("playlist created", pl.is_ok());
    let m3u = pl.ok().and_then(|p| core.library.export_m3u(&p.id).ok());
    check("m3u export", m3u.map(|m| m.starts_with("#EXTM3U")).unwrap_or(false));

    core.set_music_style(VisualStyle::Material1);
    core.set_youtube_style(VisualStyle::LiquidGlass);
    check(
        "independent styles",
        core.themes.music.style == VisualStyle::Material1
            && core.themes.youtube.style == VisualStyle::LiquidGlass,
    );

    core.set_power_profile(PowerProfile::Saver);
    check("power saver applied", core.power.profile() == PowerProfile::Saver);
    check("saver disables prefetch", !core.power.allow_prefetch());

    let mut dl = glitchik_core::download::DownloadManager::new(1);
    dl.set_download_dir("/tmp/glitchik");
    let queued = dl.enqueue(
        "https://example.com/song.mp3",
        "song.mp3",
        ProviderId::Local,
        true,
        true,
    );
    check("download enqueued", queued.is_ok());
    check("download needs folder-safe name", dl.tasks()[0].file_name == "song.mp3");

    let cfg = glitchik_core::sponsorblock::SponsorConfig::default();
    let sponsor = glitchik_core::sponsorblock::SponsorBlockClient::new(cfg);
    let body = r#"[{"category":"sponsor","segment":[1,4],"UUID":"u","locked":0}]"#;
    let parsed = glitchik_core::sponsorblock::SponsorBlockClient::parse_response("v", body, 0);
    check("sponsorblock parse", parsed.map(|p| p.segments.len() == 1).unwrap_or(false));
    let _ = sponsor;

    let payload = core.export_sync("cli-selftest");
    let encoded = glitchik_core::sync::SyncEngine::encode(&payload).is_ok();
    check("sync export encodes", encoded);

    let caps = glitchik_core::providers::ProviderCapabilities::SPOTIFY;
    check("spotify has no fake playback", !caps.playback && !caps.download);
    let caps = glitchik_core::providers::ProviderCapabilities::YOUTUBE;
    check("youtube has no fake playback", !caps.playback && caps.sponsorblock);

    if failures == 0 {
        println!("\nall selftest checks passed");
        0
    } else {
        println!("\n{failures} check(s) FAILED");
        1
    }
}
