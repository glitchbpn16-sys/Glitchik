## 0.20.0
- Added bounded Media3 SimpleCache storage with LRU eviction and shared CacheDataSource for playback and cache warming.
- Enabled five-second Media3 playlist preloading for the next item and bounded HTTPS prefix warming.
- Added an extractor plugin interface and registry; Audius and Radio Browser adapters use their existing public endpoints.
- Added metadata-only cross-service matching and a HybridTrack model for local files, downloads, cached streams and live streams.
- Added LRC parsing with metadata, offsets, repeated timestamps and binary-search synchronization.
- Added a SponsorBlock timecode skip controller for supported MediaItems; separate official YouTube playback remains outside Glitchik's control.
- Added player hooks for play, pause, buffering, track changes and skips.
- Added unit tests for lyrics parsing, track matching and SponsorBlock segment control.

## 0.19.0
- Added Audius public catalog search and native Media3 streaming through the official track stream endpoint.
- Added Radio Browser station search, HTTPS-only non-HLS filtering, and station-click reporting before playback.
- Integrated Audius and internet radio into unified search and the provider settings overview.
- Bumped Android version to 0.19.0; CI continues to run unit tests, lint and APK assembly.

## 0.18.0
- Expanded Design Studio to ten independent visual presets with distinct color systems, surface treatment, and preview cards.
- Added the local-download marker to the library view for audio stored under Music/Glitchik.
- Added a unit test for the provider-search timeout and independent failure behavior.
- CI now installs the stable Android SDK 37 package and runs unit tests, Android Lint, and the debug APK build.
- Documented the current persistence boundary accurately: legacy UI stores remain active while Room receives a retained migration copy; no user data is deleted.

## 0.17.0
- Added a Room schema and transactional, one-time importer that copies legacy playlist, history, and queue data into a retained recovery database.
- The active UI stores still read and write the legacy SharedPreferences/JSON files; switching the runtime repositories to Room remains unfinished. Legacy values are not deleted.
- Moved appearance and API configuration preferences to Preferences DataStore.
- Added unified search across local files, connected Spotify catalog metadata, YouTube Data API metadata, and public PeerTube search. Online results retain their source links and do not become unauthorized Media3 streams.

## 0.16.0
- Added paginated access to the signed-in Spotify user's saved tracks through the official Web API (user-library-read scope).
- Added a saved-library status, progress updates, and a compact in-app preview with links back to Spotify.
- Added bounded Retry-After handling for Spotify API rate limits; no protected audio is downloaded or passed into Media3.
- Added provider-neutral adapter models, explicit capability declarations, and a registry that rejects duplicate provider IDs.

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