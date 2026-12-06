package com.glitchik.app.ai

import android.content.Context
import com.glitchik.app.services.OAuthTokenVault
import com.glitchik.app.network.readUtf8Limited
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Extensible AI gateway. Credentials are encrypted with the same Android Keystore
 * AES/GCM vault used for OAuth tokens; they are never compiled into the APK.
 *
 * OPENAI_COMPATIBLE covers OpenAI-compatible gateways (OpenRouter, Groq, Together,
 * Fireworks, DeepSeek, Mistral-compatible gateways, Ollama, LM Studio, vLLM,
 * llama.cpp server and compatible self-hosted endpoints).
 * ANTHROPIC and GEMINI use their native request/response protocols.
 */
enum class AiProtocol { OPENAI_COMPATIBLE, ANTHROPIC, GEMINI }

data class AiProviderConfig(
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE
)

data class AiProviderPreset(
    val name: String,
    val baseUrl: String,
    val model: String,
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
    val needsKey: Boolean = true
)

object AiProviderCatalog {
    val presets = listOf(
        AiProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4.1-mini"),
        AiProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4.1-mini"),
        AiProviderPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
        AiProviderPreset("Together AI", "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
        AiProviderPreset("Fireworks AI", "https://api.fireworks.ai/inference/v1", "accounts/fireworks/models/llama-v3p3-70b-instruct"),
        AiProviderPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        AiProviderPreset("Mistral", "https://api.mistral.ai/v1", "mistral-small-latest"),
        AiProviderPreset("xAI", "https://api.x.ai/v1", "grok-3-mini"),
        AiProviderPreset("Cerebras", "https://api.cerebras.ai/v1", "llama-3.3-70b"),
        AiProviderPreset("Perplexity", "https://api.perplexity.ai", "sonar"),
        AiProviderPreset("SambaNova", "https://api.sambanova.ai/v1", "Meta-Llama-3.3-70B-Instruct"),
        AiProviderPreset("Nebius AI Studio", "https://api.studio.nebius.ai/v1", "meta-llama/Meta-Llama-3.1-70B-Instruct"),
        AiProviderPreset("SiliconFlow", "https://api.siliconflow.com/v1", "Qwen/Qwen2.5-72B-Instruct"),
        AiProviderPreset("Novita AI", "https://api.novita.ai/v3/openai", "meta-llama/llama-3.1-70b-instruct"),
        AiProviderPreset("Hugging Face Router", "https://router.huggingface.co/v1", "meta-llama/Llama-3.3-70B-Instruct"),
        AiProviderPreset("Anthropic", "https://api.anthropic.com", "claude-3-7-sonnet-latest", AiProtocol.ANTHROPIC),
        AiProviderPreset("Google Gemini", "https://generativelanguage.googleapis.com", "gemini-2.5-flash", AiProtocol.GEMINI),
        AiProviderPreset("Ollama (локально)", "http://127.0.0.1:11434/v1", "qwen2.5:7b", needsKey = false),
        AiProviderPreset("LM Studio (локально)", "http://127.0.0.1:1234/v1", "local-model", needsKey = false),
        AiProviderPreset("Свой OpenAI-compatible", "", "", needsKey = false),
        AiProviderPreset("Свой Anthropic-compatible", "", "", AiProtocol.ANTHROPIC, needsKey = false),
        AiProviderPreset("Свой Gemini-compatible", "", "", AiProtocol.GEMINI, needsKey = false)
    )
}

class AiProviderStore(context: Context) {
    private val vault = OAuthTokenVault(context.applicationContext)
    fun load(): AiProviderConfig? {
        val json = vault.read(STORE_KEY) ?: return null
        val protocol = runCatching {
            AiProtocol.valueOf(json.optString("protocol", AiProtocol.OPENAI_COMPATIBLE.name))
        }.getOrDefault(AiProtocol.OPENAI_COMPATIBLE)
        return AiProviderConfig(
            name = json.optString("name"),
            baseUrl = json.optString("base_url"),
            model = json.optString("model"),
            apiKey = json.optString("api_key"),
            protocol = protocol
        ).takeIf { it.baseUrl.isNotBlank() && it.model.isNotBlank() }
    }
    fun save(config: AiProviderConfig) {
        val endpoint = config.baseUrl.trim()
        require(config.name.length <= MAX_NAME_LENGTH) { "Слишком длинное название подключения" }
        require(endpoint.length <= MAX_ENDPOINT_LENGTH) { "Слишком длинный API endpoint" }
        require(config.model.isNotBlank() && config.model.length <= MAX_MODEL_LENGTH) {
            "Укажи корректный идентификатор модели"
        }
        require(config.apiKey.length <= MAX_API_KEY_LENGTH) { "API key превышает допустимую длину" }
        require(endpoint.startsWith("https://") || isLocalEndpoint(endpoint)) {
            "Разрешены HTTPS-адреса и локальные адреса loopback для локальных моделей"
        }
        val parsedEndpoint = URL(endpoint)
        require(parsedEndpoint.userInfo == null && parsedEndpoint.query == null && parsedEndpoint.ref == null) {
            "Логины, ключи и query-параметры нельзя помещать в API Base URL"
        }
        val json = JSONObject()
            .put("name", config.name)
            .put("base_url", endpoint.trimEnd('/'))
            .put("model", config.model.trim())
            .put("api_key", config.apiKey)
            .put("protocol", config.protocol.name)
        vault.save(STORE_KEY, json)
    }
    fun clear() = vault.remove(STORE_KEY)

