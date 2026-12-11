## 0.27.2
- Restored NewPipe Extractor v0.27.1 for public YouTube/YouTube Music metadata and selected PeerTube, Bandcamp and media.ccc.de public sources. YouTube audio extraction remains excluded; SoundCloud retains its separate API gateway.
- Restored shuffle/repeat controls and persisted Media3 playback modes.
- Added bounded M3U/M3U8 import/export for local playlists and local URI access validation.
- Added independent Media3 playback speed and pitch controls, service-owned sleep timer, and on-device most-played smart mix from local history.
- Added regression tests for M3U codec/location policy, smart playlist ranking, speed/pitch bounds and sleep timer deadlines.
- VersionCode 31, versionName 0.27.2.

## 0.27.1
- Enforced sequential playback: removed shuffle controls, discard legacy shuffle preference during restore, persist shuffle as false and revert system shuffle requests.
- Spotify play/resume commands issued by Glitchik explicitly set shuffle=false before starting playback.
- Removed NewPipe Extractor and unsupported PeerTube/Bandcamp/media.ccc.de extractor-based search, playback and download routes.
- YouTube and YouTube Music catalogue search now use only the official YouTube Data API v3 and require a configured API key; no page-extraction fallback remains.
- Disabled the OpenRouter preset and reject openrouter.ai plus subdomains in custom AI endpoint validation in this age-restricted build.
- Added sequential playback and endpoint-policy regression tests; updated provider and download boundary documentation.
- VersionCode 30, versionName 0.27.1.

## 0.27.0
- Rebuilt Home around search, local media and independent service entry points; replaced the previous repeated-card layout with source tiles and task-oriented settings sections.
- Reworked Now Playing for portrait and landscape: landscape uses a split artwork / controls / queue composition; portrait keeps a vertical, scrollable player.
- Converted search and theme catalogues to lazy lists; added theme name search and surface-family filters for all 73 presets.
- Added distinct surface treatments for glass, aurora, holographic, gradient, neon, brutal, pixel, outline, industrial and pastel theme families. The visual presets now change geometry, borders, depth and surface treatment in addition to colour.
- Fixed light/dark Material scheme selection using actual ARGB luminance, and aligned theme preferences across main, AI Hub, cache, downloads, lyrics, mascot, Spotify and SoundCloud screens.
- Search requests for Spotify, YouTube and SoundCloud now run concurrently; starting a new query cancels the previous request and stale results cannot overwrite the latest search.
- Search source selection is preserved across recreation; the keyboard Search action works during an active search, and the previous query is identified when the text field changes.
- Use the configured YouTube Data API v3 key for official metadata search; without a key, retain a public metadata-only fallback. YouTube results always open in the official player and are not converted into in-app audio streams.
- Require the configured HTTPS SoundCloud gateway for catalogue search and authorized stream resolution; remove the hidden NewPipe fallback from the in-app SoundCloud path.
- Fix Compose item identity for repeated queue entries and guard MediaController callbacks from a released connection future.
- Added individual queue-item removal from the full queue and Now Playing upcoming list without deleting the local audio file.
- Capped provider catalogue JSON responses at 2 MiB and moved the YouTube API key to the `x-goog-api-key` request header.
- Add confirmation before clearing the queue/history or deleting a playlist/imported LRC file. These actions do not delete underlying music files.
- Add system Back handling, preserve navigation/settings state, and allow retrying a search while the previous request is still running.
- Add unit tests for adaptive layout, light/dark surface classification and stale search request invalidation; run CI for `refactor/**` branches.
- Bump Android version to 0.27.0 (versionCode 29).

## 0.26.0
- Added a generic Android Keystore-backed AES/GCM store for user API credentials and migrated the legacy YouTube API key out of plaintext preferences.
- Split non-secret UI preferences from legacy preference storage; excluded encrypted AI/OAuth credential stores and the legacy file from cloud backup and device transfer.
- Hid the YouTube API key field by default in Settings.
- Added an in-app downloads screen backed by Android DownloadManager.
- The manager filters only Glitchik-tagged requests, displays progress/status and opens completed files.
- Cancellation is available only for pending, running or paused tasks; completed downloads are intentionally preserved.
- Tagged SoundCloud-authorized downloads consistently so they appear beside direct-file downloads.

## 0.25.0
- Added a cache-management screen showing bounded Media3 streaming-cache usage and resource count.
- Added explicit cache clearing with confirmation; downloaded user files, playlists, history and local library are not touched.
- Cache clearing is blocked while playback is active and runs off the main thread.
- Added the cache screen to Settings and corrected the visible design catalogue count to 73.

## 0.24.0
- Expanded the active design selector from 22 to 73 independent visual presets; retained the 22 current presets and restored 51 distinct palettes from the earlier theme catalogue.
- Added user-imported, per-track LRC lyrics with position-synchronized highlighting, auto-scroll and tap-to-seek.
- Added Android Network Security Config: cleartext is disabled globally and enabled only for localhost / 127.0.0.1 local model servers.
- Restricted app-level local HTTP endpoint policy to the same loopback hosts.
- Fixed missing Compose setContent import in the SoundCloud library activity.
- Added unit tests for LRC parsing and theme catalogue integrity.

