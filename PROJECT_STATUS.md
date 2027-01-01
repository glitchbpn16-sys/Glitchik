# PROJECT_STATUS.md — состояние ветки `integration/designs-and-mascot`

Обновлено: 2027-01-01. Ветка: `integration/designs-and-mascot`.
Здесь описано только то, что есть в коде и проверено сборкой.

## Проверка

- `:app:compileDebugKotlin` — успешно.
- `:app:testDebugUnitTest` — успешно: `ActionRegistryTest` (11), `EqualizerPresetsTest` (9), `TrackSearchEngineTest` (7).
- `:app:assembleDebug` — успешно (JDK 17, compileSdk 37, build-tools 36.0.0).
- `cargo test --workspace --all-targets` в `rust/` — успешно: 166 тестов `glitchik-core`, 12 тестов `glitchik-ffi`.
- JNI-библиотека собрана локально `cargo ndk ... build --release -p glitchik-ffi` для `arm64-v8a`, `armeabi-v7a`, `x86_64` и упакована в debug APK (39 МБ). Исходники `.so` не коммитятся (`.gitignore`).
- Задача Gradle `:app:buildRustJni` запускает ту же команду Cargo; если `cargo-ndk` или NDK нет, задача пропускается, а приложение работает на Kotlin.
- Проверка на устройстве и эмуляторе не выполнялась.

## Что перенесено и работает в коде

### Оформление
- 18 тем (`VisualPreset`): Liquid Glass, Material You, Material 3 Expressive, Material 2,
  Material 3, Spotify-подобная, YouTube Music-подобная, SoundCloud-подобная,
  Glitch Original, Emerald, Cinema, Wave, Frosted Glass, AMOLED, Minimal, Pixel, Retro, Neon.
- Выбор темы сохраняется в `glitchik_preferences` (`visual_preset`).

### Маскот Блобби
- Оригинальный розовый маскот с морганием и анимацией рта во время речи.
- TTS на русском — основной голос, процедурный `GlitchikVoiceEngine` — запасной.
- В настройках есть тембр, громкость и проверка голоса.

### Glitchik AI (`assistant/`)
- `OpenRouterChatApi.kt` — потоковый SSE-клиент OpenRouter.
- `GlitchikAiScreen.kt` — экран чата, история на устройстве, ввод личного API-ключа.
- `ChatStorage.kt` — история диалогов и ключ в приватных `SharedPreferences`.
- `ActionRegistry.kt` — типизированные команды: плеер, темы, акцент, голос Блобби,
  таймер сна, плейлист, поиск по медиатеке.
- Вкладка «Глитчик AI» в нижней навигации. Команды, которые текущая версия маскота
  не поддерживает (стиль, настроение, смена компонентов), честно показывают сообщение.

### Эквалайзер (`core/equalizer/EqualizerPresets.kt`)
- 15 пресетов: Flat, Bass Boost, Deep Bass, Rock, Metal, Pop, Jazz, Vocal, Classical,
  Electronic, Hip-Hop, Lo-Fi, Gaming, Podcast, Custom.
- Пресет проецируется на реальные полосы системного эквалайзера Android.
- Кнопки пресетов добавлены на экран эквалайзера.

### Локальный поиск (`core/search/TrackSearchEngine.kt`)
- Заменил `FuzzySearch`: поиск без учёта регистра, нормализация диакритики и пунктуации,
  транслит кириллицы и терпимость к опечаткам, ранжирование по названию, исполнителю и альбому.
- Используется в «Медиатеке» и на экране «Поиск».

### Таймер сна
- `setSleepTimer(minutes)` останавливает воспроизведение через заданное время.
- В настройках есть кнопки 15 / 30 / 60 минут и «Выключить».
- Команда «таймер сна на N минут» работает через Glitchik AI.

### Источники и Rust
- TuneIn (`TuneInRadioApi`): публичный поиск станций и HTTPS-потоки без API-ключа.
- SomaFM (`SomaFmApi`): публичный каталог каналов и прямые HTTPS-потоки без API-ключа.
- Rust-ядро из PR #33: `rust/crates/glitchik-core`, `glitchik-ffi`, `glitchik-cli`
  (провайдеры Spotify, YouTube, YouTube Music, SoundCloud, TuneIn, cobalt).
- `rust/GlitchikRustBridge.kt` — JNI-мост; при отсутствии `.so` возвращает `unavailable`
  и не роняет приложение.
- Cargo в Gradle: `cargo ndk -t ... -o ... build --release -p glitchik-ffi`
  (без лишнего `-p <platform>`).

## Что не перенесено

- iHeartRadio и Twitch: в PR #33 нет их кода; публичный API iHeart нестабилен,
  Twitch требует OAuth-ключи. Не добавлялись, чтобы не делать нерабочие кнопки.
- YouTube-экран и PiP-активность из PR #33, Rust desktop/cli-аудио, Glitchik AI
  из других PR — вне рамок этой задачи.
- Проверка на реальном устройстве: звук TTS, радио-потоки и JNI требуют телефона.
