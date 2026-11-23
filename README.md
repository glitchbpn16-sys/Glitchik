# Глитчик (Glitchik) — 0.22.0

Native Android music player, package `com.glitchik.app`.

## Реализовано

- Kotlin, Jetpack Compose, Material 3 Expressive, AndroidX Media3 ExoPlayer и MediaSessionService.
- Локальная медиатека: импорт через системный picker и сканирование MediaStore; метаданные и доступные обложки.
- Очередь, локальные плейлисты, история прослушивания, shuffle/repeat, фоновое воспроизведение и системные медиакнопки.
- Системный эквалайзер Android, подключаемый к текущей аудиосессии.
- Экономное обновление прогресса: UI опрашивает позицию раз в секунду только во время воспроизведения; сохранение позиции в службе выполняется раз в 15 секунд и только пока плеер играет.
- Запрос аппаратного audio offload в Media3. Android использует его только для совместимых устройств и аудиоформатов; это не гарантирует одинаковую экономию батареи на всех телефонах.
- Поиск публичных каталогов YouTube Music, YouTube и SoundCloud через NewPipe Extractor v0.27.1. Метаданные результатов отображаются в приложении.
- Публичные аудиопотоки, которые extractor смог разрешить, передаются в Media3 и воспроизводятся внутри Глитчика. URL потоков временные и не сохраняются как локальные файлы.
- Spotify OAuth Authorization Code + PKCE, профиль, Liked Songs metadata, запуск выбранной композиции и команды «назад / пауза / play / далее» через официальный Web API на активном Spotify Connect-устройстве. Аудио остаётся в Spotify.
- Загрузка прямых HTTPS-ссылок на аудио- и видеофайлы через Android DownloadManager, с режимом «Только Wi-Fi».
- Поддержка портретной и альбомной ориентации: нижняя навигация в портретном режиме, NavigationRail в альбомном. Мини-плеер можно размещать сверху, снизу или сбоку.
- 22 встроенных пресета оформления из `DesignPresets22.kt`: Liquid Glass, Material 3 Expressive, Neo Brutalism, Soft Minimal, Cyberpunk, Y2K, Neumorphism, Aurora, Oceanic, Sunset, Forest, Monochrome, Paper, Glassmorphism, Flat Design, Retro Arcade, Industrial, Pastel, High Contrast, Scandinavian, Holographic и Dashboard Pro. У каждого пресета собственная палитра и радиусы компонентов; маскот не включён.

## Реальные границы интеграций

**YouTube / YouTube Music.** NewPipe Extractor используется для публичного поиска, метаданных и разрешения потоков для воспроизведения. Это не вход в Google-аккаунт и не синхронизация личной истории, подписок или рекомендаций. Обычные YouTube-видео открываются в официальном приложении или браузере.

**SoundCloud.** По умолчанию используются публичные каталоги NewPipe. Если в настройках задан HTTPS SoundCloud gateway с действительными серверными API credentials, поиск и разрешение разрешённого HLS-потока идут через официальный SoundCloud API. Это публичное приложение Client Credentials, а не вход в личный аккаунт; приватная библиотека и лайки не импортируются.

**Spotify.** Вход, профиль, Liked Songs, выбор треков и кнопки управления отправляют официальные Web API-команды на активное Spotify Connect-устройство. Для этого нужны Premium/активное устройство и scope `user-modify-playback-state`. Spotify остаётся аудиодвижком: Web API не предоставляет стороннему приложению raw-аудио для Media3.

**Загрузки.** Extractor-потоки YouTube/SoundCloud и защищённые Spotify-потоки не сохраняются как файлы. Встроенный DownloadManager принимает прямые HTTPS-ссылки на отдельные файлы, которые пользователь вправе сохранить. Ссылки на страницы стриминговых сервисов не принимаются.

Таким образом, текущая версия не заявляет единую авторизацию сразу для всех трёх сервисов, облачную синхронизацию личных библиотек или загрузку защищённого контента. Эти возможности требуют официальной авторизации и разрешённых API конкретного провайдера.

## Сторонний код и лицензии

Glitchik распространяется под GPL-3.0. В проект включены:
- NewPipe Extractor v0.27.1 — GPL-3.0-or-later, поиск и извлечение публичных метаданных/потоков YouTube и SoundCloud.
- Цветовые токены и Material 3 color schemes из PGAxis/MusicPlayer (Music.axs) — GPL-3.0.
- Паттерны Material 3 app bar и grouped cards из Metrolist — GPL-3.0.

Подробности, источники и перечень адаптированных файлов: [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md).

## Сборка APK

Требуется JDK 17 и Android SDK 37:

```bash
gradle --no-daemon :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает debug APK при push в ветки `integration/**`, `feature/**`, `fix/**` и другие заданные шаблоны, а также при pull request и ручном запуске workflow. Артефакт публикуется как `Glitchik-debug-apk`.

## Основные файлы

- `app/src/main/java/com/glitchik/app/MainActivity.kt` — UI, поиск, маршрутизация источников и локальная медиатека.
- `app/src/main/java/com/glitchik/app/NewPipeExtractorClient.kt` — NewPipe Extractor адаптер и HTTP downloader.
- `app/src/main/java/com/glitchik/app/integration/SpotifyOAuthClient.kt` — официальный Spotify OAuth/Web API.
- `app/src/main/java/com/glitchik/app/player/PlaybackService.kt` — Media3, MediaSession, audio offload и состояние очереди.
- `app/src/main/java/com/glitchik/app/DesignPresets22.kt` — 22 встроенных пресета палитры и геометрии.
- `design-system/tokens.json` — переносимые токены оформления для Android и дизайн-инструментов.
