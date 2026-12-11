# Глитчик (Glitchik) — 0.27.2

Native Android music player, package `com.glitchik.app`.

## Реализовано
- Kotlin, Jetpack Compose, Material 3 Expressive, AndroidX Media3 ExoPlayer и MediaSessionService.
- Локальная медиатека: импорт через системный picker и сканирование MediaStore; метаданные и доступные обложки.
- Очередь с последовательным воспроизведением, удаление отдельных позиций без удаления файлов, локальные плейлисты, история прослушивания, повтор, фоновое воспроизведение и системные медиакнопки. Перемешивание удалено из UI и отключено в службе воспроизведения.
- Системный эквалайзер Android, подключаемый к текущей аудиосессии.
- Инструменты Media3: скорость 0.75× / 1× / 1.25× / 1.5× / 2× и таймер сна 15 / 30 / 45 / 60 минут. Таймер продолжает работать при свёрнутом приложении, останавливает воспроизведение по окончании и очищается при остановке службы.
- Экономное обновление прогресса: UI опрашивает позицию раз в секунду только во время воспроизведения; сохранение позиции в службе выполняется раз в 15 секунд и только пока плеер играет.
- Запрос аппаратного audio offload в Media3. Android использует его только для совместимых устройств и аудиоформатов; это не гарантирует одинаковую экономию батареи на всех телефонах.
- Поиск Spotify, YouTube Music, YouTube, SoundCloud, PeerTube, Bandcamp и media.ccc.de выполняется независимыми адаптерами параллельно. Spotify ищет в официальном каталоге. YouTube Data API v3 используется при наличии API key; без ключа NewPipe даёт только публичные метаданные. NewPipe также ищет публичные PeerTube, Bandcamp и media.ccc.de результаты. Публичный аудиопоток для этих трёх источников разрешается только после выбора результата. SoundCloud остаётся на отдельном официальном OAuth/API gateway.
- YouTube и YouTube Music не передают аудио в Media3: выбранный результат открывается во встроенном официальном видимом YouTube IFrame Player. NewPipe не извлекает аудио YouTube. PeerTube, Bandcamp и media.ccc.de могут передать публичный HTTPS-аудиопоток в Media3 после выбора результата. SoundCloud-потоки разрешаются только настроенным HTTPS gateway; временные URL не сохраняются как локальные файлы.
- Spotify OAuth Authorization Code + PKCE через Android callback `com.glitchik.app://spotify/callback`, профиль, синхронизация Liked Songs metadata с локальным атомарным кэшем, запуск выбранной композиции и команды «назад / пауза / play / далее» через официальный Web API на активном Spotify Connect-устройстве. Этот Redirect URI нужно зарегистрировать в Spotify Developer Dashboard. Аудио остаётся в Spotify.
- SoundCloud OAuth 2.1 + PKCE через собственный HTTPS gateway, зашифрованное хранение токенов Android Keystore, постраничная загрузка личных лайков с сохранением их metadata-кэша между запусками, получение похожих треков и воспроизведение доступных композиций в Media3.
- Загрузка прямых HTTPS-ссылок на аудио- и видеофайлы через Android DownloadManager. Для PeerTube отдельная загрузка доступна только при включённом автором скачивании, подходящей лицензии и наличии прямого прогрессивного аудиофайла. Для SoundCloud отдельный OAuth-маршрут скачивает только треки, у которых официальный API возвращает `downloadable=true` и `download_url`.
- Адаптивный интерфейс: нижняя навигация в портретном режиме, NavigationRail в альбомном; Now Playing перестраивается в двухколоночный экран с очередью рядом с обложкой и контролами. Мини-плеер можно размещать сверху, снизу, сбоку или выбрать плавающую перетаскиваемую панель с сохранением позиции.
- Главная, поиск и настройки переработаны по задачам; длинные каталоги работают через LazyColumn. Настройки разделены на «Внешний вид», «Подключения», «Хранилище» и «Загрузки».
- Design Studio содержит 73 независимых пресета с отдельной геометрией, материалами поверхностей, глубиной, контурами и цветовыми системами; темы можно искать и фильтровать по типу поверхности.
- Светлые и тёмные темы выбираются по фактической яркости ARGB-поверхности. Настройка оформления едина для основного интерфейса, AI Hub, кэша, загрузок, LRC, Bloobby и экранов авторизации.
- AI Hub: OpenAI-compatible, Anthropic и Gemini протоколы, а также настроенные локальные Ollama/LM Studio endpoints;
- Кэш Media3: ограниченный 512 MiB HTTPS-кэш потоков, предварительная загрузка следующего фрагмента, просмотр размера и количества ресурсов, безопасная очистка при остановленном воспроизведении. Очистка кэша не удаляет файлы пользователя;
- Менеджер загрузок: список задач Glitchik из системного DownloadManager, отслеживание прогресса, открытие завершённых файлов и отмена незавершённых задач. Готовые файлы нельзя удалить из интерфейса менеджера;
- LRC: импорт собственных `.lrc`-файлов, отдельное хранение для каждого Media3 media ID, подсветка текущей строки по реальной позиции плеера, автопрокрутка и перемотка по нажатию на строку. Поддерживаются OpenAI-compatible, Anthropic Messages и Gemini generateContent; диалог на 40 сообщений; API keys шифруются AES/GCM ключом Android Keystore.
- 73 отдельных оформления из `DesignPresets22.kt`: Liquid Glass, Material 3 Expressive, Neo Brutalism, Soft Minimal, Cyberpunk, Y2K, Neumorphism, Aurora, Oceanic, Sunset, Forest, Monochrome, Paper, Glassmorphism, Flat Design, Retro Arcade, Industrial, Pastel, High Contrast, Scandinavian, Holographic, Dashboard Pro, One UI concept, Music Bloom, Cinema Red, Evergreen, MySpoti, Amber Wave, Windows Fluent, Adwaita, Pure OLED · Mint, Soft Blue, Edge Cyan, Retro Ember, Symphony Violet, Carbon Indigo, Pixel Lavender, Mono Type, Teal Minimal, Neon Coral, Square Amber, Matrix Green, Porcelain Day, Sakura Paper, Cream Paper, Arctic Light, Mist Blue, Chalk White, Matcha Garden, Forest Canopy, Deep Forest, Sea Glass, Ocean Depth, Desert Sage, Studio Graphite, Hi-Fi Copper, Waveform Azure, Vinyl Warm, Cassette Chrome, Mixer Amber, Phono Burgundy, CRT Phosphor, DOS Amber, Terminal Violet, Pixel Arcade, Synthwave, Vapor Dusk, Electric Lime, Ruby Night, Lavender Fog, Aurora Polar, Sunset Peach, Cobalt Noir. У каждой темы собственные цвета и геометрия; стили доступны как независимые пресеты, а не смешаны в одну оболочку.

