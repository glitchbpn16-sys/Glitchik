//! Common error type for the Glitchik Rust core.

use std::fmt;

/// Unified error used across all core modules.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum GlitchikError {
    Network(String),
    /// Provider refused the request (auth, quota, rate limit, missing capability).
    Provider(String),
    /// Provider does not support this capability at all (documented limitation).
    Unsupported { provider: &'static str, capability: &'static str, reason: String },
    Storage(String),
    InvalidData(String),
    InvalidArgument(String),
    NotFound(String),
    Cancelled,
}

impl GlitchikError {
    pub fn network(msg: impl Into<String>) -> Self {
        Self::Network(msg.into())
    }
    pub fn provider(msg: impl Into<String>) -> Self {
        Self::Provider(msg.into())
    }
    pub fn storage(msg: impl Into<String>) -> Self {
        Self::Storage(msg.into())
    }
    pub fn invalid_data(msg: impl Into<String>) -> Self {
        Self::InvalidData(msg.into())
    }
    pub fn invalid_argument(msg: impl Into<String>) -> Self {
        Self::InvalidArgument(msg.into())
    }
    pub fn not_found(msg: impl Into<String>) -> Self {
        Self::NotFound(msg.into())
    }
}

impl fmt::Display for GlitchikError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::Network(m) => write!(f, "network error: {m}"),
            Self::Provider(m) => write!(f, "provider error: {m}"),
            Self::Unsupported { provider, capability, reason } => {
                write!(f, "{provider} does not support {capability}: {reason}")
            }
            Self::Storage(m) => write!(f, "storage error: {m}"),
            Self::InvalidData(m) => write!(f, "invalid data: {m}"),
            Self::InvalidArgument(m) => write!(f, "invalid argument: {m}"),
            Self::NotFound(m) => write!(f, "not found: {m}"),
            Self::Cancelled => write!(f, "operation cancelled"),
        }
    }
}

impl std::error::Error for GlitchikError {}

pub type Result<T> = std::result::Result<T, GlitchikError>;

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn display_unsupported_contains_provider_and_capability() {
        let e = GlitchikError::Unsupported {
            provider: "spotify",
            capability: "playback",
            reason: "Web API has no audio streams".into(),
        };
        let s = e.to_string();
        assert!(s.contains("spotify"));
        assert!(s.contains("playback"));
        assert!(s.contains("Web API"));
    }

    #[test]
    fn constructors_work() {
        assert_eq!(GlitchikError::network("x"), GlitchikError::Network("x".into()));
        assert_eq!(GlitchikError::storage("y"), GlitchikError::Storage("y".into()));
        assert_eq!(GlitchikError::Cancelled.to_string(), "operation cancelled");
    }
}
