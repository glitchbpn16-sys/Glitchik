# Сборка Glitchik и установка APK без Android Studio

**Текущая версия:** 0.27.2 · versionCode 31 · пакет `com.glitchik`.

## Что потребуется
- Аккаунт GitHub с доступом к `glitchbpn16-sys/Glitchik`.
- Интернет для GitHub Actions и Gradle dependencies.
- Android 8.0+ (проект использует `minSdk 24`); контрольная платформа — Android 15 / ARM64.

## Сборка через GitHub Actions
1. Открой GitHub-репозиторий Glitchik.
2. Переключись на ветку `agent/glitchik-clean-0.27.1` (релизная ветка 0.27.2).
3. Открой вкладку **Actions** и выбери workflow **Android APK**.
4. Запусти **Run workflow**, если доступен ручной запуск; иначе новый commit в ветке автоматически запустит CI.
5. Дождись зелёного статуса для unit tests, Android lint, debug APK build и emulator smoke test.
6. Открой успешный run и скачай artifact `Glitchik-debug-apk`. Отдельно скачай source archive, если он опубликован workflow.
7. Распакуй APK ZIP на телефоне. Проверь имя пакета `com.glitchik.app`.

Если workflow красный, открой упавший job и его log. Не устанавливай APK, если build не завершился успешно. Успешная компиляция не означает, что приложение прошло smoke test.

## Установка на Android
1. Скопируй `app-debug.apk` на телефон.
2. Открой файл через системный файловый менеджер.
3. Если Android показывает системный запрос на установку для этого файлового менеджера, разреши установку в системных настройках.
4. Подтверди установку. Для сканирования медиатеки потребуется системное разрешение на аудиофайлы.
5. Сначала проверь импорт одного локального файла, Play/Pause, перемотку, очередь и фоновое воспроизведение.

Не удаляй старую версию и данные, если Android сообщает о несовместимой подписи. Debug APK подписывается CI debug-ключом; это не production release и не гарантирует обновление поверх APK с другой подписью.

## Настройка музыкальных источников
**Spotify:** настрой собственное Spotify Developer app, Client ID и разрешённые OAuth scopes. Зарегистрируй callback `com.glitchik.app://spotify/callback`. Запуск и управление отправляются на активное Spotify Connect-устройство; Spotify audio не загружается в Media3. Требования тарифа и доступ к API определяет Spotify.

**YouTube / YouTube Music:** настрой YouTube Data API v3 key для официального поиска метаданных. Без ключа доступен публичный metadata fallback NewPipe. Результат воспроизводится в видимом официальном YouTube player. Отдельной аудиодорожки, фонового обхода или offline copy нет.

**PeerTube / Bandcamp / media.ccc.de:** доступны публичные каталоги NewPipe. Выбери результат, чтобы запросить поток и воспроизвести его внутри Media3. PeerTube download button появляется только для материалов, где автор включил download, лицензия разрешена, а источник возвращает прямой audio file. Bandcamp и media.ccc.de в этой версии — playback-only.

**SoundCloud:** потребуется собственный HTTPS gateway из `backend/soundcloud-gateway`, зарегистрированное приложение и серверные секреты `SC_CLIENT_ID` / `SC_CLIENT_SECRET`. Client secret хранится только в Cloudflare Worker secrets, не в APK, Gradle или Git.

Не помещай реальные API keys, OAuth tokens и secrets в source files, Gradle, README, Git commit, CI logs или screenshots. Не отправляй их в чат.

## AI Hub
AI Hub — API-клиент, а не встроенная нейросеть. В сборке доступны OpenAI-compatible, Anthropic и Gemini протоколы, а также локальные серверы Ollama/LM Studio в пределах сетевой политики приложения. Для любого внешнего провайдера соблюдай его действующие условия, возрастные требования и правила ключей; не используй аккаунт или credentials, если не удовлетворяешь этим условиям.

## Статус сборки
Это debug-сборка. Она не имеет production signing, app-store release process или автоматического обновления. Проверка на физическом телефоне должна быть выполнена отдельно; эмуляторный тест не следует выдавать за device QA.
