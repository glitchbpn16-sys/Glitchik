# Glitchik 0.21.0 preview build

This branch combines the existing Media3 player and local library with the Design Studio shell, provider catalogue adapters, playback cache/preloading, AI provider hub, playback-only AI controls, and LRC display.

The Android CI workflow is the source of truth for build verification. A feature is not considered verified until the matching commit passes unit tests, Android lint, and debug APK assembly.

The generated debug APK is intended for device testing. It is not a production-signed release. Provider credentials must be supplied by the user and must never be committed to the repository.

Known integration boundaries:
- Spotify and YouTube catalogue APIs expose metadata and official-service handoff; they do not grant access to protected third-party audio streams.
- SoundCloud requires the separately deployed gateway and valid developer credentials.
- AI provider connectivity requires user-supplied API credentials or a supported local endpoint.
- Device playback, login, battery and UI behavior still require a real-device smoke test.
