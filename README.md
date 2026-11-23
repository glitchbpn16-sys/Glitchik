# Глитчик (Glitchik) — 0.21.0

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
- Spotify OAuth Authorization Code + PKCE, профиль, Liked Songs metadata и команда запуска Spotify track URI на активном Spotify Connect-устройстве через официальный Web API. После добавления playback scope пользователю нужно повторно согласиться на разрешение управления воспроизведением.
- Загрузка прямых HTTPS-ссылок на аудио- и видеофайлы через Android DownloadManager, с режимом «Только Wi-Fi».
- Поддержка портретной и альбомной ориентации: нижняя навигация в портретном режиме, NavigationRail в альбомном. Мини-плеер можно размещать сверху, снизу или сбоку.
- Темы Material 3: Material 3 Expressive с системной динамической палитрой и девять цветовых схем, адаптированных из GPL-3.0 Music.axs (Cyan, Grayscale, Ember, Aether, Phosphor, Chalk, Soleil, Bordo, Void).

## Реальные границы интеграций

**YouTube / YouTube Music.** NewPipe Extractor используется для публичного поиска, метаданных и разрешения потоков для воспроизведения. Это не вход в Google-аккаунт и не синхронизация личной истории, подписок или рекомендаций. Обычные YouTube-видео открываются в официальном приложении или браузере.

**SoundCloud.** Текущая интеграция NewPipe использует публичные каталоги и доступные потоки. Вход в личный SoundCloud-аккаунт и импорт приватной библиотеки пока не реализованы.

**Spotify.** Вход, метаданные и запуск трека на активном Spotify Connect-устройстве выполняются через официальный OAuth/Web API. Для запуска требуется scope `user-modify-playback-state`, повторное согласие пользователя и активное устройство Spotify. Аудио, кэширование и системные медиасобытия остаются на стороне Spotify; Spotify Web API не выдаёт стороннему Android-плееру обычный аудиофайл или поток для Media3. Отдельные in-app кнопки паузы/перемотки/следующего трека и список Connect-устройств пока не реализованы. Для полноценного in-app control требуется отдельная реализация официального App Remote/remote playback и активное устройство Spotify.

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
- `app/src/main/java/com/glitchik/app/theme/` — GPL-3.0 палитры Music.axs.
