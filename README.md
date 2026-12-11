# Глитчик (Glitchik) — 0.27.2

Native Android music player, package `com.glitchik.app`.

## Реализовано

- Kotlin, Jetpack Compose, Material 3 Expressive, AndroidX Media3 ExoPlayer и MediaSessionService.
- Локальная медиатека: импорт через системный picker и сканирование MediaStore; метаданные и доступные обложки.
- Очередь с shuffle/repeat, перемещением и удалением отдельных позиций без удаления файлов, локальные плейлисты, история прослушивания, фоновое воспроизведение и системные медиакнопки. Состояние очереди и режимы повтора/перемешивания сохраняются службой Media3.
- Системный эквалайзер Android, подключаемый к текущей аудиосессии.
- Экономное обновление прогресса: UI опрашивает позицию раз в секунду только во время воспроизведения; сохранение позиции в службе выполняется раз в 15 секунд и только пока плеер играет.
- Запрос аппаратного audio offload в Media3. Android использует его только для совместимых устройств и аудиоформатов; это не гарантирует одинаковую экономию батареи на всех телефонах.
- Поиск Spotify, YouTube Music, YouTube, SoundCloud, PeerTube, Bandcamp и media.ccc.de выполняется независимыми адаптерами параллельно. Spotify использует официальный каталог; SoundCloud — собственный HTTPS gateway; PeerTube/Bandcamp/media.ccc.de и резервный публичный поиск YouTube используют NewPipe Extractor v0.27.1 только для публичных данных и явно выбранных источников.
- YouTube и YouTube Music не передают аудио в Media3: выбранный результат открывается во встроенном официальном видимом YouTube IFrame Player. NewPipe используется только для публичных метаданных YouTube, не для извлечения аудиодорожки. Для PeerTube, Bandcamp и media.ccc.de поток запрашивается NewPipe только после явного выбора результата. SoundCloud продолжает использовать настроенный HTTPS gateway; NewPipe не служит обходным маршрутом для SoundCloud.
- Spotify OAuth Authorization Code + PKCE через Android callback `com.glitchik.app://spotify/callback`, профиль, синхронизация Liked Songs metadata с локальным атомарным кэшем, запуск выбранной композиции и команды «назад / пауза / play / далее» через официальный Web API на активном Spotify Connect-устройстве. Этот Redirect URI нужно зарегистрировать в Spotify Developer Dashboard. Аудио остаётся в Spotify.
- SoundCloud OAuth 2.1 + PKCE через собственный HTTPS gateway, зашифрованное хранение токенов Android Keystore, постраничная загрузка личных лайков с сохранением их metadata-кэша между запусками, получение похожих треков и воспроизведение доступных композиций в Media3.
- Загрузка прямых HTTPS-ссылок на аудио- и видеофайлы через Android DownloadManager. Для SoundCloud отдельный OAuth-маршрут скачивает только треки, у которых официальный API возвращает `downloadable=true` и `download_url`; имя файла берётся из ответа сервиса.
- Плеер: Media3 speed и независимый pitch с диапазоном 0.5x–2.0x, sleep timer на 15/30/45/60/90/120 минут с остановкой playback в сервисе, shuffle/repeat, очередь, LRC и системный EQ. M3U/M3U8 импортируются и экспортируются для локальных плейлистов через SAF; импорт проверяет доступность локальных URI, а сетевые/относительные пути пропускает.
- Адаптивный интерфейс: нижняя навигация в портретном режиме, NavigationRail в альбомном; Now Playing перестраивается в двухколоночный экран с очередью рядом с обложкой и контролами. Мини-плеер можно размещать сверху, снизу, сбоку или выбрать плавающую перетаскиваемую панель с сохранением позиции.
- Главная, поиск и настройки переработаны по задачам; длинные каталоги работают через LazyColumn. Настройки разделены на «Внешний вид», «Подключения», «Хранилище» и «Загрузки».
- Design Studio содержит 73 независимых пресета с отдельной геометрией, материалами поверхностей, глубиной, контурами и цветовыми системами; темы можно искать и фильтровать по типу поверхности.
- Светлые и тёмные темы выбираются по фактической яркости ARGB-поверхности. Настройка оформления едина для основного интерфейса, AI Hub, кэша, загрузок, LRC, Bloobby и экранов авторизации.
- AI Hub: OpenAI-compatible, Anthropic и Gemini протоколы, а также настроенные локальные Ollama/LM Studio endpoints. OpenRouter отключён в этой сборке и блокируется endpoint policy;
- Кэш Media3: ограниченный 512 MiB HTTPS-кэш потоков, предварительная загрузка следующего фрагмента, просмотр размера и количества ресурсов, безопасная очистка при остановленном воспроизведении. Очистка кэша не удаляет файлы пользователя;
- Менеджер загрузок: список задач Glitchik из системного DownloadManager, отслеживание прогресса, открытие завершённых файлов и отмена незавершённых задач. Готовые файлы нельзя удалить из интерфейса менеджера;
- LRC: импорт собственных `.lrc`-файлов, отдельное хранение для каждого Media3 media ID, подсветка текущей строки по реальной позиции плеера, автопрокрутка и перемотка по нажатию на строку. поддерживаются OpenAI-compatible, Anthropic Messages и Gemini generateContent; диалог на 40 сообщений; API keys шифруются AES/GCM ключом Android Keystore.
- 73 отдельных оформления из `DesignPresets22.kt`: Liquid Glass, Material 3 Expressive, Neo Brutalism, Soft Minimal, Cyberpunk, Y2K, Neumorphism, Aurora, Oceanic, Sunset, Forest, Monochrome, Paper, Glassmorphism, Flat Design, Retro Arcade, Industrial, Pastel, High Contrast, Scandinavian, Holographic, Dashboard Pro, One UI concept, Music Bloom, Cinema Red, Evergreen, MySpoti, Amber Wave, Windows Fluent, Adwaita, Pure OLED · Mint, Soft Blue, Edge Cyan, Retro Ember, Symphony Violet, Carbon Indigo, Pixel Lavender, Mono Type, Teal Minimal, Neon Coral, Square Amber, Matrix Green, Porcelain Day, Sakura Paper, Cream Paper, Arctic Light, Mist Blue, Chalk White, Matcha Garden, Forest Canopy, Deep Forest, Sea Glass, Ocean Depth, Desert Sage, Studio Graphite, Hi-Fi Copper, Waveform Azure, Vinyl Warm, Cassette Chrome, Mixer Amber, Phono Burgundy, CRT Phosphor, DOS Amber, Terminal Violet, Pixel Arcade, Synthwave, Vapor Dusk, Electric Lime, Ruby Night, Lavender Fog, Aurora Polar, Sunset Peach, Cobalt Noir. У каждой темы собственные цвета и геометрия; стили доступны как независимые пресеты, а не смешаны в одну оболочку.

