//! Rust audio engine for desktop: streaming decode (symphonia) + device
//! output (cpal) with sample-rate conversion, channel mapping, pause/resume
//! and bounded buffering for low memory usage.
//!
//! API notes verified against cpal v0.18 (`build_output_stream(config, cb,
//! err, timeout)`, `T: SizedSample + FromSample<f32>`) and symphonia v0.5.5
//! (`CodecRegistry::make`, `next_packet() -> Result<Packet>`,
//! `SampleBuffer::new(units::Duration, SignalSpec)`).

use cpal::traits::{DeviceTrait, HostTrait, StreamTrait};
use cpal::{
    Device, FromSample, OutputCallbackInfo, SampleFormat, SizedSample, Stream, StreamConfig,
};
use std::collections::VecDeque;
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, AtomicU64, Ordering};
use std::sync::{Arc, Mutex};
use std::time::Duration;

use symphonia::core::audio::{SampleBuffer, SignalSpec};
use symphonia::core::codecs::{Decoder, DecoderOptions, CODEC_TYPE_NULL};
use symphonia::core::errors::Error as SymError;
use symphonia::core::formats::FormatOptions;
use symphonia::core::io::MediaSourceStream;
use symphonia::core::meta::MetadataOptions;
use symphonia::core::probe::Hint;
use symphonia::default::{get_codecs, get_probe};

/// Max seconds of audio kept in the inter-thread queue (bounds RAM).
const QUEUE_SECONDS: usize = 2;

/// Result of probing a file without decoding it.
#[derive(Debug, Clone)]
pub struct FileInfo {
    pub path: PathBuf,
    pub codec: String,
    pub sample_rate: Option<u32>,
    pub channels: Option<u16>,
    pub duration_ms: Option<u64>,
    pub container: String,
}

/// Result of a full decode pass (selftest / analysis).
#[derive(Debug, Clone)]
pub struct DecodeStats {
    pub frames: u64,
    pub sample_rate: u32,
    pub channels: u16,
    pub duration_ms: u64,
}

struct SharedPlayback {
    /// Interleaved f32 at device rate/channels.
    queue: Mutex<VecDeque<f32>>,
    playing: AtomicBool,
    stop: AtomicBool,
    /// Decode pass completed (queue may still hold audio).
    decode_finished: AtomicBool,
    /// Frames handed to the device (for position tracking).
    frames_played: AtomicU64,
    /// Underrun events (diagnostics, never hidden).
    underruns: AtomicU64,
    device_channels: usize,
}

impl SharedPlayback {
    fn new(device_channels: usize) -> Self {
        Self {
            queue: Mutex::new(VecDeque::new()),
            playing: AtomicBool::new(false),
            stop: AtomicBool::new(false),
            decode_finished: AtomicBool::new(false),
            frames_played: AtomicU64::new(0),
            underruns: AtomicU64::new(0),
            device_channels,
        }
    }

    fn reset_for_new_track(&self) {
        self.queue.lock().unwrap().clear();
        self.playing.store(true, Ordering::Relaxed);
        self.stop.store(false, Ordering::Relaxed);
        self.decode_finished.store(false, Ordering::Relaxed);
        self.frames_played.store(0, Ordering::Relaxed);
        self.underruns.store(0, Ordering::Relaxed);
    }
}

fn write_data<T>(output: &mut [T], shared: &SharedPlayback)
where
    T: SizedSample + FromSample<f32>,
{
    let channels = shared.device_channels.max(1);
    let frames = output.len() / channels;
    if !shared.playing.load(Ordering::Relaxed) {
        for s in output.iter_mut() {
            *s = T::from_sample(0.0);
        }
        return;
    }
    let mut q = shared.queue.lock().unwrap();
    let mut drained = false;
    for frame in 0..frames {
        for ch in 0..channels {
            let idx = frame * channels + ch;
            match q.pop_front() {
                Some(v) => output[idx] = T::from_sample(v),
                None => {
                    output[idx] = T::from_sample(0.0);
                    drained = true;
                }
            }
        }
    }
    if drained {
        shared.underruns.fetch_add(1, Ordering::Relaxed);
    }
    if !drained {
        shared.frames_played.fetch_add(frames as u64, Ordering::Relaxed);
    }
}