## 0.23.0
- Added an in-app AI Hub for OpenRouter, OpenAI-compatible providers, Anthropic, Gemini and local Ollama/LM Studio endpoints.
- Added multi-turn chat with bounded history and explicit API connection test.
- Encrypted provider configuration and API keys using AES/GCM with an Android Keystore key.
- Required HTTPS for remote AI endpoints; HTTP is limited to loopback addresses.
- Added endpoint policy unit tests and made Android CI run `:app:testDebugUnitTest` before building the APK.
- Fixed Android 17 / API 37 SDK package installation in GitHub Actions.

## 0.22.0
- Integrated 22 design presets and per-theme component corner radii; removed the old mascot renderer.
- Added portable 22-theme design tokens in JSON.
- Routed configured SoundCloud gateway for public search and official HLS stream resolution.
- Added SoundCloud OAuth 2.1 + PKCE, encrypted Android Keystore tokens, paginated personal liked tracks and custom-scheme callback.
- Added in-app SoundCloud Media3 playback and official creator-authorized downloads checked by `downloadable=true` and `download_url`.
- Added Spotify Connect pause, resume, previous, next and tap-to-play saved tracks.
- Kept expiring provider streams out of local playback queue, library and playlists.
- Updated integration and third-party licensing documentation.

- Integrated 22 theme presets and per-theme component corner radii; no mascot renderer is included.
- Added the 22-theme design tokens as a portable JSON file.
- Wired configured SoundCloud API gateway into public catalogue search and playable HLS stream resolution.
- Added Spotify Connect pause, resume, previous, next and tap-to-play saved tracks.
- Kept expiring provider streams out of the persisted local queue, listening library and local playlists.
- Updated integration and third-party license documentation.

## 0.14.0
- Added an Android system Equalizer attached to the active Media3 audio session.
- Read supported band count, center frequencies and milliBel level range from the device effect; UI displays values in dB.
- Persisted enable state and band levels locally, and report unavailable/unsupported sessions instead of rendering fake controls.
- Avoided redundant band-level writes while sliders are being adjusted.

## 0.13.0
- Added device-local listening history recorded by MediaSessionService while audio is playing, including background playback.
- Added recent-played list with timestamps, replay action and clear-history action in the Library.
- Bounded history to 500 events and coalesced duplicate player callbacks.

## 0.12.0
- Added local playlists persisted on the device using an isolated JSON-backed store.
- Added create-from-queue, play-all, append-current-queue and delete actions in the Library.
- Kept playlist storage isolated from Compose so it can be migrated to Room later.

## 0.11.0
- Reduced Compose playback-position polling from 500 ms to 1 second while playing.
- Stopped periodic persistence scheduling while playback is paused.
- Split lightweight 15-second position checkpoints from full queue serialization; the queue JSON is now rebuilt on meaningful player/queue events rather than every timer tick.

## 0.10.0
- Added four persisted mini-player placement modes: top, bottom, left and right.
- Added compact vertical side docks with artwork, track metadata, playback progress and Play/Pause.
- Hid the mini-player on the full player screen to preserve usable space.

## 0.9.0
- Added an Android MediaStore-backed local music library with metadata and album-art lookup.
- Separated the library catalogue from the active playback queue.
- Rebuilt the home screen, library rows, search results, queue rows and mini-player layout.
- Made Material 3 Expressive the default theme and adjusted full-player artwork height for different displays.

## 0.8.0
- Persist the local playback queue, current item, playback position, shuffle and repeat modes.
- Restore the queue after service/process recreation without automatically starting playback.
- Rebuild the Activity queue UI from the connected MediaController.

## 0.7.1
- Stabilized track row identity in home, search and queue lists using source URI keys.
- Added button semantics and meaningful accessibility descriptions to clickable track cards.
- Kept the entire card surface as the playback hit target.

# Changelog

## 0.7.0 — YouTube entry point and Blobby mascot
- Added a dedicated YouTube tab with query-based handoff to the official YouTube app or browser.
- Added the original animated glass-blob mascot to Home, the player artwork, the mini-player, and YouTube entry screen.
- Added an optional Russian Android Text-to-Speech greeting with a higher, playful pitch. It is an original voice treatment, not a copy of a game character's voice.
- Kept YouTube playback, controls, advertising, and offline features inside the official YouTube experience. No extraction, background playback, or downloading.
- Aligned the native build with AGP 9.1 built-in Kotlin support.

# Изменения Glitchik 0.6.1

- Начат Design Studio: два базовых движка оформления, независимо выбираемые акцентные цвета и материалы поверхностей.
- Настройки палитры и поверхностей сохраняются между запусками.
- Расширен системный DownloadManager для прямых HTTPS-аудио- и видеофайлов поддерживаемых форматов.
- Оригинальные файлы сохраняются без перекодирования; у приложения нет искусственного лимита размера.
- Добавлен переключатель «Только Wi-Fi» для крупных загрузок.
- Добавлено подтверждение права пользователя на сохранение файла.
- Ссылки на страницы стриминговых сервисов и потоковое извлечение не поддерживаются.
- Добавлена документация по оригинальности интерфейса, ограничениям интеграций и отложенному YouTube-режиму.
- Версия приложения: 0.6.1 (versionCode 7).