## AI Hub

Локальные Ollama/LM Studio endpoints допускают обычный HTTP только на `localhost` и `127.0.0.1`; Android Network Security Config запрещает cleartext для остальных адресов. Удалённые модели подключаются по HTTPS.

AI Hub is an API client, not a bundled model. The user supplies the model ID and, for hosted services, their own provider key. Keys are encrypted with an AES/GCM key held by Android Keystore. Spotify, SoundCloud, AI and YouTube credentials are excluded from Android cloud backup and device transfer because their Keystore encryption keys are device-bound; users reconnect or re-enter provider keys after restoring the app. Non-secret UI preferences are stored separately. Remote endpoints require HTTPS; plaintext HTTP is accepted only for loopback hosts for local Ollama/LM Studio. Requests are sent directly from the device to the selected provider; no Glitchik backend proxies prompts or credentials. Availability, model names, quotas and free tiers are controlled by each provider and can change. No provider key is committed to this repository.

## Реальные границы интеграций

**YouTube / YouTube Music.** При наличии пользовательского YouTube Data API v3 key приложение запрашивает только метаданные; для YouTube Music используется категория Music. Без ключа публичный каталог YouTube не запрашивается. Выбранный ролик воспроизводится во встроенном видимом YouTube IFrame Player внутри Glitchik. Аудио не извлекается отдельно, фонового воспроизведения и офлайн-копий нет; реклама и штатные элементы YouTube Player не удаляются и не изменяются. Видеоролики с запретом встраивания, возрастными, региональными или иными ограничениями могут не запуститься. Это не вход в Google-аккаунт и не синхронизация личной истории, подписок, рекомендаций или личной библиотеки YouTube Music.