fn build_stream<T>(device: &Device, config: StreamConfig, shared: Arc<SharedPlayback>) -> Result<Stream, String>
where
    T: SizedSample + FromSample<f32>,
{
    let stream = device
        .build_output_stream(
            config,
            move |data: &mut [T], _info: &OutputCallbackInfo| write_data(data, &shared),
            |err| eprintln!("audio stream error: {err}"),
            None,
        )
        .map_err(|e| format!("build_output_stream: {e}"))?;
    stream.play().map_err(|e| format!("stream play: {e}"))?;
    Ok(stream)
}

/// Linear resampler working on interleaved f32 chunks (same channel count in
/// and out; channel mapping happens afterwards).
struct LinearResampler {
    step: f64,
    frac: f64,
    buf: Vec<f32>,
    channels: usize,
}

impl LinearResampler {
    fn new(src_rate: u32, dst_rate: u32, channels: usize) -> Self {
        let step = if dst_rate == 0 || src_rate == 0 {
            1.0
        } else {
            src_rate as f64 / dst_rate as f64
        };
        Self {
            step,
            frac: 0.0,
            buf: Vec::new(),
            channels: channels.max(1),
        }
    }

    /// Push source-rate interleaved samples; returns destination-rate
    /// interleaved samples (same channel count). State persists across chunks
    /// so streaming stays continuous.
    fn push(&mut self, chunk: &[f32]) -> Vec<f32> {
        self.buf.extend_from_slice(chunk);
        let ch = self.channels;
        let mut out = Vec::with_capacity((chunk.len() / ch.max(1)) * 2 + ch);
        loop {
            // Compact fully consumed source frames to keep the buffer small.
            let i0f = self.frac.floor();
            let i0 = i0f as usize;
            if i0 > 0 {
                if i0 * ch >= self.buf.len() {
                    break; // everything consumed; await more data (frac kept)
                }
                self.buf.drain(..i0 * ch);
                self.frac -= i0f;
            }
            // Need frames 0 and 1 for interpolation.
            if 2 * ch > self.buf.len() {
                break;
            }
            let t = self.frac as f32;
            for c in 0..ch {
                let s0 = self.buf[c];
                let s1 = self.buf[ch + c];
                out.push(s0 + (s1 - s0) * t);
            }
            self.frac += self.step;
        }
        out
    }

    /// Flush the tail at end of stream (emits remaining source frames).
    fn flush(&mut self) -> Vec<f32> {
        let ch = self.channels;
        let mut out = Vec::new();
        let mut guard = 0usize;
        while (self.frac.floor() as usize) * ch < self.buf.len() {
            let i0 = self.frac.floor() as usize;
            let base0 = i0 * ch;
            if base0 + ch > self.buf.len() {
                break;
            }
            let base1 = std::cmp::min(base0 + ch, self.buf.len() - ch);
            let t = (self.frac - i0 as f64) as f32;
            for c in 0..ch {
                let s0 = self.buf[base0 + c];
                let s1 = self.buf[base1 + c];
                out.push(s0 + (s1 - s0) * t);
            }
            self.frac += self.step;
            guard += 1;
            if guard > self.buf.len() * 8 + 256 {
                break; // safety against runaway loops on pathological rates
            }
        }
        self.buf.clear();
        self.frac = 0.0;
        out
    }
}

/// Map interleaved channels: mono<->stereo and generic down/up-mix.
fn map_channels(src: &[f32], src_ch: usize, dst_ch: usize) -> Vec<f32> {
    let src_ch = src_ch.max(1);
    let dst_ch = dst_ch.max(1);
    if src_ch == dst_ch {
        return src.to_vec();
    }
    let frames = src.len() / src_ch;
    let mut out = Vec::with_capacity(frames * dst_ch);
    for f in 0..frames {
        let frame = &src[f * src_ch..(f + 1) * src_ch];
        match (src_ch, dst_ch) {
            (1, _) => {
                for _ in 0..dst_ch {
                    out.push(frame[0]);
                }
            }
            (_, 1) => {
                let sum: f32 = frame.iter().sum();
                out.push(sum / src_ch as f32);
            }
            (2, d) => {
                out.push(frame[0]);
                out.push(frame[1]);
                for _ in 2..d {
                    out.push(0.0);
                }
            }
            (s, 2) => {
                out.push(frame[0]);
                out.push(frame.get(1).copied().unwrap_or(frame[0]));
                let _ = s;
            }
            (s, d) => {
                for i in 0..d {
                    out.push(frame.get(i % s).copied().unwrap_or(0.0));
                }
            }
        }
    }
    out
}

