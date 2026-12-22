//! Download manager: ordered queue with pause/resume, progress, target folder
//! selection, size accounting and rights confirmation. Network I/O is executed
//! by the platform layer; this module owns the state machine.

use crate::error::{GlitchikError, Result};
use crate::models::ProviderId;
use serde::{Deserialize, Serialize};
use std::collections::HashMap;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum DownloadStatus {
    Queued,
    Running,
    Paused,
    Completed,
    Failed,
    /// Waiting for the user to confirm they have the right to store the file.
    NeedsConfirmation,
    Cancelled,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct DownloadTask {
    pub id: String,
    /// Direct https url or provider-provided allowed url.
    pub url: String,
    pub file_name: String,
    /// Absolute destination path including file name.
    pub dest_path: String,
    pub provider: ProviderId,
    pub status: DownloadStatus,
    /// Bytes downloaded so far (resume offset).
    pub received_bytes: u64,
    /// Total size when known.
    pub total_bytes: Option<u64>,
    /// User confirmed they have the right to download and store this file.
    pub rights_confirmed: bool,
    /// Only download on Wi-Fi.
    pub wifi_only: bool,
    pub error: Option<String>,
    pub created_at: u64,
    pub updated_at: u64,
}

impl DownloadTask {
    pub fn progress(&self) -> Option<f32> {
        self.total_bytes
            .filter(|t| *t > 0)
            .map(|t| (self.received_bytes as f32 / t as f32).clamp(0.0, 1.0))
    }
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct DownloadSnapshot {
    pub tasks: Vec<DownloadTask>,
    /// Default download folder (platform path).
    pub download_dir: Option<String>,
    /// Restrict downloads to Wi-Fi by default.
    pub default_wifi_only: bool,
}

#[derive(Debug, Clone)]
pub struct DownloadManager {
    snapshot: DownloadSnapshot,
    /// Max simultaneously running transfers.
    max_concurrent: usize,
    clock_ms: u64,
}

impl Default for DownloadManager {
    fn default() -> Self {
        Self::new(3)
    }
}

impl DownloadManager {
    pub fn new(max_concurrent: usize) -> Self {
        Self {
            snapshot: DownloadSnapshot {
                default_wifi_only: true,
                ..Default::default()
            },
            max_concurrent: max_concurrent.max(1),
            clock_ms: 0,
        }
    }

    pub fn from_snapshot(snapshot: DownloadSnapshot) -> Self {
        let mut mgr = Self::new(3);
        mgr.snapshot = snapshot;
        // In-flight tasks from a previous process cannot continue: mark paused.
        // Collect indices first so `mgr.tick()` does not overlap the mutable
        // borrow of the task list (E0499).
        let running: Vec<usize> = mgr
            .snapshot
            .tasks
            .iter()
            .enumerate()
            .filter(|(_, t)| t.status == DownloadStatus::Running)
            .map(|(i, _)| i)
            .collect();
        for i in running {
            let now = mgr.tick();
            mgr.snapshot.tasks[i].status = DownloadStatus::Paused;
            mgr.snapshot.tasks[i].updated_at = now;
        }
        mgr
    }

    pub fn snapshot(&self) -> &DownloadSnapshot {
        &self.snapshot
    }

    pub fn into_snapshot(self) -> DownloadSnapshot {
        self.snapshot
    }

    fn tick(&mut self) -> u64 {
        self.clock_ms += 1;
        self.clock_ms
    }

    pub fn set_download_dir(&mut self, dir: impl Into<String>) {
        self.snapshot.download_dir = Some(dir.into());
    }

    pub fn download_dir(&self) -> Option<&str> {
        self.snapshot.download_dir.as_deref()
    }

    /// Enqueue a new download. `rights_confirmed` must be true, otherwise the
    /// task is parked in `NeedsConfirmation` (explicit user action required).
    pub fn enqueue(&mut self, url: &str, file_name: &str, provider: ProviderId, wifi_only: bool, rights_confirmed: bool) -> Result<String> {
        if !url.starts_with("https://") {
            return Err(GlitchikError::invalid_argument("only https urls are accepted"));
        }
        let dir = self
            .snapshot
            .download_dir
            .clone()
            .ok_or_else(|| GlitchikError::invalid_argument("download folder is not set"))?;
        let id = format!("dl-{}-{}", self.tick(), simple_hash(url));
        let now = self.clock_ms;
        let task = DownloadTask {
            id: id.clone(),
            url: url.to_string(),
            file_name: sanitize_file_name(file_name),
            dest_path: format!("{}/{}", dir.trim_end_matches('/'), sanitize_file_name(file_name)),
            provider,
            status: if rights_confirmed {
                DownloadStatus::Queued
            } else {
                DownloadStatus::NeedsConfirmation
            },
            received_bytes: 0,
            total_bytes: None,
            rights_confirmed,
            wifi_only: wifi_only || self.snapshot.default_wifi_only,
            error: None,
            created_at: now,
            updated_at: now,
        };
        self.snapshot.tasks.push(task);
        self.dispatch();
        Ok(id)
    }

    /// User confirmed rights for a parked task.
    pub fn confirm_rights(&mut self, id: &str) -> Result<()> {
        let now = self.tick();
        let task = self
            .snapshot
            .tasks
            .iter_mut()
            .find(|t| t.id == id)
            .ok_or_else(|| GlitchikError::not_found(format!("download {id}")))?;
        if task.status != DownloadStatus::NeedsConfirmation {
            return Err(GlitchikError::invalid_argument("task does not need confirmation"));
        }
        task.rights_confirmed = true;
        task.status = DownloadStatus::Queued;
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    pub fn pause(&mut self, id: &str) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        if task.status != DownloadStatus::Running && task.status != DownloadStatus::Queued {
            return Err(GlitchikError::invalid_argument("task is not active"));
        }
        task.status = DownloadStatus::Paused;
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    pub fn resume(&mut self, id: &str) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        if task.status != DownloadStatus::Paused && task.status != DownloadStatus::Failed {
            return Err(GlitchikError::invalid_argument("task is not paused"));
        }
        if !task.rights_confirmed {
            task.status = DownloadStatus::NeedsConfirmation;
            task.updated_at = now;
            return Ok(());
        }
        task.status = DownloadStatus::Queued;
        task.error = None;
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    pub fn cancel(&mut self, id: &str) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        task.status = DownloadStatus::Cancelled;
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    /// Remove a finished/cancelled task from the list.
    pub fn remove(&mut self, id: &str) -> bool {
        let before = self.snapshot.tasks.len();
        self.snapshot.tasks.retain(|t| t.id != id);
        before != self.snapshot.tasks.len()
    }

    /// Progress update from the platform transfer worker.
    pub fn progress(&mut self, id: &str, received: u64, total: Option<u64>) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        task.received_bytes = received;
        if total.is_some() {
            task.total_bytes = total;
        }
        task.updated_at = now;
        Ok(())
    }

    pub fn complete(&mut self, id: &str) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        task.status = DownloadStatus::Completed;
        if let Some(t) = task.total_bytes {
            task.received_bytes = t.max(task.received_bytes);
        }
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    pub fn fail(&mut self, id: &str, error: impl Into<String>) -> Result<()> {
        let now = self.tick();
        let task = self.find_mut(id)?;
        task.status = DownloadStatus::Failed;
        task.error = Some(error.into());
        task.updated_at = now;
        self.dispatch();
        Ok(())
    }

    /// Start queued tasks up to the concurrency limit (platform runs transfers).
    pub fn dispatch(&mut self) -> Vec<DownloadTask> {
        let running = self
            .snapshot
            .tasks
            .iter()
            .filter(|t| t.status == DownloadStatus::Running)
            .count();
        let mut slots = self.max_concurrent.saturating_sub(running);
        let now = self.tick();
        let mut started = Vec::new();
        for task in self.snapshot.tasks.iter_mut() {
            if slots == 0 {
                break;
            }
            if task.status == DownloadStatus::Queued && task.rights_confirmed {
                task.status = DownloadStatus::Running;
                task.updated_at = now;
                started.push(task.clone());
                slots -= 1;
            }
        }
        started
    }

    pub fn task(&self, id: &str) -> Option<&DownloadTask> {
        self.snapshot.tasks.iter().find(|t| t.id == id)
    }

    fn find_mut(&mut self, id: &str) -> Result<&mut DownloadTask> {
        self.snapshot
            .tasks
            .iter_mut()
            .find(|t| t.id == id)
            .ok_or_else(|| GlitchikError::not_found(format!("download {id}")))
    }

    pub fn tasks(&self) -> &[DownloadTask] {
        &self.snapshot.tasks
    }

    pub fn active_count(&self) -> usize {
        self.snapshot
            .tasks
            .iter()
            .filter(|t| matches!(t.status, DownloadStatus::Running | DownloadStatus::Queued))
            .count()
    }

    pub fn pending_bytes(&self) -> u64 {
        self.snapshot
            .tasks
            .iter()
            .filter(|t| matches!(t.status, DownloadStatus::Running | DownloadStatus::Queued | DownloadStatus::Paused))
            .map(|t| t.total_bytes.unwrap_or(0).saturating_sub(t.received_bytes))
            .sum()
    }

    pub fn completed_bytes(&self) -> u64 {
        self.snapshot
            .tasks
            .iter()
            .filter(|t| t.status == DownloadStatus::Completed)
            .map(|t| t.total_bytes.unwrap_or(t.received_bytes))
            .sum()
    }

    /// Cancel every queued/running task (user pressed "cancel all").
    pub fn cancel_all_active(&mut self) -> usize {
        let now = self.tick();
        let mut n = 0;
        for t in self.snapshot.tasks.iter_mut() {
            if matches!(t.status, DownloadStatus::Queued | DownloadStatus::Running | DownloadStatus::NeedsConfirmation) {
                t.status = DownloadStatus::Cancelled;
                t.updated_at = now;
                n += 1;
            }
        }
        n
    }

    /// Map of running ids for platform workers.
    pub fn running_ids(&self) -> Vec<String> {
        self.snapshot
            .tasks
            .iter()
            .filter(|t| t.status == DownloadStatus::Running)
            .map(|t| t.id.clone())
            .collect()
    }

    pub fn by_status(&self, status: DownloadStatus) -> Vec<&DownloadTask> {
        self.snapshot.tasks.iter().filter(|t| t.status == status).collect()
    }

    /// Group stats for the UI.
    pub fn status_counts(&self) -> HashMap<DownloadStatus, usize> {
        let mut map: HashMap<DownloadStatus, usize> = HashMap::new();
        for t in &self.snapshot.tasks {
            *map.entry(t.status).or_insert(0) += 1;
        }
        map
    }
}

/// Strip path separators and dangerous characters from a user/file name.
pub fn sanitize_file_name(name: &str) -> String {
    let cleaned: String = name
        .chars()
        .map(|c| match c {
            '/' | '\\' | ':' | '*' | '?' | '"' | '<' | '>' | '|' => '_',
            c if c.is_control() => '_',
            c => c,
        })
        .collect();
    let trimmed = cleaned.trim().trim_matches('.');
    if trimmed.is_empty() {
        "download".to_string()
    } else {
        trimmed.chars().take(200).collect()
    }
}

fn simple_hash(s: &str) -> u64 {
    let mut h: u64 = 0xcbf2_9ce4_8422_2325;
    for b in s.as_bytes() {
        h ^= *b as u64;
        h = h.wrapping_mul(0x0000_0100_0000_01b3);
    }
    h
}

#[cfg(test)]
mod tests {
    use super::*;

    fn mgr() -> DownloadManager {
        let mut m = DownloadManager::new(2);
        m.set_download_dir("/storage/emulated/0/Music/Glitchik");
        m
    }

    #[test]
    fn enqueue_requires_https_and_folder() {
        let mut m = DownloadManager::new(1);
        assert!(m.enqueue("http://x/y.mp3", "y.mp3", ProviderId::Local, false, true).is_err());
        assert!(m.enqueue("https://x/y.mp3", "y.mp3", ProviderId::Local, false, true).is_err(), "no folder yet");
        m.set_download_dir("/dl");
        assert!(m.enqueue("ftp://x/y.mp3", "y.mp3", ProviderId::Local, false, true).is_err());
        let id = m.enqueue("https://x/y.mp3", "y.mp3", ProviderId::Local, false, true).unwrap();
        assert!(m.task(&id).is_some());
    }

    #[test]
    fn rights_confirmation_gate() {
        let mut m = mgr();
        let id = m
            .enqueue("https://x/a.mp3", "a.mp3", ProviderId::Local, false, false)
            .unwrap();
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::NeedsConfirmation);
        assert!(m.dispatch().is_empty(), "never auto-start unconfirmed tasks");
        m.confirm_rights(&id).unwrap();
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Queued);
        assert_eq!(m.dispatch().len(), 1);
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Running);
    }

    #[test]
    fn pause_resume_cycle_preserves_bytes() {
        let mut m = mgr();
        let id = m
            .enqueue("https://x/a.mp3", "a.mp3", ProviderId::Local, false, true)
            .unwrap();
        m.dispatch();
        m.progress(&id, 500, Some(1_000)).unwrap();
        assert_eq!(m.task(&id).unwrap().progress(), Some(0.5));
        m.pause(&id).unwrap();
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Paused);
        m.resume(&id).unwrap();
        let t = m.task(&id).unwrap();
        assert_eq!(t.received_bytes, 500, "resume keeps received bytes");
        assert_eq!(t.status, DownloadStatus::Running);
    }

    #[test]
    fn concurrency_limit_is_respected() {
        let mut m = mgr(); // limit 2
        for i in 0..4 {
            m.enqueue(&format!("https://x/{i}.mp3"), &format!("{i}.mp3"), ProviderId::Local, false, true).unwrap();
        }
        let started = m.dispatch();
        assert_eq!(started.len(), 2);
        assert_eq!(m.active_count(), 2);
        // Finish one -> next queued starts.
        let id = m.running_ids()[0].clone();
        m.complete(&id).unwrap();
        let next = m.dispatch();
        assert_eq!(next.len(), 1);
    }

    #[test]
    fn complete_and_fail_paths() {
        let mut m = mgr();
        let id = m
            .enqueue("https://x/a.mp3", "a.mp3", ProviderId::Local, false, true)
            .unwrap();
        m.dispatch();
        m.fail(&id, "network reset").unwrap();
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Failed);
        assert_eq!(m.task(&id).unwrap().error.as_deref(), Some("network reset"));
        m.resume(&id).unwrap(); // failed can be retried
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Running);
        m.progress(&id, 100, Some(100)).unwrap();
        m.complete(&id).unwrap();
        assert_eq!(m.task(&id).unwrap().status, DownloadStatus::Completed);
        assert_eq!(m.completed_bytes(), 100);
    }

    #[test]
    fn cancel_all_and_stats() {
        let mut m = mgr();
        for i in 0..3 {
            m.enqueue(&format!("https://x/{i}.mp3"), &format!("{i}.mp3"), ProviderId::Local, false, true).unwrap();
        }
        m.dispatch();
        let cancelled = m.cancel_all_active();
        assert_eq!(cancelled, 3);
        assert_eq!(m.active_count(), 0);
        assert_eq!(m.by_status(DownloadStatus::Cancelled).len(), 3);
        let counts = m.status_counts();
        assert_eq!(counts.get(&DownloadStatus::Cancelled), Some(&3));
    }

    #[test]
    fn snapshot_restore_pauses_running_tasks() {
        let mut m = mgr();
        let id = m
            .enqueue("https://x/a.mp3", "a.mp3", ProviderId::Local, false, true)
            .unwrap();
        m.dispatch();
        m.progress(&id, 42, Some(100)).unwrap();
        let snap = m.into_snapshot();
        let mut m2 = DownloadManager::from_snapshot(snap);
        let t = m2.task(&id).unwrap();
        assert_eq!(t.status, DownloadStatus::Paused, "running tasks paused after restart");
        assert_eq!(t.received_bytes, 42, "resume offset preserved");
    }

    #[test]
    fn file_name_sanitization() {
        assert_eq!(sanitize_file_name("../../etc/passwd"), "_.._etc_passwd");
        assert_eq!(sanitize_file_name("a/b\\c:d"), "a_b_c_d");
        assert_eq!(sanitize_file_name("..."), "download");
        assert_eq!(sanitize_file_name(""), "download");
        assert!(sanitize_file_name("нормальное имя.mp3").ends_with(".mp3"));
    }

    #[test]
    fn pending_and_wifi_flag() {
        let mut m = mgr();
        let id = m
            .enqueue("https://x/a.mp3", "a.mp3", ProviderId::Local, false, true)
            .unwrap();
        m.dispatch();
        m.progress(&id, 10, Some(110)).unwrap();
        assert_eq!(m.pending_bytes(), 100);
        assert!(m.task(&id).unwrap().wifi_only, "default wifi-only applies");
    }
}
