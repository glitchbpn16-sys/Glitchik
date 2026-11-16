# Glitchik — hybrid music experience

Status: implementation brief for the existing 0.14.0 Android app.
Target branch: `integration/clean-room-provider-hub`.

## Product direction

Combine two complementary ideas without copying either product:
- **Spotufi-like product direction:** a clear multi-source music destination, source-aware search/results, queue continuity, and a coherent listening flow.
- **MySpoti-like engineering direction:** provider isolation, explicit capability contracts, independently managed integrations, and predictable extension boundaries.

The result remains Glitchik: local-first, battery-aware, Material 3 Expressive by default, with the existing Liquid Glass preset retained as a separate visual mode.

## Navigation proposal

1. **Главная** — recently played, continue listening, local favourites, and curated rows assembled only from sources that actually return data.
2. **Поиск** — one query field with per-provider result groups; each result keeps its provider identity and canonical source link.
3. **Источники** — provider connection state, supported capabilities, permissions and account actions.
4. **Медиатека** — local tracks, albums, artists, playlists and listening history. Local files remain distinct from remote catalog entries.
5. **Плеер** — artwork, playback controls, queue, lyrics availability, sleep timer and audio effects. The queue must never imply that protected streams from different providers can be mixed into one Media3 session.

## Provider behavior contract

Every provider exposes its own connection state and a capability set. The UI must not show Connect, Search, Play, Save offline, or playlist actions unless the adapter reports that the operation is implemented and authorized.

- Local files: native Media3 playback and offline access.
- Spotify: use documented APIs and official playback-control paths only; do not represent metadata access or remote control as permission to stream Spotify audio inside Glitchik.
- YouTube: metadata/search where authorized; playback remains in official YouTube surfaces unless a documented permitted integration explicitly allows more.
- SoundCloud: only registered-app API features and playback paths permitted for that app and track.

A provider error, expired login or rate limit must not block local playback or results from other providers.

## Visual language

Use a distinct Glitchik design system rather than reproducing third-party screens:
- expressive, editorial hierarchy with large section titles and compact source labels;
- artwork-led rows and a prominent current-listening area;
- rounded but varied geometry, not a wall of identical glass cards;
- restrained layered surfaces, subtle depth and source-specific accent markers;
- Material 3 Expressive and Liquid Glass remain independent presets;
- responsive layouts for narrow phones, landscape and larger screens;
- mini-player and bottom navigation must not overlap content or the system gesture area.

## Implementation sequence

1. Provider Hub UI shell and honest capability presentation.
2. Wire the shell to ProviderRegistry and real adapter state.
3. Build provider-specific auth and secure token storage.
4. Add isolated provider search with timeout, cancellation, rate-limit and empty-state handling.
5. Add source-aware result models and queue rules.
6. Refactor MainActivity into smaller feature/state modules before broad visual replacement.
7. Add tests and require a successful Android CI build before calling a stage complete.

## Quality gates

- Existing local playback, queue restore, playlists, history and equalizer continue to work.
- No fake connected states, fake search results, or inert controls.
- No credentials or client secrets in source control or APK resources.
- UI remains usable with no network and with every online provider disconnected.
- Test on Android 15 / Redmi Note 12 class hardware for startup, scrolling, background playback and battery behavior.
- Do not mark the APK ready until CI succeeds and installation/playback are verified on a device.