/// Probe container/codec info without full decode.
pub fn probe_file(path: &Path) -> Result<FileInfo, String> {
    let file = std::fs::File::open(path).map_err(|e| format!("open: {e}"))?;
    let mss = MediaSourceStream::new(Box::new(file), Default::default());
    let mut hint = Hint::new();
    if let Some(ext) = path.extension().and_then(|e| e.to_str()) {
        hint.with_extension(ext);
    }
    let probed = get_probe()
        .format(&hint, mss, &FormatOptions::default(), &MetadataOptions::default())
        .map_err(|e| format!("probe: {e}"))?;
    let format = probed.format;
    let container = path
        .extension()
        .and_then(|e| e.to_str())
        .map(|e| e.to_uppercase())
        .unwrap_or_else(|| "UNKNOWN".into());
    let track = format
        .tracks()
        .iter()
        .find(|t| t.codec_params.codec != CODEC_TYPE_NULL)
        .ok_or_else(|| "no decodable audio track".to_string())?;
    let codec = format!("{:?}", track.codec_params.codec);
    let sample_rate = track.codec_params.sample_rate;
    let channels = track
        .codec_params
        .channels
        .map(|c| c.count() as u16);
    let duration_ms = match (track.codec_params.n_frames, sample_rate) {
        (Some(frames), Some(rate)) if rate > 0 => Some(frames.saturating_mul(1000) / rate as u64),
        _ => None,
    };
    Ok(FileInfo {
        path: path.to_path_buf(),
        codec,
        sample_rate,
        channels,
        duration_ms,
        container,
    })
}

/// Decode an entire file, invoking `on_chunk` with interleaved f32 samples at
/// the file's native rate/channels. Used by the playback thread and selftest.
fn decode_file(
    path: &Path,
    mut on_chunk: impl FnMut(&[f32], u32, u16),
    stop: Option<&AtomicBool>,
) -> Result<DecodeStats, String> {
    let file = std::fs::File::open(path).map_err(|e| format!("open: {e}"))?;
    let mss = MediaSourceStream::new(Box::new(file), Default::default());
    let mut hint = Hint::new();
    if let Some(ext) = path.extension().and_then(|e| e.to_str()) {
        hint.with_extension(ext);
    }
    let probed = get_probe()
        .format(&hint, mss, &FormatOptions::default(), &MetadataOptions::default())
        .map_err(|e| format!("probe: {e}"))?;
    let mut format = probed.format;
    let (track_id, codec_params) = {
        let t = format
            .tracks()
            .iter()
            .find(|t| t.codec_params.codec != CODEC_TYPE_NULL)
            .ok_or_else(|| "no decodable audio track".to_string())?;
        (t.id, t.codec_params.clone())
    };
    let mut decoder = get_codecs()
        .make(&codec_params, &DecoderOptions::default())
        .map_err(|e| format!("decoder: {e}"))?;

    let mut sample_buf: Option<SampleBuffer<f32>> = None;
    let mut sample_spec: Option<SignalSpec> = None;
    let mut frames: u64 = 0;
    let mut rate: u32 = codec_params.sample_rate.unwrap_or(44_100);
    let mut channels: u16 = codec_params.channels.map(|c| c.count() as u16).unwrap_or(2);

    loop {
        if stop.map(|s| s.load(Ordering::Relaxed)).unwrap_or(false) {
            break;
        }
        let packet = match format.next_packet() {
            Ok(p) => p,
            Err(SymError::ResetRequired) => break,
            Err(SymError::IoError(e)) if e.kind() == std::io::ErrorKind::UnexpectedEof => break,
            Err(SymError::IoError(e)) => return Err(format!("io: {e}")),
            Err(e) => return Err(format!("demux: {e}")),
        };
        if packet.track_id() != track_id {
            continue;
        }
        let audio = match decoder.decode(&packet) {
            Ok(a) => a,
            Err(SymError::DecodeError(_)) => continue, // tolerate corrupt packets
            Err(e) => return Err(format!("decode: {e}")),
        };
        let spec = *audio.spec();
        let capacity = audio.capacity() as u64;
        if sample_spec != Some(spec) {
            sample_buf = Some(SampleBuffer::new(capacity, spec));
            sample_spec = Some(spec);
        }
        if let Some(sb) = sample_buf.as_mut() {
            sb.copy_interleaved_ref(audio);
            let samples = sb.samples();
            if !samples.is_empty() {
                rate = spec.rate;
                channels = spec.channels.count() as u16;
                frames += (samples.len() / channels.max(1) as usize) as u64;
                on_chunk(samples, rate, channels);
            }
        }
    }

    Ok(DecodeStats {
        frames,
        sample_rate: rate,
        channels,
        duration_ms: if rate > 0 {
            frames.saturating_mul(1000) / rate as u64
        } else {
            0
        },
    })
}

