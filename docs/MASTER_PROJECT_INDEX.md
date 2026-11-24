# Единый индекс проектов, устройств и незавершённых задач

**Состояние на 24 ноября 2026 года.** Это сводка найденных материалов и фактических статусов, а не утверждение, что всё уже собрано или проверено на устройствах. Для каждого пункта отдельно указано: код/документ есть, проверка выполнена, или требуется действие пользователя.

Дополнительный единый каталог инструментов для РФ: [CREATOR_STUDY_WORKSTATION_RU.md](CREATOR_STUDY_WORKSTATION_RU.md) — монтаж и AI-агент, desktop mode, scrcpy, эмуляторы/QA, бесплатные API, музыка для роликов, обучение, работа и статус YouTube-канала.

Отдельный план YouTube-канала Glitch15 (аудит 24.11.2026, статистика загрузок, позиционирование, первые темы и частота публикаций): [CHANNEL_STARTUP_PLAN_RU.md](CHANNEL_STARTUP_PLAN_RU.md).

Инвентаризация внешних сайтов/API и план безопасного GitHub↔GitLab sync: [REPOSITORY_AND_PROVIDER_CONNECTIONS.md](REPOSITORY_AND_PROVIDER_CONNECTIONS.md).

## 1. Репозитории и интеграции

### GitHub

