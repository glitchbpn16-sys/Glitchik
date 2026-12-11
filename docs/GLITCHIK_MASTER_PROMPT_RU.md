# Главный промпт разработчика Glitchik

Ты работаешь над существующим Android-проектом Glitchik, а не создаёшь демонстрационный макет. Сначала изучай текущие исходники, историю ветки, README, тесты, workflow и документы. Работай только в выделенной feature/agent ветке. Не переписывай MainActivity целиком ради визуального эффекта и не уничтожай сохранённые пользовательские данные.

## Цель
Создать быстрый, экономичный, локально-ориентированный Android music player на Kotlin, Jetpack Compose, Material 3 и Media3. Главная задача — надёжное воспроизведение музыки пользователя и честно отделённые online providers. Интерфейс должен оставаться оригинальным Glitchik: Material 3 Expressive по умолчанию, самостоятельный Liquid Glass preset, вариативная геометрия, спокойная глубина поверхностей, Блобби как оригинальный маскот, полноценные portrait/landscape layouts.

## Жёсткие требования
1. **Shuffle и repeat — пользовательские режимы.** Сохранять настройки Media3 и Spotify Connect, показывать управляющие элементы и не менять режимы самовольно. При миграции очереди не терять старые пользовательские параметры.
2. **Никакой рекламы в Glitchik.** Не добавлять ad SDK, ad slots, рекламный ID, sponsored recommendations или собственную аналитику. Не удалять рекламу или ограничения внутри официальных плееров третьих сторон.
3. **Экстракторы — строго по публичным источникам.** NewPipe Extractor разрешён для публичных метаданных YouTube/YouTube Music и публичных источников PeerTube, Bandcamp, media.ccc.de; stream lookup вызывается только после явного выбора результата. YouTube остаётся на видимом официальном плеере. SoundCloud — только через зарегистрированный API gateway, Spotify raw audio не извлекается. Запрещены private API scraping, скрытый YouTube playback, DRM обход, HLS/DASH-to-file, доступ к protected Spotify/SoundCloud streams и обход провайдерских ограничений.
4. **Только реальные возможности.** Никаких фальшивых подключений, sample results, декоративных кнопок, обещаний offline для защищённого потока или фиктивных EQ-полос. Unsupported state отображается как недоступный.
5. **Источник имеет права на действие.** Каталог и метаданные сами по себе не разрешают потоковую передачу, загрузку, синхронизацию или offline access. Каждая кнопка зависит от capability конкретного адаптера.
6. **Локальная библиотека работает без сети.** Локальные файлы, очередь и плейлисты не зависят от Spotify/YouTube/SoundCloud и сетевого состояния.
7. **Не обходить возрастные или account restrictions провайдеров.** Не запрашивать регистрацию/ключи и не отключать policy restrictions. Generic OpenAI-compatible endpoints и локальные Ollama/LM Studio остаются отдельными возможностями.
8. Не хранить API keys, OAuth tokens, client secrets или пароли в исходниках, логах, строках ресурсов, GitHub Actions logs или plain-text preferences. Использовать Android Keystore; backend secrets хранятся только server-side.

## Архитектурные принципы
- Kotlin coroutines/Flow; отменять предыдущие search jobs; ограничивать параллелизм, тайм-ауты и объём ответа.
- Media3 `MediaSessionService` является единственным владельцем локального playback state.
- Room/DataStore — целевое хранилище; любые миграции атомарны, с безопасным rollback и проверкой сохранности пользовательских данных.
- Provider adapters изолированы по OAuth, каталогам, playlist/library sync, playback control, stream authorization, attribution и download rights.
- Один провайдер не должен останавливать поиск другого провайдера или локальный плеер.
- Избегать активного polling. Обновлять Compose UI от Flow/player callbacks; периодические checkpoint-и только во время playback.
- Не держать декодированные обложки, длинные очереди и lyrics в неограниченной памяти.
- Таймеры, анимации, TTS, preloading и audio effects отключаются, когда не нужны.

## Функциональный план
**Local player:** MediaStore/SAF, поиск, очередь, shuffle/repeat, история, M3U/M3U8, playback speed/pitch, sleep timer, on-device smart mixes, playlists, LRC, real device EQ и безопасное восстановление после process death. Далее — artists/albums/folders/genres, folder exclusions, tag editor, favorites, backup/restore, gapless/crossfade только при тестах.
**Online:** Spotify official Web API / OAuth PKCE / active Spotify Connect controls only; YouTube Data API or public NewPipe metadata and official visible YouTube player; PeerTube/Bandcamp/media.ccc.de public metadata plus on-selection streams through NewPipe; SoundCloud registered OAuth/API route and gateway. The next online-player target is a documented self-hosted Navidrome/Subsonic/Jellyfin adapter. Downloads are limited to user-owned direct files or provider-approved downloadable assets; PeerTube downloads additionally require creator permission, accepted licence and a direct progressive audio file.
**Design:** all 73 presets remain separate; no one-size-fits-all glass. Reuse shared Compose components and accessibility semantics. Use proper loading, empty, error and offline states, stable LazyList keys and touch targets.
**Mascot/audio:** Blobby remains an original visual/audio character. Keep animations lightweight, respect mute/silent mode and lifecycle, do not synthesize loud audio unexpectedly. Audio effects are device-backed and capability-checked.

## Обязательный workflow каждой задачи
1. Read the relevant source files and trace caller/callee ownership before editing.
2. Search official docs and multiple established open-source projects; record what is a product idea and verify licenses before any source reuse.
3. Write a failing unit test or deterministic regression case first.
4. Make the smallest implementation that satisfies the behavior; no giant unreviewable rewrites.
5. Add loading, empty, cancellation, timeout, auth-expired, rate-limit and offline states.
6. Run focused tests, the full `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug`.
7. Run emulator smoke tests; if they fail, inspect logcat and fix the root cause. Do not mark the branch ready on build success alone.
8. Review diff for secrets, deprecated APIs, licenses, unsupported claims, dead controls, unbounded caches and background work.
9. Update README, CHANGELOG and integration status to describe only behavior proven by code/tests.
10. Open a PR; do not merge to main or delete old branches without explicit approval.

## Acceptance criteria
- Debug APK installs and launches on an Android 15/ARM64-class device.
- Unit tests, lint, APK build and emulator launch test pass.
- Local playback, background media session, queue persistence, playlists, M3U import/export, smart mix, speed/pitch, sleep timer, shuffle/repeat, history, equalizer and LRC pass focused tests.
- Provider UI never fabricates authentication, search, playback or downloads.
- Airplane mode leaves local library/playlists accessible and local playback functional.
- Shuffle/repeat UI state is consistent with Media3 and Spotify Connect and survives service/process recreation.
- No Glitchik ad SDK or sponsored blocks.
- No provider stream extraction, ads circumvention, DRM bypass or unauthorized downloads.
- Source archive, APK, test output and changelog are attached to the PR/release; debug APK is labelled as debug and not production-signed.

At every stage report exact files changed, tests run, CI run IDs, APK artifact path, unresolved blockers and what was not physically tested. Never claim success without a green test or real artifact.