/// Public stats-only decode (selftest, file analysis).
pub fn decode_stats(path: &Path) -> Result<DecodeStats, String> {
    decode_file(path, |_, _, _| {}, None)
}

pub struct AudioEngine {
    _stream: Stream,
    shared: Arc<SharedPlayback>,
    device_rate: u32,
    device_channels: usize,
    decoder_thread: Option<std::thread::JoinHandle<()>>,
    current: Mutex<Option<PathBuf>>,
}

impl AudioEngine {
    /// Open the default output device. Returns an explicit error when no
    /// device exists (headless CI) — never a fake success.
    pub fn new() -> Result<Self, String> {
        let host = cpal::default_host();
        let device = host
            .default_output_device()
            .ok_or_else(|| "no default audio output device".to_string())?;
        let supported = device
            .default_output_config()
            .map_err(|e| format!("output config: {e}"))?;
        let sample_format = supported.sample_format();
        let config: StreamConfig = supported.config();
        let device_rate = config.sample_rate;
        let device_channels = config.channels as usize;
        let shared = Arc::new(SharedPlayback::new(device_channels));

        let stream = match sample_format {
            SampleFormat::F32 => build_stream::<f32>(&device, config, shared.clone())?,
            SampleFormat::F64 => build_stream::<f64>(&device, config, shared.clone())?,
            SampleFormat::I8 => build_stream::<i8>(&device, config, shared.clone())?,
            SampleFormat::I16 => build_stream::<i16>(&device, config, shared.clone())?,
            SampleFormat::I32 => build_stream::<i32>(&device, config, shared.clone())?,
            SampleFormat::I64 => build_stream::<i64>(&device, config, shared.clone())?,
            SampleFormat::U8 => build_stream::<u8>(&device, config, shared.clone())?,
            SampleFormat::U16 => build_stream::<u16>(&device, config, shared.clone())?,
            SampleFormat::U32 => build_stream::<u32>(&device, config, shared.clone())?,
            SampleFormat::U64 => build_stream::<u64>(&device, config, shared.clone())?,
            SampleFormat::I24 => build_stream::<cpal::I24>(&device, config, shared.clone())?,
            SampleFormat::U24 => build_stream::<cpal::U24>(&device, config, shared.clone())?,
            other => return Err(format!("unsupported device sample format: {other:?}")),
        };

        Ok(Self {
            _stream: stream,
            shared,
            device_rate,
            device_channels,
            decoder_thread: None,
            current: Mutex::new(None),
        })
    }

    pub fn device_spec(&self) -> (u32, usize) {
        (self.device_rate, self.device_channels)
    }

    /// Start (or restart) playback of a file.
    pub fn play(&mut self, path: &Path) -> Result<(), String> {
        if !path.is_file() {
            return Err(format!("file not found: {}", path.display()));
        }
        self.stop_internal();
        self.shared.reset_for_new_track();
        *self.current.lock().unwrap() = Some(path.to_path_buf());

        let shared = self.shared.clone();
        let path_buf = path.to_path_buf();
        let rate = self.device_rate;
        let channels = self.device_channels;
        let queue_limit = QUEUE_SECONDS * rate as usize * channels.max(1);

        self.decoder_thread = Some(std::thread::spawn(move || {
            // Resampler persists across chunks; recreated if the source spec
            // changes mid-file.
            let mut resampler: Option<LinearResampler> = None;
            let mut src_spec: Option<(u32, u16)> = None;
            let result = decode_file(
                &path_buf,
                |chunk, src_rate, src_channels| {
                    let spec_changed = src_spec != Some((src_rate, src_channels));
                    if spec_changed {
                        resampler = Some(LinearResampler::new(src_rate, rate, src_channels as usize));
                        src_spec = Some((src_rate, src_channels));
                    }
                    let r = match resampler.as_mut() {
                        Some(r) => r,
                        None => return,
                    };
                    let native = r.push(chunk);
                    let mapped = map_channels(&native, src_channels as usize, channels);
                    if mapped.is_empty() {
                        return;
                    }
                    let mut q = shared.queue.lock().unwrap();
                    // Bounded buffering: wait when full (checks stop flag).
                    while q.len() >= queue_limit {
                        drop(q);
                        if shared.stop.load(Ordering::Relaxed) {
                            return;
                        }
                        std::thread::sleep(Duration::from_millis(10));
                        q = shared.queue.lock().unwrap();
                    }
                    q.extend(mapped);
                },
                Some(&shared.stop),
            );
            // Emit the resampler tail (best effort; queue may be full/stopped).
            if let Some(mut r) = resampler.take() {
                let tail = r.flush();
                if let (Some((_, src_ch)), false) = (src_spec, shared.stop.load(Ordering::Relaxed)) {
                    let mapped = map_channels(&tail, src_ch as usize, channels);
                    let mut q = shared.queue.lock().unwrap();
                    if q.len() < queue_limit {
                        q.extend(mapped);
                    }
                }
            }
            match result {
                Ok(stats) => {
                    eprintln!(
                        "decoded {} frames @{}Hz x{}ch ({} ms)",
                        stats.frames, stats.sample_rate, stats.channels, stats.duration_ms
                    );
                }
                Err(e) => eprintln!("decode error: {e}"),
            }
            shared.decode_finished.store(true, Ordering::Relaxed);
        }));
        Ok(())
    }

