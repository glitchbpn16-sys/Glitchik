## 0.22.0
- Queue editing: remove a track and move tracks up/down right from the queue list; the list follows the player timeline live.
- Playlist editing: rename a playlist and remove individual tracks via the per-playlist manage dialog.
- Library search: a filter field on the Tracks tab with the same transliteration/typo-tolerant fuzzy matching as global search.
- "Play by link": paste a public YouTube or SoundCloud URL into Search and play its audio through the same permitted stream path as search (no DRM bypass, no downloads from streaming services).
- MainActivity.kt split: TrackEntry moved to model/, palette and design presets to ui/theme/; unit tests added for FuzzySearch and wired into CI (`testDebugUnitTest` runs before assembleDebug in future batches).
- SoundCloud gateway: per-IP sliding-window rate limit (60 req/min by default, tunable via GATEWAY_RATE_LIMIT / GATEWAY_RATE_WINDOW_MS) and optional shared-secret mode via GATEWAY_TOKEN.
- Backups: YouTube API key, gateway URL and Spotify OAuth tokens are excluded from cloud backup and device transfer (backup_rules / data_extraction_rules).

## 0.21.1
- Spotify search requests 10 results instead of 20 — Development Mode apps are capped at 10 and the old limit could fail.
- System Back now returns to the Home tab instead of closing the app; the selected tab and search query survive screen rotation.
- Tapping the player notification opens the app (media session activity).
- Library scan on return is quiet: the toast only appears when the track set changed, and MediaStore entries are refreshed so deleted files disappear immediately.
- Download location toast on Android 9 and below now says the file lands in the app folder instead of Music/Glitchik.
- Removed the stale bootstrap/ blobs and the agent-apps workflow for the non-existent apps/ folder.

## 0.21.0
- Online playback now recovers on its own: when a network stream fails (for example, an expired SoundCloud URL), the player skips to the next track instead of stopping silently, with a cap of three consecutive skips.
- Search results for YouTube and SoundCloud gained an "add to queue" action that appends a track without interrupting the current playback; if the queue is empty the track starts immediately.
- Added a session volume slider to the Now Playing screen.
- The queue screen now mirrors the player queue live, including tracks added from search and automatic skips.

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

