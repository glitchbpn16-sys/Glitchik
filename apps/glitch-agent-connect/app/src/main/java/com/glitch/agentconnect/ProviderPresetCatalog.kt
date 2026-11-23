package com.glitch.agentconnect

/**
 * Built-in connection templates only. Users supply their own provider credentials.
 * Model identifiers and free-tier availability can change; the model-list action
 * is the preferred way to refresh IDs where the provider exposes that endpoint.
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
            model = "gemini-3.8-flash",
            note = "Есть бесплатный уровень для отдельных моделей. Google указывает, что данные бесплатного уровня могут использоваться для улучшения продуктов; не отправляй туда приватный код, секреты или личные данные."
        ),
        ProviderPreset(
            id = "groq",
            name = "Groq API",
            protocol = "openai-compatible",
            baseUrl = "https://api.groq.com/openai/v1",
            model = "openai/gpt-oss-20b",
            note = "OpenAI-compatible endpoint. Модели, квоты и цены различаются; проверь текущий план в Groq Console перед использованием."
        ),
        ProviderPreset(
            id = "cloudflare-workers-ai",
            name = "Cloudflare Workers AI",
            protocol = "openai-compatible",
            baseUrl = "https://api.cloudflare.com/client/v4/accounts/REPLACE_WITH_ACCOUNT_ID/ai/v1",
            model = "@cf/meta/llama-3.1-8b-instruct",
            note = "OpenAI-compatible endpoint. Замени REPLACE_WITH_ACCOUNT_ID на ID своего аккаунта. Бесплатная квота измеряется в Neurons; часть моделей требует платного плана."
        ),
        ProviderPreset(
            id = "openai",
            name = "OpenAI · Responses API",
            protocol = "openai-responses",
            baseUrl = "https://api.openai.com/v1",
            model = "",
            note = "API оплачивается отдельно от подписки ChatGPT. Введи актуальный Model ID из своего API-аккаунта; ключ нужен собственный."
        ),
        ProviderPreset(
            id = "anthropic",
            name = "Anthropic · Claude API",
            protocol = "anthropic",
            baseUrl = "https://api.anthropic.com",
            model = "",
            note = "Официальный Messages API. API-использование оплачивается отдельно; точный Model ID можно обновить через загрузку списка моделей."
        ),
        ProviderPreset(
            id = "xai",
            name = "xAI · Grok API",
            protocol = "openai-compatible",
            baseUrl = "https://api.x.ai/v1",
            model = "grok-4.7",
            note = "OpenAI-compatible Chat Completions endpoint. Проверь доступность модели и стоимость в кабинете xAI; бесплатным API не считается."
        ),
        ProviderPreset(
            id = "local-ollama",
            name = "Локальная модель · Ollama / совместимый сервер",
            protocol = "openai-compatible",
            baseUrl = "http://127.0.0.1:11434/v1",
            model = "",
            note = "Запросы идут на localhost и не отправляются в облако самим этим приложением. Нужен запущенный совместимый сервер и модель, установленная на устройстве/компьютере."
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
