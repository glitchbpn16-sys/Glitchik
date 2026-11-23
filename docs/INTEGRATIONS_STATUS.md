# Статус источников Glitchik 0.22.0

## YouTube Music / YouTube

- Публичный поиск: NewPipe Extractor.
- Метаданные: название, автор, ссылка, обложка и продолжительность, если источник их возвращает.
- YouTube Music audio: extractor пытается разрешить поток; доступный HTTPS URL передаётся Media3.
- YouTube videos: открываются официальным приложением YouTube или браузером.
- Не реализовано: вход в Google-аккаунт, импорт подписок/Liked Music, персональные рекомендации и offline download.

## SoundCloud

- Публичный поиск и stream resolution: NewPipe Extractor.
- При заполненном HTTPS gateway используется официальный SoundCloud API: поиск доступных playable tracks и получение HLS URL непосредственно перед воспроизведением.
- Воспроизведение доступного потока передаётся Media3 внутри приложения.
- Gateway использует server-side Client Credentials, не пользовательский OAuth: личная библиотека, приватные треки, лайки и персональные рекомендации не реализованы.
- Не реализовано: сохранение извлечённых потоков как MP3/других файлов.

## Spotify

- OAuth: Authorization Code + PKCE.
- Получение профиля и Liked Songs metadata через Spotify Web API.
- Локальное воспроизведение возможно при совпадении метаданных с файлом из локальной медиатеки.
- Не реализовано: передача raw Spotify audio stream в Media3. Spotify API не предоставляет такой endpoint.
- Внутренний экран Spotify Connect отправляет команды выбора трека, pause, resume, previous и next через официальный Web API; звук воспроизводит Spotify, не Media3.

## DownloadManager

Принимаются прямые HTTPS URL отдельных аудио/видеофайлов с известным расширением. Ссылки на страницы Spotify/YouTube/SoundCloud не принимаются. Extractor-returned playback URL не считается разрешением на скачивание.

## Дизайн / лицензии

- Встроены 22 пресета из `DesignPresets22.kt`, включая Material 3 Expressive, Liquid Glass, высококонтрастный, бумажный, неоновый и другие варианты.
- Радиусы компонентов назначаются из токенов выбранной темы.
- Самодельный mascot artwork/TTS удалён; портативные токены находятся в `design-system/tokens.json`.
- Портрет: bottom navigation; альбомная ориентация: NavigationRail.
- Подробности в `docs/THIRD_PARTY_NOTICES.md`.
