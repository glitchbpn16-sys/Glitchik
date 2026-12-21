# Glitchik Rust migration

## Status

The migration is incremental and runs on a separate branch. The current Android app is not yet a full Rust rewrite.

The first live Rust slice moves listening-history rules behind JNI:
- duplicate callback suppression (same URI inside 5 seconds);
- newest-first ordering;
- 500-event retention;
- JSON compatibility with the existing SharedPreferences format.

The platform-independent Rust core also contains domain primitives for playlists, queue-state normalization and provider playback policy. Listening-history processing and local-playlist JSON normalization are called by the Android runtime through JNI.

## Current language boundaries

| Area | Current implementation | Migration state |
|---|---|---|
| Listening-history rules | Rust core via JNI | Ported and wired |
| Playlist rules and JSON normalization | Rust core via JNI | Ported and wired; SharedPreferences remains the Android storage adapter |
| Queue invariants | Rust core | Ported; Media3 service still active |
| Provider playback policy | Rust core | Ported as domain rule; adapters not yet migrated |
| Compose UI and navigation | Kotlin / Jetpack Compose | Not migrated |
| Android MediaSession and ExoPlayer | Kotlin / AndroidX Media3 | Not migrated |
| MediaStore, SAF, permissions, DownloadManager | Android framework bridge | Not migrated |
| Android Equalizer and Keystore | Android framework bridge | Not migrated |
| Spotify OAuth and provider HTTP clients | Kotlin | Not migrated |

Android framework services remain at the platform boundary until their Rust replacements and device-level behavior can be verified. No existing screens or playback paths are removed in this phase.

## Build requirements

- Rust stable toolchain;
- Android SDK and NDK 27.2.12479018;
- cargo-ndk;
- JDK 17 and the repository Gradle version.

The Android Gradle preBuild task compiles glitchik-android for arm64-v8a, armeabi-v7a and x86_64. Native libraries are generated under app/src/main/jniLibs; they are build outputs and must not be committed.

## Verification

Run the Rust workspace checks from the repository root:

- cargo fmt --manifest-path native/Cargo.toml --all -- --check
- cargo test --manifest-path native/Cargo.toml --workspace --all-targets
- cargo clippy --manifest-path native/Cargo.toml --workspace --all-targets -- -D warnings

The Android workflow additionally compiles the JNI library and packages a debug APK. Device testing is still required for playback, media notifications, audio focus, permissions, OAuth redirects and process restoration.

## Migration order

1. Keep the existing app buildable and port deterministic domain logic with tests.
2. Move playlist, queue, provider and persistence orchestration to Rust, retaining narrow Android framework adapters.
3. Replace provider networking and credential/session coordination with Rust modules while keeping secrets in Android Keystore.
4. Rework the playback/media-session boundary and verify lock-screen controls, audio focus, Bluetooth and background behavior on real devices.
5. Choose and implement a Rust-driven Android UI architecture only after feature parity and accessibility requirements are specified.

A phase is complete only when its Rust tests, Android build and relevant device tests pass. The Rust CI formats its temporary checkout before running tests; committed source formatting will be enforced once the migration has settled. This branch is not ready to replace main until those checks pass.


## Cloudflare SoundCloud gateway

The SoundCloud gateway source has been replaced with a Rust workers-rs WebAssembly Worker. The Android API routes and Cloudflare secret names are preserved. Deployment remains an explicit Cloudflare operation and is not triggered by GitHub CI.