    pub fn pause(&self) {
        self.shared.playing.store(false, Ordering::Relaxed);
    }

    pub fn resume(&self) {
        self.shared.playing.store(true, Ordering::Relaxed);
    }

    pub fn is_playing(&self) -> bool {
        self.shared.playing.load(Ordering::Relaxed)
    }

    pub fn is_finished(&self) -> bool {
        self.shared.decode_finished.load(Ordering::Relaxed)
            && self.shared.queue.lock().unwrap().is_empty()
    }

    pub fn position_ms(&self) -> u64 {
        let frames = self.shared.frames_played.load(Ordering::Relaxed);
        if self.device_rate == 0 {
            0
        } else {
            frames.saturating_mul(1000) / self.device_rate as u64
        }
    }

    pub fn underruns(&self) -> u64 {
        self.shared.underruns.load(Ordering::Relaxed)
    }

    pub fn current_track(&self) -> Option<PathBuf> {
        self.current.lock().unwrap().clone()
    }

    pub fn stop(&mut self) {
        self.stop_internal();
        self.shared.reset_for_new_track();
        self.shared.playing.store(false, Ordering::Relaxed);
        *self.current.lock().unwrap() = None;
    }

    fn stop_internal(&mut self) {
        self.shared.stop.store(true, Ordering::Relaxed);
        self.shared.playing.store(false, Ordering::Relaxed);
        if let Some(handle) = self.decoder_thread.take() {
            // Decoder loop checks the stop flag every <=10 ms while blocked
            // on a full queue, and between packets otherwise.
            let _ = handle.join();
        }
        self.shared.queue.lock().unwrap().clear();
        self.shared.stop.store(false, Ordering::Relaxed);
    }
}

/// Generate a 440 Hz sine WAV (16-bit PCM) — used by selftest to verify the
/// full decode path without needing a network or a user file.
pub fn write_test_wav(path: &Path, seconds: f32, rate: u32, channels: u16) -> Result<(), String> {
    use std::io::Write;
    let rate = rate.max(8_000);
    let channels = channels.clamp(1, 2);
    let n_frames = (seconds.max(0.05) * rate as f32) as u32;
    let n_samples = n_frames * channels as u32;
    let data_bytes = n_samples * 2;
    let mut f = std::fs::File::create(path).map_err(|e| format!("create: {e}"))?;
    // RIFF header
    f.write_all(b"RIFF").map_err(io_err)?;
    f.write_all(&(36 + data_bytes).to_le_bytes()).map_err(io_err)?;
    f.write_all(b"WAVE").map_err(io_err)?;
    f.write_all(b"fmt ").map_err(io_err)?;
    f.write_all(&16u32.to_le_bytes()).map_err(io_err)?;
    f.write_all(&1u16.to_le_bytes()).map_err(io_err)?; // PCM
    f.write_all(&channels.to_le_bytes()).map_err(io_err)?;
    f.write_all(&rate.to_le_bytes()).map_err(io_err)?;
    let byte_rate = rate * channels as u32 * 2;
    f.write_all(&byte_rate.to_le_bytes()).map_err(io_err)?;
    f.write_all(&(channels * 2).to_le_bytes()).map_err(io_err)?;
    f.write_all(&16u16.to_le_bytes()).map_err(io_err)?;
    f.write_all(b"data").map_err(io_err)?;
    f.write_all(&data_bytes.to_le_bytes()).map_err(io_err)?;
    for i in 0..n_frames {
        let t = i as f32 / rate as f32;
        let v = (t * 440.0 * 2.0 * std::f32::consts::PI).sin();
        let s = (v * i16::MAX as f32 * 0.5) as i16;
        for _ in 0..channels {
            f.write_all(&s.to_le_bytes()).map_err(io_err)?;
        }
    }
    Ok(())
}

