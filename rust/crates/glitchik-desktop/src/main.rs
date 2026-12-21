//! Glitchik desktop shell — real Rust audio playback over the shared core.

mod audio;

use audio::{decode_stats, probe_file, write_test_wav, AudioEngine};
use glitchik_core::theme::{AccentChoice, VisualStyle};
use glitchik_core::GlitchikCore;
use std::io::{BufRead, Write};
use std::path::PathBuf;
use std::time::Duration;

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let code = run(&args);
    std::process::exit(code);
}

fn run(args: &[String]) -> i32 {
    match args.first().map(|s| s.as_str()) {
        Some("version") | None => {
            println!("glitchik-desktop {}", env!("CARGO_PKG_VERSION"));
            if args.is_empty() {
                print_help();
            }
            0
        }
        Some("help") | Some("--help") | Some("-h") => {
            print_help();
            0
        }
        Some("play") => {
            let Some(path) = args.get(1) else {
                eprintln!("usage: glitchik play <file>");
                return 2;
            };
            cmd_play(PathBuf::from(path))
        }
        Some("info") => {
            let Some(path) = args.get(1) else {
                eprintln!("usage: glitchik info <file>");
                return 2;
            };
            cmd_info(PathBuf::from(path))
        }
        Some("selftest") => selftest(),
        Some("theme") => cmd_theme(&args[1..]),
        Some("providers") => cmd_providers(),
        other => {
            eprintln!("unknown command: {:?}", other.unwrap_or(""));
            print_help();
            2
        }
    }
}

fn print_help() {
    println!(
        "glitchik-desktop {} — Rust audio engine + Glitchik core

COMMANDS:
  glitchik play <file>      Play a local audio file (interactive: pause/resume/stop/pos/quit)
  glitchik info <file>      Probe container/codec/duration without playing
  glitchik theme ...        set-music|set-youtube|show (same as CLI)
  glitchik providers        Provider capability table
  glitchik selftest         Offline verification: WAV synth + full decode path (no device needed)
  glitchik version",
        env!("CARGO_PKG_VERSION")
    );
}

fn cmd_play(path: PathBuf) -> i32 {
    let info = match probe_file(&path) {
        Ok(i) => i,
        Err(e) => {
            eprintln!("cannot open {}: {e}", path.display());
            return 1;
        }
    };
    println!(
        "file: {} | codec={} rate={:?} channels={:?} duration={:?}ms",
        info.path.display(),
        info.codec,
        info.sample_rate,
        info.channels,
        info.duration_ms
    );

    let mut engine = match AudioEngine::new() {
        Ok(e) => e,
        Err(e) => {
            eprintln!("audio device unavailable: {e}");
            eprintln!("hint: use 'glitchik info' or 'glitchik selftest' on headless systems");
            return 1;
        }
    };
    let (rate, channels) = engine.device_spec();
    println!("device: {rate} Hz, {channels} channels");

    if let Err(e) = engine.play(&path) {
        eprintln!("play failed: {e}");
        return 1;
    }

    // Interactive control loop; plays to the end when stdin is not a terminal.
    let stdin = std::io::stdin();
    let mut lines = stdin.lock().lines();
    let mut last_print = std::time::Instant::now();
    loop {
        // Poll status; read a command when one is available.
        if engine.is_finished() {
            println!("finished at {} ms (underruns: {})", engine.position_ms(), engine.underruns());
            return 0;
        }
        if last_print.elapsed() >= Duration::from_secs(1) {
            println!(
                "position {} ms{} underruns={}",
                engine.position_ms(),
                if engine.is_playing() { "" } else { " (paused)" },
                engine.underruns()
            );
            last_print = std::time::Instant::now();
        }
        // Non-blocking-ish line read: rely on line availability; when stdin is
        // closed the iterator ends and we wait for playback to finish.
        match lines.next() {
            Some(Ok(line)) => match line.trim() {
                "pause" => {
                    engine.pause();
                    println!("paused at {} ms", engine.position_ms());
                }
                "resume" | "play" => {
                    engine.resume();
                    println!("resumed");
                }
                "stop" => {
                    engine.stop();
                    println!("stopped");
                    return 0;
                }
                "pos" => println!("position {} ms", engine.position_ms()),
                "quit" | "exit" => {
                    engine.stop();
                    return 0;
                }
                "" => {}
                other => println!("unknown command '{other}' (pause|resume|stop|pos|quit)"),
            },
            Some(Err(e)) => {
                eprintln!("stdin error: {e}");
                break;
            }
            None => {
                // No more input: wait for the track to finish.
                while !engine.is_finished() {
                    std::thread::sleep(Duration::from_millis(250));
                }
                println!(
                    "finished at {} ms (underruns: {})",
                    engine.position_ms(),
                    engine.underruns()
                );
                return 0;
            }
        }
    }
    0
}

fn cmd_info(path: PathBuf) -> i32 {
    match probe_file(&path) {
        Ok(i) => {
            println!("path      : {}", i.path.display());
            println!("container : {}", i.container);
            println!("codec     : {}", i.codec);
            println!("rate      : {:?}", i.sample_rate);
            println!("channels  : {:?}", i.channels);
            println!("duration  : {} ms", i.duration_ms.map(|d| d.to_string()).unwrap_or_else(|| "unknown".into()));
            // Full decode pass for exact stats (cheap for typical files).
            match decode_stats(&path) {
                Ok(s) => println!(
                    "decoded   : {} frames, {} ms (exact)",
                    s.frames, s.duration_ms
                ),
                Err(e) => println!("decoded   : error: {e}"),
            }
            0
        }
        Err(e) => {
            eprintln!("error: {e}");
            1
        }
    }
}

