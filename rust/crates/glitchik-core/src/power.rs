//! Power manager: battery policy, adaptive UI tick rate, network gating and
//! measurement hooks. Performance claims must come from measurements recorded
//! through [`PowerManager::record_sample`].

use serde::{Deserialize, Serialize};

/// Power profile requested by the platform layer.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum PowerProfile {
    /// Full quality: hardware decoding, artwork prefetch, normal tick rate.
    High,
    /// Balanced default for active use.
    Balanced,
    /// Screen off / low battery: minimum wakeups, no prefetch.
    Saver,
}

impl Default for PowerProfile {
    fn default() -> Self {
        Self::Balanced
    }
}

/// Snapshot of measured resource usage, filled by the platform layer.
#[derive(Debug, Clone, Copy, PartialEq, Serialize, Deserialize, Default)]
pub struct ResourceSample {
    /// Percent CPU, 0..100.
    pub cpu_percent: f32,
    /// Resident memory in kilobytes.
    pub rss_kb: u64,
    /// Battery delta since previous sample in milliamp-hours, if available.
    pub battery_mah_delta: Option<f32>,
    /// Device temperature in °C, if the platform exposes it.
    pub temperature_c: Option<f32>,
    /// Epoch milliseconds of the sample.
    pub at_ms: u64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PowerReport {
    pub samples: Vec<ResourceSample>,
    pub avg_cpu_percent: f32,
    pub max_rss_kb: u64,
    pub avg_temperature_c: Option<f32>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PowerPolicy {
    /// Active UI tick in milliseconds (position polling).
    pub ui_tick_active_ms: u32,
    /// UI tick while paused / mini player only.
    pub ui_tick_idle_ms: u32,
    /// UI tick while screen off (background engine).
    pub ui_tick_background_ms: u32,
    /// Whether network prefetch (artwork, recommendations) is allowed.
    pub allow_prefetch: bool,
    /// Whether heavy animations are allowed.
    pub allow_heavy_animation: bool,
    /// Whether hardware video decoding is requested.
    pub prefer_hardware_decode: bool,
    /// Maximum cache bytes before automatic eviction is triggered.
    pub cache_limit_bytes: u64,
    /// Keep network alive while paused (for instant resume) — costs battery.
    pub keep_network_warm: bool,
}

impl Default for PowerPolicy {
    fn default() -> Self {
        Self {
            ui_tick_active_ms: 1_000,
            ui_tick_idle_ms: 2_000,
            ui_tick_background_ms: 5_000,
            allow_prefetch: true,
            allow_heavy_animation: true,
            prefer_hardware_decode: true,
            cache_limit_bytes: 512 * 1024 * 1024,
            keep_network_warm: true,
        }
    }
}

#[derive(Debug, Clone)]
pub struct PowerManager {
    profile: PowerProfile,
    battery_percent: Option<u8>,
    charging: bool,
    policy: PowerPolicy,
    samples: Vec<ResourceSample>,
    max_samples: usize,
}

impl Default for PowerManager {
    fn default() -> Self {
        Self::new()
    }
}

impl PowerManager {
    pub fn new() -> Self {
        Self {
            profile: PowerProfile::default(),
            battery_percent: None,
            charging: false,
            policy: PowerPolicy::default(),
            samples: Vec::new(),
            max_samples: 600,
        }
    }

    /// Platform layer reports battery state; policy adapts accordingly.
    pub fn set_battery(&mut self, percent: u8, charging: bool) {
        self.battery_percent = Some(percent.min(100));
        self.charging = charging;
        self.adapt_profile();
    }

    pub fn profile(&self) -> PowerProfile {
        self.profile
    }

    pub fn set_profile(&mut self, profile: PowerProfile) {
        self.profile = profile;
    }

    /// Explicit battery-saver trigger (user toggle or OS hint).
    pub fn set_battery_saver(&mut self, enabled: bool) {
        if enabled {
            self.profile = PowerProfile::Saver;
        } else if self.battery_percent.map(|b| b > 20).unwrap_or(true) {
            self.profile = PowerProfile::Balanced;
        }
    }

    fn adapt_profile(&mut self) {
        if self.charging {
            self.profile = PowerProfile::High;
            return;
        }
        match self.battery_percent {
            Some(b) if b <= 15 && !self.charging => self.profile = PowerProfile::Saver,
            Some(b) if b <= 30 && !self.charging => self.profile = PowerProfile::Balanced,
            // Unplugged with charge to spare: leave the charging profile.
            Some(_) if self.profile == PowerProfile::High => self.profile = PowerProfile::Balanced,
            _ => {}
        }
    }

    /// Effective policy for the current profile.
    pub fn policy(&self) -> PowerPolicy {
        let mut p = self.policy.clone();
        match self.profile {
            PowerProfile::High => {}
            PowerProfile::Balanced => {
                p.allow_heavy_animation = true;
                p.keep_network_warm = true;
            }
            PowerProfile::Saver => {
                p.ui_tick_active_ms = 2_000;
                p.ui_tick_idle_ms = 5_000;
                p.ui_tick_background_ms = 15_000;
                p.allow_prefetch = false;
                p.allow_heavy_animation = false;
                p.prefer_hardware_decode = true;
                p.keep_network_warm = false;
                p.cache_limit_bytes = p.cache_limit_bytes.min(128 * 1024 * 1024);
            }
        }
        p
    }

    /// Base UI tick in ms for a playback state (adaptive refresh rate).
    pub fn ui_tick_ms(&self, playing: bool, background: bool) -> u32 {
        let p = self.policy();
        if background {
            p.ui_tick_background_ms
        } else if playing {
            p.ui_tick_active_ms
        } else {
            p.ui_tick_idle_ms
        }
    }

    /// Whether artwork / recommendations prefetching is allowed right now.
    pub fn allow_prefetch(&self) -> bool {
        self.policy().allow_prefetch
    }

    /// Whether non-essential animations should run.
    pub fn allow_animation(&self) -> bool {
        self.policy().allow_heavy_animation
    }

    /// Record a measurement sample (called by platform instrumentation).
    pub fn record_sample(&mut self, sample: ResourceSample) {
        self.samples.push(sample);
        if self.samples.len() > self.max_samples {
            let excess = self.samples.len() - self.max_samples;
            self.samples.drain(0..excess);
        }
    }

    /// Aggregate report of all recorded samples. Empty report = nothing
    /// measured yet — callers must not claim optimization without data.
    pub fn report(&self) -> PowerReport {
        if self.samples.is_empty() {
            return PowerReport {
                samples: Vec::new(),
                avg_cpu_percent: 0.0,
                max_rss_kb: 0,
                avg_temperature_c: None,
            };
        }
        let n = self.samples.len() as f32;
        let avg_cpu = self.samples.iter().map(|s| s.cpu_percent).sum::<f32>() / n;
        let max_rss = self.samples.iter().map(|s| s.rss_kb).max().unwrap_or(0);
        let temps: Vec<f32> = self.samples.iter().filter_map(|s| s.temperature_c).collect();
        let avg_temp = if temps.is_empty() {
            None
        } else {
            Some(temps.iter().sum::<f32>() / temps.len() as f32)
        };
        PowerReport {
            samples: self.samples.clone(),
            avg_cpu_percent: avg_cpu,
            max_rss_kb: max_rss,
            avg_temperature_c: avg_temp,
        }
    }

    pub fn sample_count(&self) -> usize {
        self.samples.len()
    }

    pub fn clear_samples(&mut self) {
        self.samples.clear();
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn saver_profile_reduces_ticks_and_prefetch() {
        let mut pm = PowerManager::new();
        pm.set_profile(PowerProfile::Saver);
        let p = pm.policy();
        assert!(!p.allow_prefetch);
        assert!(!p.allow_heavy_animation);
        assert!(p.ui_tick_background_ms >= 10_000);
        let normal = {
            let mut pm2 = PowerManager::new();
            pm2.set_profile(PowerProfile::High);
            pm2.policy()
        };
        assert!(p.ui_tick_active_ms > normal.ui_tick_active_ms);
    }

    #[test]
    fn low_battery_triggers_saver_unless_charging() {
        let mut pm = PowerManager::new();
        pm.set_battery(10, false);
        assert_eq!(pm.profile(), PowerProfile::Saver);
        pm.set_battery(10, true);
        assert_eq!(pm.profile(), PowerProfile::High, "charging overrides saver");
        pm.set_battery(50, false);
        assert_eq!(pm.profile(), PowerProfile::Balanced);
    }

    #[test]
    fn ui_tick_depends_on_state() {
        let mut pm = PowerManager::new();
        pm.set_profile(PowerProfile::Balanced);
        let active = pm.ui_tick_ms(true, false);
        let idle = pm.ui_tick_ms(false, false);
        let bg = pm.ui_tick_ms(false, true);
        assert!(active <= idle && idle <= bg, "background ticks must be slowest");
    }

    #[test]
    fn report_without_samples_is_empty_not_fake() {
        let pm = PowerManager::new();
        let r = pm.report();
        assert!(r.samples.is_empty());
        assert_eq!(r.avg_cpu_percent, 0.0);
        assert_eq!(r.max_rss_kb, 0);
        assert_eq!(r.avg_temperature_c, None);
        assert_eq!(pm.sample_count(), 0);
    }

    #[test]
    fn report_aggregates_samples() {
        let mut pm = PowerManager::new();
        pm.record_sample(ResourceSample {
            cpu_percent: 10.0,
            rss_kb: 100,
            battery_mah_delta: Some(1.0),
            temperature_c: Some(30.0),
            at_ms: 1,
        });
        pm.record_sample(ResourceSample {
            cpu_percent: 30.0,
            rss_kb: 300,
            battery_mah_delta: Some(2.0),
            temperature_c: Some(40.0),
            at_ms: 2,
        });
        let r = pm.report();
        assert!((r.avg_cpu_percent - 20.0).abs() < 0.01);
        assert_eq!(r.max_rss_kb, 300);
        assert_eq!(r.avg_temperature_c, Some(35.0));
        assert_eq!(r.samples.len(), 2);
    }

    #[test]
    fn sample_ring_buffer_is_capped() {
        let mut pm = PowerManager::new();
        for i in 0..1_000 {
            pm.record_sample(ResourceSample {
                at_ms: i,
                ..Default::default()
            });
        }
        assert!(pm.sample_count() <= 600);
    }

    #[test]
    fn explicit_battery_saver_toggle() {
        let mut pm = PowerManager::new();
        pm.set_battery(80, false);
        pm.set_battery_saver(true);
        assert_eq!(pm.profile(), PowerProfile::Saver);
        pm.set_battery_saver(false);
        assert_eq!(pm.profile(), PowerProfile::Balanced);
    }
}
