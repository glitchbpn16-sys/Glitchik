# THIRD_PARTY_NOTICES.md

Проект Glitchik лицензирован под GPL-3.0 (см. `LICENSE`). Лицензия проекта не
меняется без разрешения владельца.

В приложении используются только библиотеки, установленные как зависимости
Gradle. Исходный код библиотек в репозиторий не копировался, ресурсы и логотипы
сторонних сервисов не используются.

## Используемые зависимости

| Компонент | Источник | Версия | Лицензия | Использование |
|---|---|---|---|---|
| Jetpack Compose (ui, foundation, animation, ui-graphics) | androidx | Compose BOM 2026.09.00 | Apache-2.0 | весь UI |
| Material 3 | androidx | 1.5.0-beta02 | Apache-2.0 | тема, компоненты, Expressive |
| Material Icons Extended | androidx | BOM 2026.09.00 | Apache-2.0 | иконки интерфейса |
| Activity Compose | androidx | 1.13.0 | Apache-2.0 | активности |
| AndroidX Media3 (exoplayer, exoplayer-hls, session) | androidx/media | 1.11.1 | Apache-2.0 | воспроизведение, фон, сессия |
| Coil | coil-kt/coil | 3.4.0 | Apache-2.0 | загрузка локальных обложек |
| Guava | google | 33.4.8-android | Apache-2.0 | `ListenableFuture` контроллера |
| kotlinx-coroutines | Kotlin | 1.10.2 | Apache-2.0 | асинхронные операции, поток SSE |
| Gradle | Gradle | 9.4.1 | Apache-2.0 | система сборки |
| Android Gradle Plugin | Google | 9.2.0 | Apache-2.0 | сборка Android |

Все перечисленные библиотеки — Apache-2.0, что совместимо с GPL-3.0 при
распространении производного произведения под GPL-3.0.

## Изученные открытые проекты

Эти репозитории рассматривались как источники архитектурных идей. Код из них
не копировался; сходство возможно только на уровне общих подходов Android.

| Проект | Источник | Лицензия |
|---|---|---|
| androidx/media | https://github.com/androidx/media | Apache-2.0 |
| android/compose-samples | https://github.com/android/compose-samples | Apache-2.0 |
| android/nowinandroid | https://github.com/android/nowinandroid | Apache-2.0 |
| material-foundation/material-color-utilities | https://github.com/material-foundation/material-color-utilities | Apache-2.0 |
| coil-kt/coil | https://github.com/coil-kt/coil | Apache-2.0 |
| Kotlin/kotlinx.coroutines | https://github.com/Kotlin/kotlinx.coroutines | Apache-2.0 |
| RetroMusicPlayer/RetroMusicPlayer | https://github.com/RetroMusicPlayer/RetroMusicPlayer | GPL-3.0 |
| TeamNewPipe/NewPipe | https://github.com/TeamNewPipe/NewPipe | GPL-3.0 |
| MetrolistGroup/Metrolist | https://github.com/MetrolistGroup/Metrolist | GPL-3.0 |
| fast4x/RiMusic | https://github.com/fast4x/RiMusic | GPL-3.0 |
| zt64/Hyperion | https://github.com/zt64/Hyperion | GPL-3.0 |

Перед заимствованием любого кода нужно заново проверить лицензию конкретного
файла, ветку и ресурсы. Проекты без лицензии не использовать.

## Сторонние сервисы

- Spotify: официальный Web API, Authorization Code + PKCE. Потоки не
  воспроизводятся и не извлекаются.
- YouTube: официальный Data API v3, только метаданные; просмотр — в официальном
  приложении.
- SoundCloud: собственный HTTPS gateway, Client Secret только на сервере.
- OpenRouter: API помощника, модель `nvidia/nemotron-3.5-super-vl:free`.
  Ключ вводит пользователь и хранится на устройлении.

## Графика и звук

- Маскот, иконки и интерфейс — оригинальные наработки Glitchik.
- Голос маскота синтезируется процедурно, чужие записи не используются.
- Данные анализа аудио берутся из собственного аудиопотока приложения; микрофон
  не запрашивается.