**SoundCloud.** Поиск, получение разрешённого потока и личные лайки проходят через настроенный HTTPS gateway. Android-клиент не использует NewPipe как fallback для SoundCloud. Вход в личный аккаунт использует официальный OAuth 2.1 + PKCE через Cloudflare Worker; `SC_CLIENT_SECRET` остаётся на сервере. Скачивание включается только при `downloadable=true` и наличии `download_url` в ответе API. Для работы нужны серверные `SC_CLIENT_ID` и `SC_CLIENT_SECRET`, а также зарегистрированный redirect URI; условия выдачи новых API credentials определяет SoundCloud.

**Spotify.** Вход, профиль, Liked Songs, поиск по отдельному Spotify-фильтру, выбор треков и кнопки управления отправляют официальные Web API-команды на активное Spotify Connect-устройство. Для этого нужны Premium/активное устройство и scope `user-modify-playback-state`. OAuth callback — `com.glitchik.app://spotify/callback`; его нужно добавить в Redirect URIs именно того Spotify Developer app, чей Client ID указан в `SpotifyOAuthClient`. Spotify остаётся аудиодвижком: Web API не предоставляет стороннему приложению raw-аудио для Media3.

**Загрузки.** YouTube / YouTube Music playback работает во встроенном официальном видимом плеере, Spotify content остаётся в Spotify. SoundCloud download доступен только для треков, которые сам официальный API помечает `downloadable=true` и выдаёт им `download_url`; gateway дополнительно проверяет это условие перед выдачей файла. Прямая ссылка на произвольную страницу стримингового сервиса не принимается.

Таким образом, текущая версия синхронизирует и сохраняет локальные metadata-снимки Spotify Liked Songs и SoundCloud Likes после официальной авторизации; это не облачная синхронизация и не загрузка аудио из Spotify. В приложении нет рекламных SDK, рекламных блоков, рекламного идентификатора или собственной системы показа рекламы. Реклама и ограничения, принадлежащие самим музыкальным платформам, остаются в официальных плеерах и не блокируются Glitchik. Личная библиотека YouTube Music пока не синхронизируется: доступен публичный поиск метаданных и встраиваемое воспроизведение результатов. Подробные ограничения, загрузки и отсутствие встроенной рекламы описаны в [docs/PROVIDER_SYNC_AND_DOWNLOADS.md](docs/PROVIDER_SYNC_AND_DOWNLOADS.md).

## Сторонний код и лицензии

Glitchik распространяется под GPL-3.0. В текущей сборке используется NewPipe Extractor v0.27.1 (GPL-3.0-or-later) для публичного поиска и выбранных открытых источников; приватные API, DRM обход и скрытое YouTube/Spotify/SoundCloud audio extraction не применяются. Сторонних рекламных SDK и встроенных рекламных блоков нет.

- `DesignPresets22.kt` и `design-system/tokens.json` содержат дизайн-токены и независимые темы Glitchik.
- Компоненты Material 3, адаптированные по мотивам Metrolist, остаются под GPL-3.0; исходные уведомления сохранены в `docs/THIRD_PARTY_NOTICES.md`.
- Все provider adapters используют только заявленные официальные API/SDK и собственные маршруты, для которых настроены credentials и разрешения.