    private fun isLocalEndpoint(value: String): Boolean {
        val host = runCatching { URL(value).host.lowercase() }.getOrNull() ?: return false
        return host == "localhost" || host == "127.0.0.1" || host == "::1"
    }
    private companion object {
        const val STORE_KEY = "ai_provider_config_v1"
        const val MAX_NAME_LENGTH = 80
        const val MAX_ENDPOINT_LENGTH = 2_048
        const val MAX_MODEL_LENGTH = 200
        const val MAX_API_KEY_LENGTH = 4_096
    }
}

/**
 * Extension point for trusted in-app provider modules. A plugin can implement a
 * proprietary protocol without changing the player core. Only install adapters
 * from sources the user trusts; adapters execute as application code.
 */
interface AiProviderAdapter {
    val protocolId: String
    fun supports(config: AiProviderConfig): Boolean
    fun complete(config: AiProviderConfig, prompt: String, system: String): String
}

object AiProviderAdapterRegistry {
    private val adapters = java.util.concurrent.CopyOnWriteArrayList<AiProviderAdapter>()

    init {
        adapters += object : AiProviderAdapter {
            override val protocolId = "builtin-standard-protocols"
            override fun supports(config: AiProviderConfig) = true
            override fun complete(config: AiProviderConfig, prompt: String, system: String) =
                AiProviderClient(config).completeBuiltIn(prompt, system)
        }
    }

    fun register(adapter: AiProviderAdapter) {
        adapters.removeAll { it.protocolId == adapter.protocolId }
        adapters.add(0, adapter)
    }

    fun unregister(protocolId: String) {
        adapters.removeAll { it.protocolId == protocolId && it.protocolId != "builtin-standard-protocols" }
    }

    fun complete(config: AiProviderConfig, prompt: String, system: String): String {
        val adapter = adapters.firstOrNull { it.supports(config) }
            ?: throw IllegalStateException("Для этого AI-провайдера нет установленного адаптера")
        return adapter.complete(config, prompt, system)
    }
}

class AiProviderClient(private val config: AiProviderConfig) {
    fun complete(prompt: String, system: String = "Ты — помощник внутри аудиоплеера Bloobbyfy. Отвечай на русском, если пользователь не попросил другой язык."): String {
        validateInput(prompt, system)
        return AiProviderAdapterRegistry.complete(config, prompt, system)
    }

    internal fun completeBuiltIn(prompt: String, system: String): String {
        validateInput(prompt, system)
        return when (config.protocol) {
            AiProtocol.OPENAI_COMPATIBLE -> openAiCompatible(prompt, system)
            AiProtocol.ANTHROPIC -> anthropic(prompt, system)
            AiProtocol.GEMINI -> gemini(prompt, system)
        }
    }

