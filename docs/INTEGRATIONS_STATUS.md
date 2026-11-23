# Статус источников Glitchik 0.22.0

## YouTube Music / YouTube

- Публичный поиск: NewPipe Extractor.
- Метаданные: название, автор, ссылка, обложка и продолжительность, если источник их возвращает.
- YouTube Music audio: extractor пытается разрешить поток; доступный HTTPS URL передаётся Media3.
- YouTube videos: открываются официальным приложением YouTube или браузером.
- Не реализовано: вход в Google-аккаунт, импорт подписок/Liked Music, персональные рекомендации и offline download.

## SoundCloud

- OAuth 2.1 + PKCE через HTTPS gateway; Client Secret находится только в Cloudflare secrets, access/refresh tokens и PKCE verifier шифруются Android Keystore.
- После подключения загружается профиль `/me`, постранично импортируются личные лайки `/me/likes/tracks`, а endpoint `/tracks/{urn}/related` используется для персонализированных в контексте выбранного трека рекомендаций.
- Пользовательские лайки с доступным потоком воспроизводятся в Media3 через официальный HLS URL; запрос выполняется с user token.
- Скачивание разрешено только когда официальный API возвращает `downloadable=true` и `download_url`; Worker проверяет оба поля повторно и пересылает provider-issued file.
- Публичный поиск использует NewPipe Extractor или gateway Client Credentials.
- Для OAuth нужны действительные `SC_CLIENT_ID`, `SC_CLIENT_SECRET` и зарегистрированный `SC_REDIRECT_URI`; без них личный вход не активируется.

## Spotify

- OAuth: Authorization Code + PKCE.
- Получение профиля и Liked Songs metadata через Spotify Web API.
- Локальное воспроизведение возможно при совпадении метаданных с файлом из локальной медиатеки.
- Не реализовано: передача raw Spotify audio stream в Media3. Spotify API не предоставляет такой endpoint.
- Внутренний экран Spotify Connect отправляет команды выбора трека, pause, resume, previous и next через официальный Web API; звук воспроизводит Spotify, не Media3.

## DownloadManager

DownloadManager принимает прямые HTTPS URL отдельных аудио/видеофайлов. Дополнительно SoundCloud gateway позволяет скачать только треки с официальным `downloadable=true` и `download_url`. YouTube extractor playback URL и Spotify content не используются как download endpoints.

## Дизайн / лицензии

- Встроены 22 пресета из `DesignPresets22.kt`, включая Material 3 Expressive, Liquid Glass, высококонтрастный, бумажный, неоновый и другие варианты.
- Радиусы компонентов назначаются из токенов выбранной темы.
- Самодельный mascot artwork/TTS удалён; портативные токены находятся в `design-system/tokens.json`.
- Портрет: bottom navigation; альбомная ориентация: NavigationRail.
- Подробности в `docs/THIRD_PARTY_NOTICES.md`.
