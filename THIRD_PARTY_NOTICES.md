# THIRD_PARTY_NOTICES.md

Проект Glitchik лицензирован под GPL-3.0 (см. `LICENSE`). Чужие логотипы, ресурсы и
закрытый код в репозиторий не копируются.

## Зависимости Android

| Компонент | Версия | Лицензия | Использование |
|---|---|---|---|
| Jetpack Compose (BOM) | 2026.09.00 | Apache-2.0 | UI |
| Material 3 | 1.5.0-beta02 | Apache-2.0 | темы и компоненты |
| Material Icons Extended | BOM | Apache-2.0 | иконки |
| Activity Compose | 1.13.0 | Apache-2.0 | активности |
| Media3 (exoplayer, hls, session) | 1.11.1 | Apache-2.0 | воспроизведение |
| Coil 3 | 3.4.0 | Apache-2.0 | обложки |
| Guava | 33.4.8-android | Apache-2.0 | `ListenableFuture` |
| kotlinx-coroutines | 1.10.2 | Apache-2.0 | асинхронность |
| NewPipeExtractor | v0.26.5 | GPL-3.0 | YouTube и SoundCloud |
| kyant0 backdrop | 2.0.1 | см. POM артефакта | эффект Liquid Glass |

## Rust-ядро (`rust/`)

| Крейт | Лицензия | Использование |
|---|---|---|
| serde, serde_json | MIT / Apache-2.0 | JSON |
| ureq | MIT / Apache-2.0 | HTTP в Rust-ядре |
| sha2 | MIT / Apache-2.0 | хеширование |
| jni | MIT / Apache-2.0 | JNI-мост |

Rust-крейты `glitchik-core`, `glitchik-ffi`, `glitchik-cli` — часть проекта Glitchik
под GPL-3.0-or-later.

## Сторонние сервисы

- Spotify: официальный Web API, Authorization Code + PKCE. Защищённые потоки не
  воспроизводятся и не извлекаются.
- YouTube: NewPipeExtractor или официальный Data API v3 (по желанию пользователя).
- SoundCloud: собственный HTTPS-шлюз; Client Secret хранится только на сервере.
- TuneIn: публичный RadioTime OPML/JSON API (поиск станций и потоков) без ключа.
- SomaFM: публичный `channels.json` и прямые HTTPS-потоки без ключа.
- OpenRouter: API помощника. Ключ вводит пользователь; он хранится в приватных
  `SharedPreferences` приложения и не входит в APK или Git.

## Графика и звук

- Маскот Блобби, иконки и интерфейс — оригинальные наработки Glitchik.
- Голос маскота: основной — Android TextToSpeech (русский), запасной — процедурный
  синтез `GlitchikVoiceEngine`. Чужие записи не используются.