fn io_err(e: std::io::Error) -> String {
    format!("wav write: {e}")
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resampler_identity_at_same_rate() {
        let mut r = LinearResampler::new(44_100, 44_100, 2);
        let chunk: Vec<f32> = (0..441 * 2).map(|i| (i as f32 / 1000.0).sin()).collect();
        let out = r.push(&chunk);
        assert!(!out.is_empty());
        // Same-rate linear interp should closely follow input (|err| small).
        let mut max_err = 0f32;
        for (i, s) in out.iter().enumerate().take(chunk.len() - 2) {
            max_err = max_err.max((s - chunk[i]).abs());
        }
        assert!(max_err < 0.02, "identity resample error too big: {max_err}");
    }

    #[test]
    fn resampler_halves_rate() {
        let mut r = LinearResampler::new(48_000, 24_000, 1);
        let chunk: Vec<f32> = (0..4_800).map(|i| (i as f32 * 0.01).sin()).collect();
        let mut out = r.push(&chunk);
        out.extend(r.flush());
        let expected = 2_400;
        assert!(
            (out.len() as i64 - expected as i64).abs() <= 4,
            "expected ~{expected} samples, got {}",
            out.len()
        );
    }

    #[test]
    fn channel_mapping_rules() {
        let mono = vec![0.5f32, 0.25];
        let stereo = map_channels(&mono, 1, 2);
        assert_eq!(stereo, vec![0.5, 0.5, 0.25, 0.25]);
        let back = map_channels(&stereo, 2, 1);
        assert_eq!(back, vec![0.5, 0.25]);
        let quad = map_channels(&[0.1, 0.2, 0.3, 0.4], 4, 2);
        assert_eq!(quad, vec![0.1, 0.2]);
        let surround = map_channels(&[0.1, 0.2], 2, 6);
        // One stereo frame upmixed to 5.1 = one6-sample frame.
        assert_eq!(surround.len(), 6);
        assert_eq!(&surround[0..2], &[0.1, 0.2]);
    }

    #[test]
    fn write_and_probe_test_wav() {
        let dir = std::env::temp_dir().join("glitchik_audio_test");
        std::fs::create_dir_all(&dir).unwrap();
        let path = dir.join("sine.wav");
        write_test_wav(&path, 0.25, 22_050, 1).unwrap();
        let info = probe_file(&path).expect("probe generated wav");
        assert_eq!(info.sample_rate, Some(22_050));
        assert_eq!(info.channels, Some(1));
        assert!(info.duration_ms.is_some() && info.duration_ms.unwrap() >= 200);
    }

    #[test]
    fn decode_stats_counts_frames() {
        let dir = std::env::temp_dir().join("glitchik_audio_test");
        std::fs::create_dir_all(&dir).unwrap();
        let path = dir.join("sine2.wav");
        write_test_wav(&path, 0.5, 16_000, 2).unwrap();
        let stats = decode_stats(&path).expect("decode generated wav");
        assert_eq!(stats.sample_rate, 16_000);
        assert_eq!(stats.channels, 2);
        let expected_frames = 8_000u64;
        assert!(
            (stats.frames as i64 - expected_frames as i64).abs() <= 2,
            "frames {} != ~{expected_frames}",
            stats.frames
        );
        assert!((stats.duration_ms as i64 - 500).abs() <= 5);
    }

    #[test]
    fn probe_missing_file_is_explicit_error() {
        let err = probe_file(Path::new("/nonexistent/nope.mp3")).unwrap_err();
        assert!(err.contains("open"), "real error, not silence");
    }

    #[test]
    fn map_channels_mono_to_mono_is_copy() {
        assert_eq!(map_channels(&[0.1, 0.2], 1, 1), vec![0.1, 0.2]);
    }
}