fn cmd_theme(args: &[String]) -> i32 {
    let mut core = GlitchikCore::new();
    match args.first().map(|s| s.as_str()) {
        Some("set-music") => match args.get(1).and_then(|s| VisualStyle::from_str_loose(s)) {
            Some(style) => {
                core.set_music_style(style);
                println!("music style -> {}", core.themes.music.style.title());
                0
            }
            None => {
                eprintln!("unknown style");
                2
            }
        },
        Some("set-youtube") => match args.get(1).and_then(|s| VisualStyle::from_str_loose(s)) {
            Some(style) => {
                core.set_youtube_style(style);
                println!("youtube style -> {}", core.themes.youtube.style.title());
                0
            }
            None => {
                eprintln!("unknown style");
                2
            }
        },
        Some("accent") => match args.get(1).and_then(|s| AccentChoice::from_str_loose(s)) {
            Some(accent) => {
                core.themes.music = core.themes.music.clone().with_accent(accent);
                println!("accent -> {}", accent.as_str());
                0
            }
            None => {
                eprintln!("unknown accent");
                2
            }
        },
        _ => {
            println!(
                "music   : {} / {}",
                core.themes.music.style.title(),
                core.themes.music.accent.as_str()
            );
            println!(
                "youtube : {} / {}",
                core.themes.youtube.style.title(),
                core.themes.youtube.accent.as_str()
            );
            0
        }
    }
}

fn cmd_providers() -> i32 {
    println!(
        "{:<16} {:>8} {:>10} {:>8} {:>7} {:>10}",
        "provider", "metadata", "playback", "download", "library", "sponsorblock"
    );
    let rows = [
        ("local", true, true, true, true, false),
        ("spotify", true, false, false, true, false),
        ("soundcloud", true, true, false, false, false),
        ("youtube", true, false, false, true, true),
        ("youtube_music", true, false, false, true, true),
    ];
    for (name, meta, play, dl, lib, sb) in rows {
        println!(
            "{:<16} {:>8} {:>10} {:>8} {:>7} {:>10}",
            name,
            yn(meta),
            yn(play),
            yn(dl),
            yn(lib),
            yn(sb)
        );
    }
    println!("\nSpotify/YouTube: no public API audio streams — playback/download are honestly 'no'.");
    0
}

fn yn(v: bool) -> &'static str {
    if v { "yes" } else { "no" }
}

/// Offline selftest: verifies the complete decode pipeline with a synthesized
/// WAV — no audio device and no network required (CI-safe).
fn selftest() -> i32 {
    let mut failures = 0;
    let mut check = |name: &str, ok: bool| {
        println!("  {:<52} {}", name, if ok { "PASS" } else { "FAIL" });
        if !ok {
            failures += 1;
        }
    };

    println!("glitchik-desktop selftest (offline, no audio device required)");
    let dir = std::env::temp_dir().join("glitchik_desktop_selftest");
    let _ = std::fs::create_dir_all(&dir);

    // 1. Synthesize a WAV.
    let wav = dir.join("tone.wav");
    let gen = write_test_wav(&wav, 1.0, 44_100, 2);
    check("synthesize test wav", gen.is_ok());

    // 2. Probe it.
    let info = probe_file(&wav);
    check("probe generated wav", info.is_ok());
    if let Ok(i) = &info {
        check("probe rate is 44100", i.sample_rate == Some(44_100));
        check("probe channels is 2", i.channels == Some(2));
        check("probe duration ~1000ms", i.duration_ms.map(|d| (d as i64 - 1000).abs() <= 5).unwrap_or(false));
    }

    // 3. Full decode pass.
    let stats = decode_stats(&wav);
    check("decode generated wav", stats.is_ok());
    if let Ok(s) = &stats {
        check("decoded 44100 frames", (s.frames as i64 - 44_100).abs() <= 2);
        check("decoded duration 1000ms", (s.duration_ms as i64 - 1_000).abs() <= 5);
    }

    // 4. Missing file errors explicitly.
    check(
        "missing file is explicit error",
        probe_file(&dir.join("missing.mp3")).is_err(),
    );

    // 5. Audio engine: available only when a device exists (informational).
    match AudioEngine::new() {
        Ok(_) => println!("  {:<52} {}", "audio device present", "INFO (device found)"),
        Err(e) => println!("  {:<52} {} ({e})", "audio device absent", "INFO (headless ok)"),
    }

    // 6. Core flows still green.
    let mut core = GlitchikCore::new();
    core.set_music_style(VisualStyle::Material2);
    check(
        "core theme switch",
        core.themes.music.style == VisualStyle::Material2,
    );

    if failures == 0 {
        println!("\nall desktop selftest checks passed");
        0
    } else {
        println!("\n{failures} check(s) FAILED");
        1
    }
}

/// Keep the writer trait in scope for println flushing in play loop.
#[allow(dead_code)]
fn flush_stdout() {
    let _ = std::io::stdout().flush();
}
