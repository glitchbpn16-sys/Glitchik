package com.glitch.agentconnect

/**
 * Built-in connection templates only. Users supply their own provider credentials.
 * Model identifiers and free-tier availability can change; refresh IDs through
 * the provider catalogue endpoint where it is supported.
 */
data class ProviderPreset(
    val id: String,
    val name: String,
    val protocol: String,
    val baseUrl: String,
    val model: String,
    val note: String
)

object ProviderPresetCatalog {
    val presets = listOf(
        ProviderPreset(
            id = "gigachat",
            name = "GigaChat API · Россия",
            protocol = "gigachat",
            baseUrl = "https://api.giga.chat/v1",
            model = "",
            note = "Нативный OAuth-обмен Authorization Key на временный access token. Введи ключ авторизации проекта физлица; модель выбери по списку. Freemium доступен не каждому новому аккаунту и предназначен только для личного некоммерческого использования; с 01.09.2026 новые клиенты направляются на Cloud.ru для платного доступа. Не использовать как бесплатный API для коммерческих заказов. MCP tool calling пока не подключён."
        ),
        ProviderPreset(
            id = "yandex-ai-studio",
            name = "Yandex AI Studio · Россия",
            protocol = "yandex-ai-studio",
            baseUrl = "https://ai.api.cloud.yandex.net/v1",
            model = "",
            note = "Российский API, OpenAI-совместимый Chat Completions с function calling. API key передаётся как Authorization: Api-Key, Folder ID автоматически извлекается из Model URI вида gpt://<folder-id>/yandexgpt-5.1 и передаётся в OpenAI-Project. MCP-инструменты могут быть предложены моделью, но каждое действие требует отдельного подтверждения. Каталог моделей для этого профиля пока не подключён. Для физических лиц Yandex Cloud указывает стартовый грант до 4 000 ₽ на 60 дней, но платёжный аккаунт требует привязки карты; после исчерпания гранта возможно платное потребление. Не включать без контроля расходов и проверки возрастных/платёжных условий."
        ),
        ProviderPreset(
            id = "openrouter-free",
            name = "OpenRouter · Free router",
            protocol = "openai-compatible",
            baseUrl = "https://openrouter.ai/api/v1",
            model = "openrouter/free",
            note = "Маршрутизатор выбирает доступную бесплатную модель. Для free-вариантов опубликован лимит 20 запросов/мин и 50/день; доступность зависит от маршрута и аккаунта."
        ),
        ProviderPreset(
            id = "gemini",
            name = "Google Gemini API",
            protocol = "gemini",
            baseUrl = "https://generativelanguage.googleapis.com",
            model = "",
            note = "Есть бесплатный уровень для отдельных моделей. Google указывает, что данные бесплатного уровня могут использоваться для улучшения продуктов; не отправляй туда приватный код, секреты или личные данные."
        ),
        ProviderPreset(
            id = "groq",
            name = "Groq API",
            protocol = "openai-compatible",
            baseUrl = "https://api.groq.com/openai/v1",
            model = "",
            note = "OpenAI-compatible endpoint. Модели, квоты и цены различаются; проверь текущий план в Groq Console."
        ),
        ProviderPreset(
            id = "cloudflare-workers-ai",
            name = "Cloudflare Workers AI",
            protocol = "openai-compatible",
            baseUrl = "https://api.cloudflare.com/client/v4/accounts/REPLACE_WITH_ACCOUNT_ID/ai/v1",
            model = "@cf/qwen/qwen3.8-27b",
            note = "OpenAI-compatible endpoint. Замени REPLACE_WITH_ACCOUNT_ID на ID аккаунта. Workers Free даёт 10 000 Neurons/день на все модели вместе; Qwen 3.8 27B поддерживает function calling и vision, но расходует общий дневной лимит. Сверяй цену выбранной модели до запроса."
        ),
        ProviderPreset(
            id = "deepseek",
            name = "DeepSeek API",
            protocol = "openai-compatible",
            baseUrl = "https://api.deepseek.com",
            model = "",
            note = "OpenAI-compatible Chat Completions API. Не является бесплатным API; используй GET /models для получения актуальных Model ID, сверяй цену до отправки."
        ),
        ProviderPreset(
            id = "mistral",
            name = "Mistral API",
            protocol = "openai-compatible",
            baseUrl = "https://api.mistral.ai/v1",
            model = "",
            note = "Mistral Free mode покрывает чат/Studio/Vibe, но не Developer API. Официальная документация указывает, что API key и вызовы требуют включить биллинг и оплачиваются по токенам; не считать бесплатным API."
        ),
        ProviderPreset(
            id = "huggingface",
            name = "Hugging Face Inference Providers",
            protocol = "openai-compatible",
            baseUrl = "https://router.huggingface.co/v1",
            model = "",
            note = "OpenAI-compatible Chat Completions endpoint. Версии официальной страницы тарифов расходятся по включённым кредитам; не рассчитывай на бесплатный баланс. Проверь текущую страницу Billing до вызова."
        ),
        ProviderPreset(
            id = "nvidia-nim",
            name = "NVIDIA NIM API Catalog",
            protocol = "openai-compatible",
            baseUrl = "https://integrate.api.nvidia.com/v1",
            model = "",
            note = "Free developer-preview endpoints для прототипирования с лимитами и переменной очередью. Chat Completions совместим с OpenAI. Модели и доступность проверяй на build.nvidia.com."
        ),
        ProviderPreset(
            id = "cohere",
            name = "Cohere Command API",
            protocol = "cohere",
            baseUrl = "https://api.cohere.com",
            model = "command-a-plus-05-2026",
            note = "Trial key бесплатный в пределах лимитов; Chat API — до 20 запросов/мин и 1000 вызовов/месяц на trial key. В этой версии доступен обычный текстовый ответ, MCP tool calling для Cohere пока не включён."
        ),
        ProviderPreset(
            id = "novita",
            name = "Novita AI · OpenAI-compatible",
            protocol = "openai-compatible",
            baseUrl = "https://api.novita.ai/openai/v1",
            model = "",
            note = "OpenAI-compatible endpoint. Есть реферальные кредиты и модельные предложения, но бесплатный $0 model catalog не гарантирован; верифицируй текущий /models и цену до отправки."
        ),
        ProviderPreset(
            id = "sensenova",
            name = "SenseNova · Public Beta",
            protocol = "openai-compatible",
            baseUrl = "https://token.sensenova.ai/v1",
            model = "sensenova-6.8-flash-lite",
            note = "Открытая бета: 1 500 вызовов на модель за скользящее окно 5 часов для SenseNova 6.8 Flash-Lite и U1 Fast; U1 Fast не является обычной chat-моделью. Сверяй регион: Mainland China использует token.sensenova.cn, international — token.sensenova.ai."
        ),
        ProviderPreset(
            id = "opencode-zen",
            name = "OpenCode Zen · zero-priced models",
            protocol = "openai-compatible",
            baseUrl = "https://opencode.ai/zen/v1",
            model = "",
            note = "Есть модели с ценой $0 (Big Pickle, DeepSeek V4 Flash Free, Nemotron и др.), но это ограниченная по времени бесплатность. Для Zen требуется войти и добавить billing details; другие модели платные. Не использовать без согласованного ограничения расходов."
        ),
        ProviderPreset(
            id = "pollinations",
            name = "Pollinations · BYOP",
            protocol = "openai-compatible",
            baseUrl = "https://gen.pollinations.ai/v1",
            model = "",
            note = "OpenAI-compatible Chat Completions. Нужен пользовательский secret key (sk_) либо Pollinations Pay OAuth/PKCE. Запросы списывают баланс Quest/paid; квестовый баланс и гранты не гарантированы, paid-only модели тратят платный баланс. Установи key budget перед использованием."
        ),
        ProviderPreset(
            id = "openai",
            name = "OpenAI · Responses API",
            protocol = "openai-responses",
            baseUrl = "https://api.openai.com/v1",
            model = "",
            note = "API оплачивается отдельно от подписки ChatGPT. Введи актуальный Model ID из API-аккаунта; ключ нужен собственный."
        ),
        ProviderPreset(
            id = "anthropic",
            name = "Anthropic · Claude API",
            protocol = "anthropic",
            baseUrl = "https://api.anthropic.com",
            model = "",
            note = "Официальный Messages API. API-использование оплачивается отдельно; Model ID можно обновить через загрузку списка моделей."
        ),
        ProviderPreset(
            id = "xai",
            name = "xAI · Grok API",
            protocol = "openai-compatible",
            baseUrl = "https://api.x.ai/v1",
            model = "",
            note = "OpenAI-compatible Chat Completions endpoint. Проверь доступность модели и стоимость в кабинете xAI; бесплатным API не считается."
        ),
        ProviderPreset(
            id = "local-ollama",
            name = "Локальная модель · Ollama / совместимый сервер",
            protocol = "openai-compatible",
            baseUrl = "http://127.0.0.1:11434/v1",
            model = "",
            note = "Запросы идут на localhost и не отправляются в облако самим этим приложением. Нужен запущенный совместимый сервер и установленная модель."
        ),
        ProviderPreset(
            id = "custom",
            name = "Свой OpenAI-compatible endpoint",
            protocol = "openai-compatible",
            baseUrl = "https://",
            model = "",
            note = "Для любого сервера с совместимым Chat Completions API. Укажи базовый URL, Model ID и ключ по документации провайдера."
        )
    )

    fun find(id: String): ProviderPreset? = presets.firstOrNull { it.id == id }
}