Публичный GitHub-репозиторий не означает автоматического разрешения на копирование кода, картинок, аудио, шрифтов, логотипов или экранов. Для каждой будущей зависимости нужно отдельно проверять лицензию, происхождение и совместимость.
## Сборка APK

Текущая версия приложения: `0.27.2` (`versionCode 31`). Требуется JDK 17 и Android SDK 37:

```bash
gradle --no-daemon :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает debug APK при push в ветки, перечисленные в workflow, и при pull request. Сборка должна пройти unit tests, Android lint, debug APK build и emulator smoke test; успешная компиляция сама по себе не означает, что приложение проверено на реальном телефоне. Артефакт публикуется как `Glitchik-debug-apk`.

## Основные файлы

- `app/src/main/java/com/glitchik/app/MainActivity.kt` — адаптивный UI, поиск, маршрутизация источников и локальная медиатека.
- `app/src/main/java/com/glitchik/app/UiLayoutPolicy.kt` — политика адаптивного плеера и классификация яркости поверхностей.
- `app/src/main/java/com/glitchik/app/FloatingPanelPositionPolicy.kt` и `app/src/main/java/com/glitchik/app/ui/FloatingPlaybackPanel.kt` — ограничение координат и плавающая панель управления.
- `app/src/main/java/com/glitchik/app/integration/ProviderLibraryStore.kt` — атомарное локальное хранение metadata-снимков подключённых библиотек.
- `app/src/main/java/com/glitchik/app/CatalogSearchRequestGate.kt` — защита поиска от устаревших ответов.
- `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt` — публичный поиск и выбранные потоки PeerTube/Bandcamp/media.ccc.de.
- `app/src/main/java/com/glitchik/app/ExtractorDownloadPolicy.kt` — политика разрешённой загрузки PeerTube.
- `app/src/main/java/com/glitchik/app/playlists/M3uPlaylistCodec.kt` — ограниченный M3U/M3U8 parser и exporter.
- `app/src/main/java/com/glitchik/app/playlists/SmartPlaylistEngine.kt` — локальные smart mixes из истории.
- `app/src/main/java/com/glitchik/app/player/PlaybackTuningPolicy.kt` и `SleepTimerPolicy.kt` — ограничения speed/pitch и sleep timer.
- `app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt` — официальный Spotify OAuth/Web API.
- `app/src/main/java/com/glitchik/app/integration/SoundCloudOAuthClient.kt` — OAuth 2.1 + PKCE, Keystore token storage, лайки и streams.
- `app/src/main/java/com/glitchik/app/integration/SoundCloudConnectActivity.kt` — экран SoundCloud, Media3 playback, creator-authorized DownloadManager downloads.
- `backend/soundcloud-gateway/src/index.js` — server-side token exchange and SoundCloud API proxy.
- `app/src/main/java/com/glitchik/app/player/PlaybackService.kt` — Media3, MediaSession, audio offload и состояние очереди.
- `app/src/main/java/com/glitchik/app/DesignPresets22.kt` — 73 пресета палитры и геометрии.
- `app/src/main/java/com/glitchik/app/lyrics/` — LRC parser, локальное хранение текстов и экран синхронизации.
- `app/src/main/java/com/glitchik/app/ai/` — AI provider catalog, secure credential storage, HTTP clients and Compose chat UI.
- `design-system/tokens.json` — переносимые токены оформления для Android и дизайн-инструментов.

См. также: [сравнительный аудит offline/online-плееров](docs/PLAYER_FEATURE_AUDIT_RU.md), [главный промпт разработчика](docs/GLITCHIK_MASTER_PROMPT_RU.md), [инструкция по сборке и настройке](docs/BUILD_AND_SETUP_RU.md).


См. также: [сравнительный аудит offline/online-плееров](docs/PLAYER_FEATURE_AUDIT_RU.md), [главный промпт разработчика](docs/GLITCHIK_MASTER_PROMPT_RU.md), [инструкция по сборке и настройке](docs/BUILD_AND_SETUP_RU.md).
