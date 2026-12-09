package com.glitchik.app.ai

enum class AiProtocol {
    OPENAI_COMPATIBLE,
    ANTHROPIC,
    GEMINI
}

data class AiProviderConfig(
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val protocol: AiProtocol
)

data class AiProviderPreset(
    val id: String,
    val name: String,
    val baseUrl: String,
    val protocol: AiProtocol,
    val defaultModel: String = "",
    val requiresApiKey: Boolean = true
)

object AiProviderCatalog {
    val presets = listOf(
        AiProviderPreset(
            id = "openrouter",
            name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "openai",
            name = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "anthropic",
            name = "Anthropic",
            baseUrl = "https://api.anthropic.com",
            protocol = AiProtocol.ANTHROPIC
        ),
        AiProviderPreset(
            id = "gemini",
            name = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com",
            protocol = AiProtocol.GEMINI
        ),
        AiProviderPreset(
            id = "groq",
            name = "Groq",
            baseUrl = "https://api.groq.com/openai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "deepseek",
            name = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "mistral",
            name = "Mistral",
            baseUrl = "https://api.mistral.ai/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "together",
            name = "Together AI",
            baseUrl = "https://api.together.xyz/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE
        ),
        AiProviderPreset(
            id = "ollama",
            name = "Ollama · локально",
            baseUrl = "http://127.0.0.1:11434/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            requiresApiKey = false
        ),
        AiProviderPreset(
            id = "lmstudio",
            name = "LM Studio · локально",
            baseUrl = "http://127.0.0.1:1234/v1",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            requiresApiKey = false
        ),
        AiProviderPreset(
            id = "custom-openai",
            name = "Свой OpenAI-compatible API",
            baseUrl = "",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            requiresApiKey = false
        ),
        AiProviderPreset(
            id = "custom-anthropic",
            name = "Свой Anthropic-compatible API",
            baseUrl = "",
            protocol = AiProtocol.ANTHROPIC,
            requiresApiKey = false
        ),
        AiProviderPreset(
            id = "custom-gemini",
            name = "Свой Gemini-compatible API",
            baseUrl = "",
            protocol = AiProtocol.GEMINI,
            requiresApiKey = false
        )
    )

    fun find(idOrName: String?): AiProviderPreset? =
        presets.firstOrNull { it.id == idOrName || it.name == idOrName }
}

data class AiChatMessage(
    val role: String,
    val content: String
) {
    init {
        require(role == "user" || role == "assistant") {
            "Разрешены только роли user и assistant."
        }
        require(content.isNotBlank()) { "Сообщение не может быть пустым." }
    }
}
