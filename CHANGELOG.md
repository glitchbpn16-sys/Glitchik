## Unreleased — Design System 22, Reactive 2D Mascot and Adaptive Player
- Added 22 theme presets with independent palettes, corner-radius tokens and surface-style families.
- Added a dedicated design foundation module, theme-specific card previews and portable JSON tokens for all 22 presets.
- Added a lightweight 2D cel-shaded mascot renderer with feet, arms, mood expressions and a decorative scar/glow state.
- Added selectable pink Blobby, blue Bloop and violet Nox companions, each with distinct 2D face/hair/scarf styling and original TTS lines.
- Added local-time scene states for sunrise, daylight, sunset, twilight and night, plus walk, bicycle, dance, rock, pout and sleep poses.
- Added deterministic metadata reactions for the named track examples.
- Connected a Media3 PCM AudioProcessor for local RMS/spectral-centroid analysis; it passes samples through unchanged and keeps only short-lived aggregate features.
- Decimated the spectrum analysis and suspend mascot animation when paused, in battery saver or when system animations are disabled.
- Added Android Picture-in-Picture mode and compact mini-player presentation.
- Added landscape NavigationRail and responsive album-art height; declared the Activity resizable.
- Android PiP, tablet/foldable layout and aspect-ratio behavior remain unverified on physical devices; no custom draw-over-other-apps permission is requested.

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