# Сравнительный аудит offline- и online-плееров для Glitchik

Дата проверки репозиториев и README: 11 декабря 2026 года. Изучались актуальные функции, UX и архитектурные решения, а не просто названия приложений. Из чужих проектов не копировались изображения, логотипы, фирменные шрифты или аудиоресурсы.

| Плеер | Реальные идеи из текущих проектов | Что перенесено в Glitchik |
|---|---|---|
| Sona | Offline-first библиотека, Tracks/Artists/Albums/Genres/Folders, sort per tab, M3U import/export, очередь, sleep timer, остановка после текущего трека, LRC/TTML/QRC, backup/restore | M3U/M3U8 import/export и sleep timer. Вкладки Artists/Albums/Genres/Folders, tag editor и backup/restore пока остаются в backlog. |
| Chocola | Material 3 Expressive, пользовательские плейлисты, speed и pitch, repeat и sleep timer, компактный offline-first интерфейс | Media3 speed/pitch как раздельные параметры, независимый sleep timer, Material 3 Expressive как основной стиль |
| PixelPlayerOSS | Navidrome/Subsonic и Jellyfin как self-hosted библиотеки; local library, Room/DataStore, smart playlists, synced lyrics, backup/restore | Локальный «Часто слушаю» smart mix из истории. Navidrome/Subsonic/Jellyfin — следующий отдельный API-адаптер, пока не заявляется как подключённый. |
| OmniTune | Media3/MediaSession, background playback, synchronized lyrics, playlist и download workflows | Поддержка фонового воспроизведения, LRC и очереди уже в Media3; дополнительные lyric formats и crossfade требуют отдельной реализации. |
| SpotPlayer | Parametric EQ, ReplayGain, lyrics, A/B repeat, playback speed, sleep timer, waveform seekbar | Используется как backlog для измеримых audio tools; текущий EQ остаётся системным Android EQ и не выдаётся за parametric DSP. |

## Что есть в ветке 0.27.2
- Kotlin, Jetpack Compose, Material 3 Expressive и 73 независимых визуальных пресета; отдельный Spotify-style shell и Liquid Glass preset.
- Media3 ExoPlayer + MediaSessionService, local MediaStore/SAF библиотека, persistent queue, shuffle/repeat, история и системные медиакнопки.
- Независимая регулировка скорости и pitch в диапазоне 0.5x–2.0x; sleep timer сохраняется в службе воспроизведения и останавливает активный player.
- M3U/M3U8 parser/exporter, лимит 1 MiB/10 000 entries, import только читаемых локальных `content://`/`file://` URI.
- Smart mix «Часто слушаю» по локальной истории за 30 дней, без передачи истории на сервер.
- Системный Android EQ, локальные LRC-файлы, bounded Media3 cache и DownloadManager с проверкой допустимости источника.
- Spotify OAuth/Connect metadata/control; SoundCloud OAuth/API gateway; YouTube metadata + официальный видимый IFrame player; NewPipe public search и on-selection audio для PeerTube/Bandcamp/media.ccc.de.
- PeerTube offline download gated by creator `downloadEnabled`, allowed licence ID and direct progressive audio file.
- В Glitchik нет ad SDK, advertising ID, sponsored results или встроенных рекламных блоков.

## Что ещё не реализовано и не должно выглядеть готовым
1. Отдельные Artists/Albums/Genres/Folders detail screens, folder exclusions, per-tab sort, batch selection.
2. Favorites, полноценные dynamic playlists на нескольких правилах и backup/restore.
3. Navidrome/Subsonic/Jellyfin серверные подключения, remote sync и offline download.
4. Tag editor, ReplayGain, parametric EQ, A/B repeat и waveform seekbar.
5. Gapless/crossfade и остановка после текущего трека.
6. Дополнительные форматы synchronized lyrics (TTML/QRC), онлайн-поиск LRCLIB и кеширование синхронизированных текстов.
7. Реальные измерения батареи/температуры и проверка Bluetooth/headset routing на физическом устройстве.

Backlog не представлен как включённые кнопки. Каждая функция добавляется отдельным изменением с unit tests, проверкой API/лицензии и реальным device QA.

## Источники
- Sona — https://github.com/LhacenMed/Sona
- Chocola — https://github.com/sosauce/Chocola
- PixelPlayerOSS — https://github.com/PixelPlayerHQ/PixelPlayerOSS
- OmniTune — https://github.com/soupashh-ship-it/OmniTune
- SpotPlayer — https://github.com/xuneta/SpotPlayer
- NewPipe Extractor — https://github.com/TeamNewPipe/NewPipeExtractor

Сравнивались только публичные README/features и документы; чужой код, логотипы, иллюстрации, музыка, шрифты и звуковые ресурсы не переносились. NewPipe Extractor используется как отдельная GPL-3.0-or-later dependency с сохранением upstream license notice.
