# Changelog

## 0.8.2
- Added a quick-access launcher section for ChatGPT, Gmail, Google Calendar, Canva, Adobe Creative Cloud, AI voice documentation, OpenArt, Picsart, GitHub, Ramus, Adalo, Spotify, Figma and OpenAI Platform.
- Clearly labels these as external launch links, not account connections or embedded ChatGPT capabilities.
- Added Android Lint to the CI verification pipeline and retained its HTML/XML report artifacts.
- Improved external-volume music scanning and made individual document-provider metadata errors non-fatal during batch import.


## Unreleased

- Removed the generic direct-HTTPS downloader and its Wi-Fi-only setting. The app no longer offers a broad arbitrary-URL file download mechanism; local file import and authorised online-only direct-audio playback remain.
- Renamed the visible design profiles with original, neutral names to reduce the risk of brand confusion; the palette and layout behaviour remain independent Glitchik work.
- Added user-authorised direct HTTPS audio-stream playback for standalone audio files and internet-radio endpoints. The app does not download, cache for offline listening, or persist these remote URLs.
- Added playback-speed persistence and Media3 playback resumption for local queues, including current position, repeat and shuffle. Resumption is an explicit user action; playback is not auto-started on app launch.
- Added repeat-one mode and a speed control from 0.75× to 2×.
- Disabled Android automatic app-data backup because the local library contains device-specific content URIs; themes remain transferable by explicit JSON export/import.
- Added draft privacy, terms, copyright/complaint-handling, dependency-notice and release-compliance documents. They must be completed and reviewed before public distribution.

- Rebuilt the immersive now-playing screen as a conventional music player: clean album artwork without the mascot overlay, readable track metadata, seek bar, transport controls, and a visible upcoming-track preview.
- Added direct queue access from the player; selecting a listed track starts it, and the queue action opens the full library/queue view.
- Added Settings as a bottom-navigation destination so the screen is discoverable without relying only on the header gear.
- Persisted the Wi-Fi-only download choice in Preferences DataStore; it now controls actual DownloadManager requests and survives restarts.
- Added an online-only direct HTTPS audio-stream input for sources that permit third-party playback; those URLs are not written to the local Room library or playback-resume snapshot.
- Added a persistent keep-screen-on option that applies Android's window flag only while Glitchik is in the foreground.
- Kept Spotify Platform OAuth disabled for this teen build; service shortcuts are explicitly identified as external handoffs, not authenticated integrations.

- Made the full player discoverable even with an empty library: the home screen always exposes an explicit full-player button, and the mini-player surface opens the player when tapped.
- Added an immersive now-playing mode that hides the app header and bottom navigation, with a dedicated back control to return to the app.


- Expanded profile previews and implemented per-profile player composition, artwork geometry, navigation silhouette, and media-library density rather than palette-only styling.
- Added independent component overrides and persistent energy-saving mode.
- Added playful, capricious Blobby TTS lines; speech is tap-triggered and idle motion is slowed in energy saver.
- Added official-app handoffs for YouTube Music, SoundCloud, VK, Discord, Steam, Telegram, and Spotify; these are not presented as authenticated accounts.
- Disabled Spotify Platform OAuth/Connect in this teen build in accordance with Spotify's rule to block known or suspected child users from Spotify Platform access.
- Documented provider API prerequisites; SoundCloud app credentials currently require Artist Pro and a server-side confidential-client exchange.

- Added 13 independently designed appearance profiles, including styles inspired by the user's requested music and community apps.
- Added persistent custom HEX controls for the primary accent, background, and panel surfaces.
- Added versioned JSON import/export so users can back up and move their appearance profiles between devices.
- Added a persistent corner-radius control with profile-default reset.
- Expanded Design Studio with separate Liquid Glass / Material 3 Expressive rendering choices and selectable surface materials.
- Clarified that local playback is ad-free within Glitchik, continues through MediaSessionService, and direct-file downloads require permission to save the file.

- Added Room-backed persistence for the local library. Selected document URIs and basic track metadata are stored; media files remain in their original locations.
- Restore the saved local library into Media3 on app startup without automatically starting playback.
- Added Preferences DataStore for visual preset, accent, and surface settings, including one-time migration from the prior SharedPreferences file.
- Added KSP and Room build dependencies.
 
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