- [Glitchik](https://github.com/glitchbpn16-sys/Glitchik) — приватный основной Android-проект Kotlin/Compose/Material 3/Media3.
- [Gemini-on-ds](https://github.com/glitchbpn16-sys/Gemini-on-ds) — Discord/Telegram AI bridge, MCP и провайдеры моделей. [Draft PR #5](https://github.com/glitchbpn16-sys/Gemini-on-ds/pull/5) добавляет Groq, DeepSeek, Mistral, Cloudflare Workers AI, NVIDIA NIM, Cohere и SenseNova. Для head `1b854b9a7e4c22506a3d0973cbe71e3733ed5783` GitHub Actions run `45278378511` завершился success; PR description сообщает 33 passed, live-запросы к реальным аккаунтам провайдеров не тестировались.
- [OpenCode-Cloud](https://github.com/glitchbpn16-sys/OpenCode-Cloud) — приватное окружение OpenCode/Codespaces с закрытым портом 4096 и Basic Auth.

### GitLab

В подключённом аккаунте обнаружены два приватных проекта с названием `Glitch -project`. Оба пустые; ни зеркала Glitchik, ни истории коммитов там сейчас нет. GitLab не считается синхронизированным с GitHub.

### Открытые PR Glitchik

Все перечисленные ниже PR остаются отдельными ветками. Не объединять их автоматически: некоторые ветки расходятся по базам, а Android-сборка и реальный тест на Redmi не подтверждены.

| PR | Содержимое | Фактический статус |
|---|---|---|
| [#2](https://github.com/glitchbpn16-sys/Glitchik/pull/2) | Компонентные движки, 45 Design Studio профилей, DataStore и импорт/экспорт настроек, четыре положения мини-плеера | Открыт. Старый релизный срез 0.9.4; UI-тесты и релизная проверка ещё требуются |
| [#14](https://github.com/glitchbpn16-sys/Glitchik/pull/14) | Media3 SimpleCache (512 MiB LRU), preload, Audius/Radio Browser adapters, HybridTrack, LRC parser, SponsorBlock controller | Открыт. Не завершена UI-связка кэша и LRC, верификация на устройстве отсутствует |
| [#20](https://github.com/glitchbpn16-sys/Glitchik/pull/20) | GdShell, UI Builder, AI Hub, playback-only AI remote, LRC экран | Открыт. AI remote ограничен управлением текущим воспроизведением; полноценная Android-сборка не подтверждена |
| [#21](https://github.com/glitchbpn16-sys/Glitchik/pull/21) | Glitch Agent Connect и Jelly Bridge как отдельные Android-приложения; MCP, OpenCode client, AI provider profiles, trim/export | Открыт, draft; 235 commits ahead / 0 behind `integration/gdshell-tools-sheet` после merge-коммита синхронизации. GitHub вернул `mergeable=true`, но PR оставлен draft. Dedicated `agent-apps.yml` предназначен для unit tests и assembleDebug обоих приложений; на проверенном текущем head GitHub Actions runs и commit statuses не вернули запусков, поэтому Android build остаётся неподтверждённым. 31 профилей: Россия, Азия, Европа, США и локальные модели; включая GigaChat OAuth и Yandex AI Studio (Api-Key + ручной Model URI; MCP function calling поддерживается через OpenAI-compatible адаптер и подтверждение действия на устройстве). Каталог моделей для Yandex вводится вручную; Android CI и физическое устройство не тестировались |
| [#22](https://github.com/glitchbpn16-sys/Glitchik/pull/22) | 22 дизайн-пресета, 2D Блобби/Блуп/Нокс, реакции на треки и пассивный PCM-анализ | Открыт. PCM-анализ подключён к Media3; сохраняются только короткоживущие RMS/спектральный центроид. BPM и vocal-presence не вычисляются; нет теста батареи/температуры на телефоне |
| [#23](https://github.com/glitchbpn16-sys/Glitchik/pull/23) | 22 темы, NewPipe Extractor v0.27.1, Spotify Connect, SoundCloud OAuth 2.1 + PKCE и gateway, официально разрешённые SoundCloud downloads | Открыт. Нужны Worker secrets/развёртывание, Spotify/SoundCloud API доступ, Android build и физическое тестирование |

### Как понимать интеграции

- NewPipe Extractor используется в #23 для публичного каталога/метаданных и provider-returned stream playback. Это не Google account login, не личные подписки/лайки, не загрузка защищённых роликов и не обход DRM.
- Spotify Connect передаёт команды официальному Spotify player. Raw Spotify audio для Media3 и офлайн-загрузка из Spotify не предоставляются.
- SoundCloud download разрешается только если официальный ответ API содержит `downloadable=true` и валидный `download_url`; сам playback URL не превращается в файл.
- Для SoundCloud gateway требуются собственные разрешённые `SC_CLIENT_ID`, `SC_CLIENT_SECRET`, зарегистрированный redirect URI и HTTPS Worker. Секреты в Git не хранятся.
- GPL-3.0 и GPL-3.0-or-later зависимости требуют сохранения notices и проверки совместимости лицензий перед распространением APK. Сторонние логотипы, скриншоты и закрытые ресурсы не включены без лицензии.

## 2. AI/API каталог

Подробный список free/no-card, beta/trial, paid, BYOP и model-directory ресурсов с официальными ссылками: [LLM_API_CATALOG.md](LLM_API_CATALOG.md). Россия-специфичные варианты, правила оплаты, несовершеннолетние и ограничения по РФ: [RUSSIA_ONLY_WORK_AND_AI.md](RUSSIA_ONLY_WORK_AND_AI.md). Каталог отдельно помечает OpenCode Zen как временный $0 плюс billing details, Pollinations как расход пользовательского баланса, Puter.js как User-Pays SDK, а FreeInference.dev как каталог моделей, не inference proxy.

### Подключено в коде Glitch Agent Connect

Профили: OpenRouter Free, Google Gemini, Groq, Cloudflare Workers AI, DeepSeek, Mistral, Hugging Face Inference Providers, NVIDIA NIM, Cohere, Novita AI, SenseNova Public Beta, OpenCode Zen, Pollinations BYOP, OpenAI Responses, Anthropic Messages, xAI, GigaChat (native OAuth text adapter), Yandex AI Studio (API-Key Chat Completions text adapter), local Ollama-compatible, custom OpenAI-compatible. Puter.js описан в каталоге, но не подключён к native Android-клиенту.

Протоколы:
- OpenAI Responses — текст и один MCP function proposal за ход, при поддержке модели.
- OpenAI Chat Completions-compatible — текст и один MCP function proposal за ход.
- Anthropic Messages — текст и один tool proposal за ход.
- Gemini generateContent — текст и один function call proposal за ход.
- Cohere Chat v2 и GigaChat — только обычный текстовый ответ в текущем mobile MVP. GigaChat использует нативный OAuth-обмен Authorization Key на короткоживущий access token. Yandex AI Studio использует `Authorization: Api-Key`, извлекает Folder ID из Model URI и передаёт его в `OpenAI-Project`; function calling проходит через общий OpenAI-compatible MCP-адаптер с проверкой имени инструмента и отдельным подтверждением действия. Для Yandex каталог моделей пока вводится вручную.

Отдельные профили хранят URL, protocol, model ID и ключ через Android Keystore AES-GCM. Каталог моделей загружается через provider endpoint там, где он поддерживается. Сам факт присутствия модели в списке не означает бесплатность, доступность аккаунту или поддержку tool calling.

### Free/conditional access

| Сервис | Что реально бесплатно | Ограничение |
|---|---|---|
| [OpenRouter](https://openrouter.ai/collections/free-models) | Free variants и `openrouter/free` | 20 запросов/мин и 50/день; 1 000/день только после покупки $10 кредитов — покупать ради этого не предлагается |
| [Google AI Studio / Gemini](https://ai.google.dev/gemini-api/docs/pricing) | Отдельные Gemini модели | Лимиты зависят от модели/проекта. Контент Free tier может использоваться для улучшения продуктов Google; приватный код/ключи туда не отправлять |
| [Groq](https://console.groq.com/docs/rate-limits) | Free access для подходящих аккаунтов/моделей | Точные лимиты — в собственном Console; Developer-plan таблицы нельзя считать бесплатной квотой |
| [Cloudflare Workers AI](https://developers.cloudflare.com/workers-ai/platform/pricing/) | 10 000 Neurons/день на Workers Free | Один общий бюджет на все модели. Некоторые модели платные. Qwen 3.8 27B имеет function calling/vision, но расходует общий пул |
| [NVIDIA NIM](https://docs.api.nvidia.com/nim/reference/llm-apis) | Hosted developer-preview доступ для eligible NVIDIA Developer Program accounts | Модель/очередь/лимиты меняются; не production SLA |
| [Cohere Trial](https://docs.cohere.com/v2/docs/rate-limits) | Trial key для ограниченных запросов | Chat: до 20 RPM и 1 000 calls/month; мобильный адаптер пока только текст |
| [Mistral](https://docs.mistral.ai/admin/billing-usage/usage-limits) | Free mode для Vibe/Studio/чат-инструментов | Free mode не включает Developer API; API требует billing activation |
| [Hugging Face](https://huggingface.co/docs/inference-providers/pricing) | Кредиты зависят от версии условий/аккаунта | Официальные страницы расходятся: не считать включённый баланс гарантированным |
| [Novita AI](https://api.novita.ai/openai/v1) | Встречаются referral credits и отдельные $0 catalog listings | Не постоянный бесплатный тариф; модель и цену нужно проверить до вызова |
| [SenseNova Public Beta](https://www.sensenova.ai/token-plan) | 1 500 calls per model / rolling 5-hour window for selected beta models | Regional key/endpoint must match; beta quota may change |
| [OpenCode Zen](https://dev.opencode.ai/docs/zen) | Some temporary $0 models | Setup asks for billing details; other models are billable |
| [Pollinations](https://gen.pollinations.ai/docs) | Quest credits may be available through tasks/grants | Calls consume user Quest/paid balance; no guaranteed free quota |
| [Puter.js](https://docs.puter.com/user-pays-model/) | Per-user monthly allowance | User-Pays JS SDK, not native REST API; overages may be paid |

### Считать платными, пока dashboard явно не докажет обратное

OpenAI API, Anthropic API, DeepSeek API, Mistral Developer API, xAI/Grok API и большинство Novita/Hugging Face endpoints. API-биллинг OpenAI не включён в подписку ChatGPT. Free web chat не означает бесплатный API.

### Локальные модели

- [Ollama](https://ollama.com/) — локальный OpenAI-compatible server; нет платы за токены, но нужны RAM/CPU/storage.
- [llama.cpp](https://github.com/ggml-org/llama.cpp) — локальный CPU/GPU inference для GGUF-квантов.
- [LM Studio](https://lmstudio.ai/) — локальный model server/desktop app; PC с 4 GB RAM сильно ограничен.
- На Redmi Note 12 8 GB могут работать только небольшие quantized модели с ограниченной скоростью; это не эквивалент облачной coding-модели.

Ни один provider не должен подключаться с чужим ключом или автоматическим paid fallback. Условия возраста и аккаунта проверяются на стороне самого сервиса; ограничения возраста не обходить.

## 3. Удалённый доступ к ПК и Android

Подробная инструкция находится в [REMOTE_ACCESS.md](REMOTE_ACCESS.md).

- ChatGPT Remote/Codex: официальная пара Windows host ↔ Android app через QR, если функция доступна аккаунту.
- Desktop Commander: подключённый компьютер `DESKTOP-92MK5J4` сейчас **offline**. Он должен быть запущен пользователем на ПК, затем статус проверяется повторно.
- scrcpy: зеркало и управление Android с Windows через USB/Wi-Fi debugging; root не требуется. Включение USB debugging/security settings требует отдельного подтверждения на телефоне.
- RustDesk: attended remote support; Android permissions выдаются пользователем на сессию.

Сейчас нет активного соединения ни с физическим Redmi, ни с физическим Windows PC. Удалённый контроль не считается подключённым по факту наличия приложения/инструкции.

## 4. Монтаж и Jelly Bridge

Подробности и ссылки: [VIDEO_EDITING_AUTOMATION.md](VIDEO_EDITING_AUTOMATION.md).

- **Concat** — наиболее перспективный локальный multi-track Android/desktop editor с MCP/CLI, но Android ARM build ещё не подтверждён на реальном телефоне.
- **MakeMyClip Editor** — локальный FFmpeg редактор для Windows/Linux/macOS с stdio MCP, транскрибацией Whisper и детерминированными операциями; текущий Agent Connect говорит Streamable HTTP, поэтому нужен проверенный stdio↔HTTP bridge.
- **AbsentMotion** — Android offline editor для Android 13+, ARM64, Vulkan 1.1/OpenGL ES 3.0; проект молодой.
- **OpenCut** — бесплатный Android multi-track редактор, но не agent-automated.
- **Jelly Bridge** — сейчас single-clip trim/export через Media3 Transformer, AI только предлагает диапазон, человек подтверждает. Это не полноценный CapCut/Alight Motion replacement.

Нельзя обещать полностью автоматический профессиональный ролик без человеческого просмотра: субтитры, склейки, смысл, музыка, права и приватные данные требуют финальной проверки.

## 5. Телефоны и прошивки

### Основное устройство

Redmi Note 12 4G NFC Topaz 8/256, Android 15 / HyperOS 2. Приоритеты: NFC/MirPay/банкинг, стабильные обновления, батарея, 120 Hz. Устройство не рутовано в подтверждённых материалах. Оптимизация должна начинаться с диагностики и обратимых настроек; сброс, unlock, flash, удаление приложений и изменение системных параметров нельзя выполнять без отдельного согласия.

### Telegram источники

- [Redmi Note 12 Indonesia](https://t.me/RedmiNote12Indonesia_ch)
- [Redmi Note 12 4G Global Updates](https://t.me/rn124gtapas)

Ранее просмотрены индексируемые публикации и некоторые вложенные ссылки, а не все сообщения, 461 изображение и 447 ссылок канала. Полного аудита каждого файла/скриншота нет.

### Найденные кандидаты (не проверены на Redmi)

- **One UI 8 DSU / Android 16** — временный Dynamic System Update image, не постоянная One UI ROM. В публикации указан прямой [Pixeldrain-файл](https://pixeldrain.com/u/DPj9hpif), [скриншоты](https://t.me/ram1nss/203?single=) и [инструкция](https://t.me/ram1nprjkt/66218?single=). Скачивание и установка не выполнялись.
- **HyperOS 4.0.5.0.XDQMIXM Global port** — публикация 16.11.2026, base Redmi Note 17 Pro/Poco X8; автор заявляет NFC/biometrics fixes. Гибридный порт, 64-bit only, prerooted, decrypted, RW system/product. Это не официальный релиз Xiaomi; root/RW особенно рискованны для NFC, банков и целостности системы. [Посты канала](https://t.me/s/RedmiNote12Indonesia_ch?q=%23tapas).
- **HyperStock 4.0.5.0 CN** — публикация 10.11.2026; prerooted, decrypted, RW system/product, нужен дополнительный ZIP после основного ROM. Повышенный риск для банковских приложений и NFC. [Посты канала](https://t.me/s/RedmiNote12Indonesia_ch?q=%23port).
- **HyperOS 4.0.5.0.XPCCNXM** — помечен каналом как Stable, релиз 25.10.2026, base Xiaomi 17; hybrid port. В публикации отдельно сказано, что после прошивки нужен recovery ZIP для Face Unlock. Метка Stable принадлежит публикации, а не официальной сертификации Xiaomi. [Канал](https://t.me/s/RedmiNote12Indonesia_ch).
- **HyperOS 4.0.23.0 GL** — пост от 10.10.2026, помечен каналом Stable, base Xiaomi 18 Pro Max; сторонний порт, а не официальный OTA Xiaomi. [Посты HyperOS](https://t.me/s/RedmiNote12Indonesia_ch?q=%23HyperOS).
- **HyperOS 4.0.0.10.XPACNXM Beta** — публикация 15.08.2026, base Xiaomi 17 Ultra; порт/бета, не стабильный официальный firmware. [Канал](https://t.me/s/RedmiNote12Indonesia_ch).
- **LineageOS 23.2 unofficial / Android 16** — публикации 27.09 и 13.10.2026; подписанная сборка. Firmware: x.206 для Topaz и x.207 для Tapas; KProfiles требуют kernel с соответствующей реализацией. [LineageOS-tag публикации](https://t.me/s/RedmiNote12Indonesia_ch?q=%23QPR2).
- **AxionOS 2.8 Oneira unofficial / Android 16** — публикация 12.08.2026; отдельно указан firmware для Topaz/Tapas. Не считать сертифицированной или физически проверенной сборкой.
- **EvolutionX V12.3 / Android 17** — найденная сборка 16.10.2026 обозначена maintainer как последняя; дальнейшая поддержка не планируется.
- **MikuNeXs 7.1 / Android 17** — публикация 16.11.2026 помечена проектом как Official (это статус проекта/сборки, не официальный Xiaomi ROM). Firmware: 2.0.204.0.VMGMIXM для Topaz и 2.0.205.0.VMTMIXM для Tapas; в Tapas firmware включён в ZIP. [Канал с релизами](https://t.me/rn124gtapas).
- **One UI 9** — полноценная постоянная ROM не подтверждена. Найденная One UI 8 сборка была DSU.
- **PixelOS 17 / Pixel 18** — ранее найденный вариант PixelOS был без NFC; он не подходит под приоритет NFC/банкинга. Pixel 18 остаётся идеей, а не проверенной сборкой.

Каждая сборка требует отдельной проверки точного codename Topaz/Tapas, firmware requirement, recovery, anti-rollback, NFC, банков, Play Integrity, source hash и maintainer support. Нельзя ориентироваться только на слово Stable или Official в названии Telegram-поста. Ничего не скачивалось и не прошивалось.

### ASUS / другие телефоны

- ASUS ZenFone 2 Laser ZE500KL (Z00L), Android 5.0.2/API 21, Snapdragon 410/Adreno 306, 2 GB RAM/16 GB. В корне Glitchik есть [ASUS-ZE500KL.md](https://github.com/glitchbpn16-sys/Glitchik/blob/main/ASUS-ZE500KL.md) с приложениями/играми под API 21; в Library также есть расширенные HTML-пакеты 4–5 GB. Текущее состояние: bootloader locked, root отсутствует, Windows 11 показывает Unknown USB Device, ADB/Fastboot пока не видят телефон; телефон получает питание, но не реагирует на Power. Цель Android 8.1 / LineageOS 15.1 + microG. Приоритет — не форматировать и не стирать данные; пока нет стабильного USB-соединения, команды ADB/fastboot не могут помочь. Для старой системы выбирать ARMv7/armeabi-v7a и проверять подпись/API.
- Huawei Nova Y61 и Realme C61: есть отдельные заметки о ремонте дисплеев, но ремонт/замена на текущем этапе не подтверждены.
- Обсуждались Samsung Galaxy A54, S21/S21 FE, A52s; сравнение и прошивки требуют текущей проверки модели/региона/bootloader.

## 6. Учёба и работа

Подробный ежедневный учебный план, FIPI ссылки, безопасные услуги и юридические ограничения: [LEARNING_AND_WORK.md](LEARNING_AND_WORK.md).

- Официальные материалы ОГЭ-2027: [ФИПИ — демоверсии, спецификации и кодификаторы](https://fipi.ru/oge/demoversii-specifikacii-kodifikatory). Использовать документы 2027 года, а не старые демоверсии.
- Сохранённый ритм занятий: около 30 минут в день; короткий урок + маленькая проверка. Ротация: пн — математика; вт — русский; ср — естествознание; чт — история/география/обществознание; пт — математика/информатика; сб — профессии. Английский начинается с нуля; математика частично освоена. Реальный учебный план должен учитывать адаптированную программу школы и фактические результаты теста.
- Пользователь 16 лет. Некоторые фриланс-площадки и платёжные сервисы требуют 18+. Не регистрироваться с ложной датой рождения и не обходить проверку возраста. В России регистрация НПД до 18 лет возможна только при законных основаниях (например, письменное согласие законного представителя в предусмотренных законом случаях). Условия проверять по ФНС и конкретной платформе.
- Реалистичные направления для портфолио: нарезка коротких роликов, субтитры/таймкоды, простые обложки, базовая настройка Android, каталогизация медиа. Для клиентов/оплаты нужен взрослый сопровождающий там, где того требует закон/платформа.
- Канал YouTube не подключён в vidIQ (список каналов был пуст). Аналитика, аудит роликов и стратегия канала не сделаны; для этого нужен публичный URL канала.


### Дополнительный список ПО, который ожидает отдельной проверки на HyperOS 2/ARM64

Запрошенные приложения: ReVanced Manager, Metrolist, InterTune, InnerTune, Spotify, Resona, SoundCloud, Agora, GPT Mobile, ChatGPT, Gemini, Claude, Aurora Store, Droid-ify, F-Droid, Obtainium, Shizuku, Hail, App Manager и SD Maid SE.

Официальные исходные страницы, где они однозначно определяются:
- ReVanced Manager: https://github.com/ReVanced/revanced-manager
- Metrolist: https://github.com/MetrolistGroup/Metrolist
- InnerTune: https://github.com/z-huang/InnerTune
- Shizuku: https://github.com/RikkaApps/Shizuku
- Hail: https://github.com/aistra0528/Hail
- Obtainium: https://github.com/ImranR98/Obtainium
- Aurora Store: https://github.com/auroraoss/AuroraStore
- Droid-ify: https://github.com/Droid-ify/client
- F-Droid: https://f-droid.org/
- App Manager: https://github.com/MuntashirAkon/AppManager
- SD Maid SE: https://github.com/d4rken-org/sdmaid-se
- ChatGPT: https://play.google.com/store/apps/details?id=com.openai.chatgpt
- Gemini: https://play.google.com/store/apps/details?id=com.google.android.apps.bard
- Claude: https://play.google.com/store/apps/details?id=com.anthropic.claude

Для Resona, InterTune и Agora название неоднозначно: не привязывать их к случайному APK без исходной ссылки/разработчика. Ни один из перечисленных APK не устанавливался этим аудитом. Для модификаций сервисов отдельно проверять лицензию, подпись, возрастные условия и безопасность аккаунта.

### PC для разработки и монтажа

Сохранённая конфигурация Windows 11: Intel Pentium G6405, 4 GB DDR4, SSD около 230 GB. Это узкое место для Android Gradle builds, локальных больших LLM, 4K timeline и параллельной транскрибации. Приоритет — облачная сборка APK, один монтажный/export процесс одновременно, proxy/720p workflow и лёгкие редакторы. Облачные модели могут помочь с кодом, но приватные репозитории нельзя отправлять в free-tier API без проверки условий хранения данных.

## 7. Что реально проверено и что ещё не выполнено

### Изменения в коде/документации

- В Gemini-on-ds создана отдельная ветка и draft PR #5 с провайдерами Groq, DeepSeek, Mistral, Cloudflare Workers AI, NVIDIA NIM и Cohere, тестами, безопасным выбором провайдера и без автоплатного fallback.
- В Glitchik PR #21 добавлены отдельные AI provider profiles, загрузка model catalogue, OpenAI Responses tool calling, Cohere text-only adapter, NVIDIA/Novita/Hugging Face presets, а также remote-access и editor-automation документы.
- В OpenCode-Cloud обновлён free-provider playbook.

### Не выполнено / нет подтверждения

- Нет подтверждённой новой Android Gradle сборки для последних веток Glitchik/Agent Connect/Jelly Bridge; нет проверенного APK для установки.
- Нет реального теста на Redmi, ASUS или других телефонах; нет измерений температуры/расхода батареи.
- Нет активной Desktop Commander сессии (ПК offline), нет активной Ramus preview session.
- Нет развёрнутого SoundCloud HTTPS Worker и реальных разрешённых OAuth credentials; Spotify Connect тоже требует собственного аккаунта/API scopes.
- Нет фактического видео, которое было бы смонтировано и проверено; нет подтверждённого канала YouTube или найденного клиента на работу.
- Нет merge ни одного из перечисленных открытых PR; ветки нуждаются в проверке conflicts и повторном CI.

**Критерий готовности:** проект можно назвать завершённым только после успешного CI/build, установки APK, функционального теста на физическом устройстве, проверки лицензий/секретов и подтверждения всех внешних интеграций. Наличие кода или README само по себе не является доказательством работы.