## AI Hub

Локальные Ollama/LM Studio endpoints допускают обычный HTTP только на `localhost` и `127.0.0.1`; Android Network Security Config запрещает cleartext для остальных адресов. Удалённые модели подключаются по HTTPS.

AI Hub is an API client, not a bundled model. The user supplies the model ID and, for hosted services, their own provider key. Keys are encrypted with an AES/GCM key held by Android Keystore. Spotify, SoundCloud, AI and YouTube credentials are excluded from Android cloud backup and device transfer because their Keystore encryption keys are device-bound; users reconnect or re-enter provider keys after restoring the app. Non-secret UI preferences are stored separately. Remote endpoints require HTTPS; plaintext HTTP is accepted only for loopback hosts for local Ollama/LM Studio. Requests are sent directly from the device to the selected provider; no Glitchik backend proxies prompts or credentials. Availability, model names, quotas and free tiers are controlled by each provider and can change. No provider key is committed to this repository.

## Реальные границы интеграций

**YouTube / YouTube Music.** При наличии пользовательского YouTube Data API v3 key приложение запрашивает только метаданные; для YouTube Music используется категория Music. Без ключа NewPipe используется только для публичного поиска метаданных. Выбранный ролик воспроизводится во встроенном видимом YouTube IFrame Player внутри Glitchik. Аудио не извлекается отдельно, фонового воспроизведения и офлайн-копий нет; реклама и штатные элементы YouTube Player не удаляются и не изменяются.

