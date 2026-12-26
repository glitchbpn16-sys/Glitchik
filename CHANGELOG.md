## 0.22.0
- Home and player redesigned after the Aura / Liquid Wave web concepts: time-of-day greeting, hero №1 card with cover-adaptive tint, quick-start actions, weekly chart, Audius carousels, Playlists of the Week, offline studio card, Fresh Underground grid and All-Time Hits (Audius `time=allTime`).
- New player styles `Aura` and `Liquid Wave` (Liquid Wave is the new default; its screen is tinted by the current artwork's dominant color and uses the waveform progress).
- Chart/hero/playlist taps now play with a real queue, so next/previous walk the list.
- Android 5.0 (API 21) support restored: libraries downgraded to the last API-21 lines (Compose 1.7.5, Material3 1.3.1, Media3 1.4.1, Coil 3.0.4, coroutines 1.8.1), minSdk back to 21 — installs on ASUS ZE500KL again.
- CI helper scripts for diagnostics live in `scripts/` (fetch-sdk-package, diag-tail, ci-failures, run-gradle).

## 0.21.0
- New pure-Kotlin `:extractors` module: Audius public API (trending, search, streaming, creator-allowed downloads with ID3 tags + artwork), SoundCloud gateway parser, direct/HLS media classifier, own JSON parser. Fully unit-tested.
- Smart search: layout conversion (EN↔RU), transliteration both ways, Damerau–Levenshtein typo tolerance, suggestions, search history, ranked local results.
- Player: 19 styles with own geometry (button shapes, artwork radius, linear/thick/waveform progress), swipe gestures on artwork, sleep timer, LRCLIB lyrics with synced highlighting, favorites, Media3 stream cache (256 MB LRU).
- Glitchik Connect: UDP LAN discovery, 6-digit PIN pairing, AES-256-GCM control channel (PBKDF2 key derivation), track/queue transfer with position, remote transport, state mirroring.
- Mascot Blobby: moods (dancing/sleepy/thinking/excited), chattiness + volume settings, original Russian phrases per event; lives on artwork.
- Design Studio: player style picker, corner radius and surface transparency sliders, preset export/import via clipboard, undo and reset.
- minSdk 24 (Android 7.0; current Compose libraries require API 24+); adaptive launcher icon added.
- CI: unit tests gate the build, optional permanent release signing from GitHub Secrets, automatic Release publication on `v*` tags.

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