## 0.21.0
- Fixed queue restore: when short-lived SoundCloud streams are excluded from the persisted queue, the saved current index is now translated into the shorter list instead of pointing at the wrong track (with unit tests).
- Fixed playlists: ephemeral SoundCloud stream URLs are no longer saved into local playlists (including via "add queue to playlist"); legacy entries are skipped with an explanation. Listening history is now written only by PlaybackService and never stores SoundCloud stream URLs.
- Fixed online search: the three providers now run in parallel with per-provider timeouts, and starting a new search cancels the previous one instead of racing it. Removed a pointless delay before the Spotify 429 error.
- Fixed Spotify login: the loopback callback server closes on cancellation (no more hung logins after leaving the browser), port-in-use and timeout now produce actionable messages, the OAuth `state` check is constant-time, token refresh is single-flight under a mutex, and API responses are size-capped.
- Fixed library scanning: MediaStore is auto-scanned once per process without a toast on every foreground return; scans are cancellable coroutines instead of a raw thread.
- SoundCloud gateway: shared in-flight token request, one retry with a fresh token on upstream 401, per-IP rate limiting, upstream timeouts, and errors exposed as `error_description` so the app can show them. Added node tests for the gateway.
- Added Android unit tests (queue index math, catalog artist matching — including the blank-artist false match), a Gradle Wrapper (9.4.1), CI test/lint steps, a gateway test workflow, and Dependabot.
- Interface normalized to the standard music-player layout: four-tab bottom navigation including Settings, bottom mini-player only, flat neutral dark Material 3 palette (green accent by default on new installs), removed the animated mascot/TTS and decorative side docks. Added a launcher icon and backup rules that keep Spotify tokens and the YouTube API key out of cloud backups.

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