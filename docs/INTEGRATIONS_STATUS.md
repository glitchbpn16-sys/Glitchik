# Статус источников Glitchik 0.21.0

## YouTube Music / YouTube

- Публичный поиск: NewPipe Extractor.
- Метаданные: название, автор, ссылка, обложка и продолжительность, если источник их возвращает.
- YouTube Music audio: extractor пытается разрешить поток; доступный HTTPS URL передаётся Media3.
- YouTube videos: открываются официальным приложением YouTube или браузером.
- Не реализовано: вход в Google-аккаунт, импорт подписок/Liked Music, персональные рекомендации и offline download.

## SoundCloud

- Публичный поиск и stream resolution: NewPipe Extractor.
- Воспроизведение: доступный поток передаётся Media3 внутри приложения.
- Не реализовано: авторизация аккаунта, импорт личной библиотеки/лайков и рекомендации.
- Не реализовано: сохранение извлечённых потоков как MP3/других файлов.

## Spotify

- OAuth: Authorization Code + PKCE.
- Получение профиля и Liked Songs metadata через Spotify Web API.
- Локальное воспроизведение возможно при совпадении метаданных с файлом из локальной медиатеки.
- Не реализовано: передача raw Spotify audio stream в Media3. Spotify API не предоставляет такой endpoint.
- Spotify playback control в этой версии остаётся на стороне официального приложения Spotify.

## DownloadManager

Принимаются прямые HTTPS URL отдельных аудио/видеофайлов с известным расширением. Ссылки на страницы Spotify/YouTube/SoundCloud не принимаются. Extractor-returned playback URL не считается разрешением на скачивание.

## Дизайн / лицензии

- Material 3 Expressive / системная динамическая палитра.
- Девять схем Material 3 из GPL-3.0 проекта PGAxis/MusicPlayer (Music.axs).
- Самодельный mascot artwork/TTS удалён.
- Портрет: bottom navigation; альбомная ориентация: NavigationRail.
- Подробности в `docs/THIRD_PARTY_NOTICES.md`.
