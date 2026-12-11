# Аудит offline/online-плееров для Glitchik

Дата сравнительного аудита: 11 декабря 2026 года. Это функциональный обзор, а не разрешение копировать исходники, графику, логотипы, фирменные шрифты или звуковые ресурсы. Переносятся только самостоятельно реализованные продуктовые идеи после проверки лицензии и API.

| Плеер | Полезные продуктовые идеи | Применение в Glitchik |
|---|---|---|
| Sona | Tracks / Artists / Albums / Genres / Folders, сортировка, исключение папок, LRC/TTML/QRC, backup/restore | Расширенные вкладки библиотеки, фильтры папок, сортировка и безопасная резервная копия |
| Chocola | Material 3 Expressive, быстрый локальный поиск, folder blacklist, landscape, tag editor, SAF picker | Фильтры каталога, редактирование тегов с сохранением оригинала и компактный landscape player |
| Void Player | Offline-first, лёгкий интерфейс, аппаратные audio effects, tag editor, управление очередью | Локальный playback не зависит от сети; системные эффекты показываются только при реальной поддержке устройства |
| Convx | Adaptive UI, synced lyrics, sleep timer, speed, queue, network shares, crossfade | Таймер сна и скорость уже реализованы на Media3; серверные библиотеки и crossfade остаются отдельными задачами |
| PixelPlayer OSS | Раздельные local/remote каталоги, Subsonic/Navidrome/Jellyfin, независимые источники, gapless/crossfade | Использовать изоляцию remote adapters; проверить серверные протоколы, gapless/crossfade и backup/restore до добавления |
| OmniTune | Download manager, Media3 background playback, lyrics, Room/DataStore, playlists | Довести загрузки, миграцию persistence и тесты восстановления очереди |

## Уже присутствует в исходниках
- Kotlin + Compose + Material 3 Expressive; 73 независимых пресета, отдельный Liquid Glass стиль и адаптивная portrait/landscape компоновка.
- Локальная библиотека MediaStore/SAF, очередь, плейлисты, история, фоновое воспроизведение Media3.
- Android system equalizer на реальной аудиосессии; неподдерживаемые эффекты не имитируются.
- Импорт LRC и синхронизация строк с позицией; Media3 bounded cache; менеджер разрешённых загрузок.
- Playback speed 0.75×–2× и sleep timer 15–60 минут реализованы поверх Media3; shuffle удалён.
- NewPipe: публичные YouTube metadata fallback, PeerTube/Bandcamp/media.ccc.de search/playback; PeerTube downloads с проверкой creator flag/license/direct progressive audio.
- Spotify OAuth/Connect remote control, SoundCloud OAuth/gateway и официальный YouTube visible player; реальная доступность требует настройки credentials.
- Оригинальный маскот Blobby, лёгкие анимации и Android TTS.
- Нет ad SDK, рекламного ID или рекламных блоков в Glitchik.

## Что ещё не заявляется как готовое
1. Отдельные вкладки Artists / Albums / Genres / Folders и per-tab sorting.
2. Исключения папок и watcher изменений файловой системы поверх MediaStore.
3. Импорт/экспорт M3U/M3U8.
4. Tag editor с подтверждением записи и резервным копированием оригинальных метаданных.
5. Gapless/crossfade и audio modes — после тестов на реальном устройстве.
6. Таймер сна с fade-out перед паузой (текущий таймер останавливает воспроизведение без fade-out).
7. Subsonic/Navidrome/Jellyfin, SMB/WebDAV — отдельные разрешённые адаптеры с авторизацией и сетевыми тестами.
8. Полная миграция JSON/SharedPreferences в Room/DataStore без потери пользовательских данных.

Эти пункты — backlog, а не фиктивные кнопки. Они не должны появляться как включённые до реализации и тестов.

## Источники
- Sona: https://github.com/LhacenMed/Sona
- Chocola: https://f-droid.org/packages/com.sosauce.cutemusic/
- Void Player: https://f-droid.org/packages/com.tushar.voidplayer/
- Convx: https://github.com/cosmictaserdev-creator/Convx
- PixelPlayer OSS: https://github.com/PixelPlayerHQ/PixelPlayerOSS
- OmniTune: https://github.com/soupashh-ship-it/OmniTune
- NewPipe Extractor: https://github.com/TeamNewPipe/NewPipeExtractor

Сравнивались возможности продуктов и документация; код, графика, звуки, иконки и шрифты не копируются. Запрещены извлечение потоков из страниц, обход DRM, блокировка рекламы сторонних сервисов и неразрешённые загрузки.