    private fun validateInput(prompt: String, system: String) {
        require(prompt.isNotBlank()) { "Сообщение пустое" }
        require(prompt.toByteArray(StandardCharsets.UTF_8).size <= MAX_PROMPT_BYTES) {
            "Сообщение слишком большое. Максимум 50 000 байт UTF-8."
        }
        require(system.toByteArray(StandardCharsets.UTF_8).size <= MAX_SYSTEM_BYTES) {
            "Системная инструкция слишком большая."
        }
    }

    private fun openAiCompatible(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = if (root.endsWith("/chat/completions")) root else "$root/chat/completions"
        val body = JSONObject()
            .put("model", config.model)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", prompt)))
            .put("temperature", 0.4)
        val headers = if (config.apiKey.isBlank()) emptyMap()
            else mapOf("Authorization" to "Bearer ${config.apiKey}")
        val response = request(endpoint, body, headers)
        return response.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
            ?.optString("content")?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Провайдер не вернул текст ответа: ${response.toString().take(700)}")
    }

    private fun anthropic(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = if (root.endsWith("/v1/messages")) root else "$root/v1/messages"
        val body = JSONObject()
            .put("model", config.model)
            .put("max_tokens", 1024)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))))
        val headers = buildMap {
            put("anthropic-version", "2023-06-01")
            if (config.apiKey.isNotBlank()) put("x-api-key", config.apiKey)
        }
        val response = request(endpoint, body, headers)
        val blocks = response.optJSONArray("content") ?: JSONArray()
        return (0 until blocks.length()).mapNotNull { blocks.optJSONObject(it)?.optString("text") }
            .filter { it.isNotBlank() }.joinToString("\n")
            .ifBlank { throw IllegalStateException("Anthropic не вернул текст ответа") }
    }

    private fun gemini(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = if (root.contains(":generateContent")) root
            else "$root/v1beta/models/${config.model}:generateContent"
        val headers = if (config.apiKey.isBlank()) emptyMap() else mapOf("x-goog-api-key" to config.apiKey)
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("temperature", 0.4).put("maxOutputTokens", 1024))
        val response = request(endpoint, body, headers)
        val candidates = response.optJSONArray("candidates") ?: JSONArray()
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
        return (0 until parts.length()).mapNotNull { parts.optJSONObject(it)?.optString("text") }
            .filter { it.isNotBlank() }.joinToString("\n")
            .ifBlank { throw IllegalStateException("Gemini не вернул текст ответа") }
    }

    private fun request(endpoint: String, body: JSONObject, headers: Map<String, String>): JSONObject {
        require(endpoint.length <= MAX_ENDPOINT_LENGTH) { "Слишком длинный API endpoint" }
        val url = URL(endpoint)
        require(url.userInfo == null && url.query == null && url.ref == null) {
            "API endpoint не должен содержать логин, ключ или query-параметры"
        }
        require(url.protocol == "https" || url.host == "localhost" || url.host == "127.0.0.1" || url.host == "::1") {
            "Для удалённых AI-провайдеров требуется HTTPS"
        }
        val requestBytes = body.toString().toByteArray(StandardCharsets.UTF_8)
        require(requestBytes.size <= MAX_REQUEST_BYTES) { "AI-запрос превышает допустимый размер" }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 90_000
            instanceFollowRedirects = false
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (name, value) -> if (value.isNotBlank()) setRequestProperty(name, value) }
        }
        try {
            connection.outputStream.use { it.write(requestBytes) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.use { it.readUtf8Limited(MAX_RESPONSE_BYTES) }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(text).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException("AI API HTTP $status: ${message?.takeIf { it.isNotBlank() } ?: text.take(600)}")
            }
            if (text.isBlank()) throw IllegalStateException("AI API вернул пустой ответ")
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        const val MAX_REQUEST_BYTES = 512 * 1024
        const val MAX_PROMPT_BYTES = 50_000
        const val MAX_SYSTEM_BYTES = 10_000
        const val MAX_ENDPOINT_LENGTH = 2_048
    }
}
