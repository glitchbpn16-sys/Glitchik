# Статус интеграций Glitchik 0.26.0

## AI Hub
- OpenAI-compatible Chat Completions, Anthropic Messages и Gemini generateContent.
- Настройки endpoint, model ID и пользовательский API key хранятся зашифрованно AES/GCM с ключом Android Keystore.
- YouTube Data API key мигрирует из старого plaintext-параметра в Android Keystore; старое значение удаляется только после проверки нового.
- AI, Spotify, SoundCloud и YouTube credential stores исключены из облачного backup и device-to-device transfer; UI-настройки вынесены отдельно и сохраняются.
- Удалённые endpoint требуют HTTPS; cleartext допускается только для localhost и 127.0.0.1 локальных AI-серверов.
- История диалога ограничена 40 сообщениями; запросы отправляются напрямую с устройства выбранному провайдеру. Ключи и промпты не проходят через backend Glitchik.
- Glitchik не содержит встроенной модели и не обещает бесплатный тариф: доступность моделей, цены и квоты контролирует провайдер.

## Тексты песен
- Импорт принадлежащих пользователю LRC-файлов через системный picker.
- LRC сохраняется локально для отдельного Media3 media ID; временная позиция и активная строка синхронизируются с плеером.
- Поддерживаются metadata tags, signed offsets и несколько timestamp на строку.
- Внешний поиск и скачивание текстов песен не заявлены.

## Кэш Media3
- Ограниченный кэш HTTPS-потоков с лимитом 512 MiB и LRU eviction.
- Локальные file/content источники обходят дисковый сетевой кэш.
- Страница Settings показывает использованный объём и число ресурсов.
- Очистка требует паузы и удаляет только временные ресурсы кэша; пользовательские загрузки, плейлисты, история и медиатека не затрагиваются.

## Загрузки
- Внутренний список отображает только загрузки с маркером Glitchik из системного DownloadManager.
- Обновление прогресса активно только пока экран открыт; завершённые файлы можно открыть, незавершённые — отменить.
- SoundCloud OAuth downloads и прямые HTTPS media downloads используют общий маркер Glitchik.

## Spotify
- OAuth Authorization Code + PKCE, профиль, Liked Songs metadata и команды Spotify Connect.
- Воспроизведение защищённого аудио остаётся в официальном Spotify-приложении; Glitchik не получает raw audio stream и не скачивает Spotify-контент.

## SoundCloud
- OAuth 2.1 + PKCE через собственный HTTPS gateway, Android Keystore token storage, личные лайки и похожие треки.
- Воспроизведение доступных треков через официальный playback URL.
- Загрузка доступна только при downloadable=true и provider-issued download_url.

## YouTube / YouTube Music
- Публичный поиск, метаданные и разрешённые для воспроизведения потоки через NewPipe Extractor.
- Вход в Google-аккаунт, личные подписки и персональная библиотека не реализованы.
- Защищённые загрузки, обход рекламы и подписок не реализованы.

## Проверка
- GitHub Actions выполняет SoundCloud gateway tests, Android unit tests и сборку debug APK.
- Успешная сборка не заменяет тест на физическом устройстве. OAuth credentials провайдеров, Bluetooth/audio routing, тепловой режим и реальный расход батареи требуют отдельной проверки.