**PeerTube / Bandcamp / media.ccc.de.** NewPipe Extractor v0.27.1 используется для публичного поиска и выбранных открытых HTTPS-аудиопотоков. PeerTube поддерживает отдельный download flow только при `downloadEnabled=true`, разрешённой Creative Commons/public-domain лицензии и прямом прогрессивном аудиофайле. Bandcamp и media.ccc.de в этой версии — playback-only.

**SoundCloud.** Поиск, получение разрешённого потока и личные лайки проходят через настроенный HTTPS gateway. Android-клиент не использует NewPipe как fallback для SoundCloud. Вход в личный аккаунт использует официальный OAuth 2.1 + PKCE через Cloudflare Worker; `SC_CLIENT_SECRET` остаётся на сервере. Скачивание включается только при `downloadable=true` и наличии `download_url` в ответе API.

**Spotify.** Вход, профиль, Liked Songs, поиск по отдельному Spotify-фильтру, выбор треков и кнопки управления отправляют официальные Web API-команды на активное Spotify Connect-устройство. Spotify остаётся аудиодвижком: Web API не предоставляет стороннему приложению raw-аудио для Media3.

**Загрузки.** Spotify content остаётся в Spotify; YouTube / YouTube Music работает через встроенный официальный видимый плеер. SoundCloud download доступен только при `downloadable=true` и наличии `download_url`; PeerTube download дополнительно проверяет флаг автора, лицензию и progressive direct audio. Прямая ссылка на произвольную страницу стримингового сервиса не принимается.

В приложении нет рекламных SDK, рекламных блоков, рекламного идентификатора или собственной системы показа рекламы. Реклама и ограничения, принадлежащие самим музыкальным платформам, остаются в официальных плеерах и не блокируются Glitchik.

## Сторонний код и лицензии

Glitchik распространяется под GPL-3.0. NewPipe Extractor v0.27.1 подключён под лицензией GPL-3.0-or-later и используется в ограниченных публичных сценариях: поиск метаданных YouTube, а также поиск и воспроизведение открытых публичных аудиопотоков PeerTube, Bandcamp и media.ccc.de. Он не используется для извлечения аудио YouTube, Spotify или SoundCloud. PeerTube-загрузка дополнительно проверяет флаг `downloadEnabled`, лицензию и прямой прогрессивный audio file URL.

- `DesignPresets22.kt` и `design-system/tokens.json` содержат дизайн-токены и независимые темы Glitchik.
- Компоненты Material 3, адаптированные по мотивам Metrolist, остаются под GPL-3.0; исходные уведомления сохранены в `docs/THIRD_PARTY_NOTICES.md`.

## Сборка APK

Текущая версия приложения: `0.27.2` (`versionCode 31`). Требуется JDK 17 и Android SDK 37:

```bash
gradle --no-daemon :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает debug APK при push в ветки, перечисленные в workflow, и при pull request. Сборка должна пройти unit tests, Android lint, debug APK build и emulator smoke test; успешная компиляция сама по себе не означает, что приложение проверено на реальном телефоне.

## Основные файлы

- `app/src/main/java/com/glitchik/app/MainActivity.kt` — адаптивный UI, поиск, маршрутизация источников и локальная медиатека.
- `app/src/main/java/com/glitchik/app/player/PlaybackConfigurationPolicy.kt` — миграция старого состояния очереди к последовательному воспроизведению без shuffle.
- `app/src/main/java/com/glitchik/app/player/PlayerToolsPolicy.kt` и `SleepTimerController.kt` — циклы скорости Media3 и таймер сна.
- `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt` — публичный поиск метаданных и разрешённые открытые аудиопотоки PeerTube/Bandcamp/media.ccc.de.
- `app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt` — официальный Spotify OAuth/Web API.
- `app/src/main/java/com/glitchik/app/integration/SoundCloudOAuthClient.kt` — OAuth 2.1 + PKCE, Keystore token storage, лайки и streams.
- `app/src/main/java/com/glitchik/app/player/PlaybackService.kt` — Media3, MediaSession, audio offload и состояние очереди.
