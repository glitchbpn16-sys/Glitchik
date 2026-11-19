package com.glitchik.app.ai

import android.content.Context
import com.glitchik.app.services.OAuthTokenVault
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
enum class AiProtocol { OPENAI_COMPATIBLE, OPENAI_RESPONSES, ANTHROPIC, GEMINI }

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
        AiProviderPreset("OpenAI · GPT-6 Luna", "https://api.openai.com/v1", "gpt-6-luna", AiProtocol.OPENAI_RESPONSES),
        AiProviderPreset("OpenAI · GPT-6 Astra", "https://api.openai.com/v1", "gpt-6-astra", AiProtocol.OPENAI_RESPONSES),
        AiProviderPreset("OpenAI · GPT-6.1 Sol", "https://api.openai.com/v1", "gpt-6.1-sol", AiProtocol.OPENAI_RESPONSES),
        AiProviderPreset("OpenAI · GPT-6.1 Terra", "https://api.openai.com/v1", "gpt-6.1-terra", AiProtocol.OPENAI_RESPONSES),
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
        AiProviderPreset("Anthropic · Claude Sonnet 5", "https://api.anthropic.com", "claude-sonnet-5", AiProtocol.ANTHROPIC),
        AiProviderPreset("Anthropic · Claude Opus 5", "https://api.anthropic.com", "claude-opus-5", AiProtocol.ANTHROPIC),
        AiProviderPreset("Anthropic · Claude Haiku 4.5", "https://api.anthropic.com", "claude-haiku-4-5-20251001", AiProtocol.ANTHROPIC),
        AiProviderPreset("Google Gemini · 3.8 Flash", "https://generativelanguage.googleapis.com", "gemini-3.8-flash", AiProtocol.GEMINI),
        AiProviderPreset("Google Gemini · 3.7 Flash", "https://generativelanguage.googleapis.com", "gemini-3.7-flash", AiProtocol.GEMINI),
        AiProviderPreset("Google Gemini · 3.6 Flash", "https://generativelanguage.googleapis.com", "gemini-3.6-flash", AiProtocol.GEMINI),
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
        val baseUrl = json.optString("base_url")
        val model = json.optString("model")
        val storedProtocol = runCatching {
            AiProtocol.valueOf(json.optString("protocol", AiProtocol.OPENAI_COMPATIBLE.name))
        }.getOrDefault(AiProtocol.OPENAI_COMPATIBLE)
        // Older app builds stored GPT-6 as OpenAI-compatible Chat Completions.
        // Migrate those saved connections to the native Responses API.
        val protocol = if (
            storedProtocol == AiProtocol.OPENAI_COMPATIBLE &&
            model.startsWith("gpt-6", ignoreCase = true) &&
            baseUrl.contains("api.openai.com", ignoreCase = true)
        ) AiProtocol.OPENAI_RESPONSES else storedProtocol
        return AiProviderConfig(
            name = json.optString("name"),
            baseUrl = baseUrl,
            model = model,
            apiKey = json.optString("api_key"),
            protocol = protocol
        ).takeIf { it.baseUrl.isNotBlank() && it.model.isNotBlank() }
    }
    fun save(config: AiProviderConfig) {
        require(isAllowedBaseUrl(config.baseUrl)) {
            "Разрешены HTTPS-адреса и локальные HTTP-адреса loopback без логина, query и fragment"
        }
        require(config.name.isNotBlank()) { "Укажи название подключения" }
        require(config.model.isNotBlank()) { "Укажи идентификатор модели" }
        val json = JSONObject()
            .put("name", config.name)
            .put("base_url", config.baseUrl.trim().trimEnd('/'))
            .put("model", config.model.trim())
            .put("api_key", config.apiKey)
            .put("protocol", config.protocol.name)
        vault.save(STORE_KEY, json)
    }
    fun clear() = vault.remove(STORE_KEY)

    private fun isLocalEndpoint(value: String): Boolean {
        val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return false
        val host = uri.host.orEmpty().removePrefix("[").removeSuffix("]").lowercase()
        return uri.scheme.equals("http", ignoreCase = true) &&
            (host == "localhost" || host == "127.0.0.1") &&
            uri.userInfo == null && uri.rawQuery == null && uri.fragment == null
    }

    private fun isAllowedBaseUrl(value: String): Boolean {
        val uri = runCatching { java.net.URI(value.trim()) }.getOrNull() ?: return false
        val host = uri.host.orEmpty().removePrefix("[").removeSuffix("]")
        val validHost = host.isNotBlank()
        val clean = uri.userInfo == null && uri.rawQuery == null && uri.fragment == null
        val secure = uri.scheme.equals("https", ignoreCase = true)
        return validHost && clean && (secure || isLocalEndpoint(value.trim()))
    }
    private companion object { const val STORE_KEY = "ai_provider_config_v1" }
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

    private const val BUILTIN_PROTOCOL_ID = "builtin-standard-protocols"

    init {
        adapters += object : AiProviderAdapter {
            override val protocolId = BUILTIN_PROTOCOL_ID
            override fun supports(config: AiProviderConfig) = true
            override fun complete(config: AiProviderConfig, prompt: String, system: String) =
                AiProviderClient(config).completeBuiltIn(prompt, system)
        }
    }

    /**
     * Register only trusted adapters compiled into the app.
     * Arbitrary downloaded code and executable plugins are never loaded.
     */
    fun register(adapter: AiProviderAdapter) {
        require(adapter.protocolId.isNotBlank()) { "У адаптера должен быть ID протокола" }
        require(adapter.protocolId != BUILTIN_PROTOCOL_ID) {
            "Нельзя заменить встроенный адаптер стандартных AI-протоколов"
        }
        adapters.removeAll { it.protocolId == adapter.protocolId }
        adapters.add(0, adapter)
    }

    fun unregister(protocolId: String) {
        if (protocolId == BUILTIN_PROTOCOL_ID) return
        adapters.removeAll { it.protocolId == protocolId }
    }

    fun registeredProtocolIds(): List<String> = adapters.map { it.protocolId }.distinct()

    fun complete(config: AiProviderConfig, prompt: String, system: String): String {
        val adapter = adapters.firstOrNull { it.supports(config) }
            ?: throw IllegalStateException("Для этого AI-провайдера нет установленного адаптера")
        return adapter.complete(config, prompt, system)
    }
}

class AiProviderClient(private val config: AiProviderConfig) {
    fun complete(prompt: String, system: String = "Ты — помощник внутри аудиоплеера Глитчик. Отвечай на русском, если пользователь не попросил другой язык."): String {
        require(prompt.isNotBlank()) { "Сообщение пустое" }
        return AiProviderAdapterRegistry.complete(config, prompt, system)
    }

    internal fun completeBuiltIn(prompt: String, system: String): String {
        require(prompt.isNotBlank()) { "Сообщение пустое" }
        return when (config.protocol) {
            AiProtocol.OPENAI_COMPATIBLE -> openAiCompatible(prompt, system)
            AiProtocol.OPENAI_RESPONSES -> openAiResponses(prompt, system)
            AiProtocol.ANTHROPIC -> anthropic(prompt, system)
            AiProtocol.GEMINI -> gemini(prompt, system)
        }
    }

    /**
     * Fetch model IDs from the provider's standard model-list endpoint.
     * This is discovery only; the user still chooses which model to save.
     */
    fun listModels(): List<String> {
        val root = config.baseUrl.trimEnd('/')
        val response = when (config.protocol) {
            AiProtocol.OPENAI_COMPATIBLE, AiProtocol.OPENAI_RESPONSES -> {
                val base = root.removeSuffix("/responses").removeSuffix("/chat/completions").removeSuffix("/completions")
                val endpoint = if (base.endsWith("/models")) base else "$base/models"
                val authHeaders = config.apiKey.takeIf { it.isNotBlank() }
                    ?.let { mapOf("Authorization" to "Bearer $it") }
                    ?: emptyMap()
                requestGet(endpoint, authHeaders)
            }
            AiProtocol.ANTHROPIC -> {
                val base = root.removeSuffix("/v1/messages").removeSuffix("/messages")
                val endpoint = when {
                    base.endsWith("/v1/models") -> base
                    base.endsWith("/v1") -> "$base/models"
                    else -> "$base/v1/models"
                }
                requestGet(endpoint, mapOf(
                    "x-api-key" to config.apiKey,
                    "anthropic-version" to "2023-06-01"
                ))
            }
            AiProtocol.GEMINI -> {
                val base = root.substringBefore(":generateContent")
                val endpoint = when {
                    base.contains("/v1beta/models/") -> base.substringBefore("/models/") + "/models"
                    base.endsWith("/v1beta/models") -> base
                    base.endsWith("/v1beta") -> "$base/models"
                    base.endsWith("/models") -> base
                    else -> "$base/v1beta/models"
                }
                val keyHeaders = config.apiKey.takeIf { it.isNotBlank() }
                    ?.let { mapOf("x-goog-api-key" to it) }
                    ?: emptyMap()
                requestGet(endpoint, keyHeaders)
            }
        }

        val arrayName = if (config.protocol == AiProtocol.GEMINI) "models" else "data"
        val rows = response.optJSONArray(arrayName) ?: JSONArray()
        return (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            if (config.protocol == AiProtocol.GEMINI) {
                val methods = row.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                val canGenerateText = (0 until methods.length()).any {
                    methods.optString(it) == "generateContent"
                }
                if (!canGenerateText) return@mapNotNull null
            }
            val id = when (config.protocol) {
                AiProtocol.GEMINI -> row.optString("name").removePrefix("models/")
                else -> row.optString("id")
            }
            id.takeIf { it.isNotBlank() && it != "null" }
        }.distinct().sorted()
    }

    private fun openAiResponses(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = when {
            root.endsWith("/v1/responses") -> root
            root.endsWith("/responses") -> root
            root.endsWith("/v1") -> "$root/responses"
            else -> "$root/v1/responses"
        }
        val body = JSONObject()
            .put("model", config.model)
            .put("instructions", system)
            .put("input", prompt)
            .put("max_output_tokens", 512)
        val authHeaders = config.apiKey.takeIf { it.isNotBlank() }
            ?.let { mapOf("Authorization" to "Bearer $it") }
            ?: emptyMap()
        val response = request(endpoint, body, authHeaders)

        response.optString("output_text").takeIf { it.isNotBlank() }?.let { return it }
        val output = response.optJSONArray("output") ?: JSONArray()
        val text = buildList {
            for (index in 0 until output.length()) {
                val item = output.optJSONObject(index) ?: continue
                if (item.optString("type") != "message") continue
                val content = item.optJSONArray("content") ?: continue
                for (partIndex in 0 until content.length()) {
                    val part = content.optJSONObject(partIndex) ?: continue
                    if (part.optString("type") == "output_text") {
                        part.optString("text").takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
        }.joinToString("\n")
        return text.ifBlank {
            throw IllegalStateException("OpenAI Responses API не вернул текст ответа")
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
        // GPT-6 models do not accept temperature. Model-specific reasoning levels differ.
        val modelId = config.model.lowercase()
        if (modelId.startsWith("gpt-6")) {
            val supportsNone = modelId.startsWith("gpt-6-luna") ||
                modelId.startsWith("gpt-6-sol") ||
                modelId.startsWith("gpt-6.1-terra")
            body.put("reasoning_effort", if (supportsNone) "none" else "low")
            body.put("max_completion_tokens", 512)
        } else {
            body.put("temperature", 0.4)
            body.put("max_tokens", 512)
        }
        val authHeaders = config.apiKey.takeIf { it.isNotBlank() }
            ?.let { mapOf("Authorization" to "Bearer $it") }
            ?: emptyMap()
        val response = request(endpoint, body, authHeaders)
        return response.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
            ?.optString("content")?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Провайдер не вернул текст ответа: ${response.toString().take(700)}")
    }

    private fun anthropic(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = when {
            root.endsWith("/v1/messages") -> root
            root.endsWith("/v1") -> "$root/messages"
            else -> "$root/v1/messages"
        }
        val body = JSONObject()
            .put("model", config.model)
            .put("max_tokens", 768)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", prompt)))))
        val response = request(endpoint, body, mapOf(
            "x-api-key" to config.apiKey,
            "anthropic-version" to "2023-06-01"
        ))
        val blocks = response.optJSONArray("content") ?: JSONArray()
        return (0 until blocks.length()).mapNotNull { blocks.optJSONObject(it)?.optString("text") }
            .filter { it.isNotBlank() }.joinToString("\n")
            .ifBlank { throw IllegalStateException("Anthropic не вернул текст ответа") }
    }

    private fun gemini(prompt: String, system: String): String {
        val root = config.baseUrl.trimEnd('/')
        val endpoint = when {
            root.contains(":generateContent") -> root
            root.endsWith("/v1beta") -> root + "/models/" + config.model + ":generateContent"
            root.endsWith("/models") -> root + "/" + config.model + ":generateContent"
            else -> root + "/v1beta/models/" + config.model + ":generateContent"
        }
        val authHeaders = config.apiKey.takeIf { it.isNotBlank() }
            ?.let { mapOf("x-goog-api-key" to it) }
            ?: emptyMap()
        val generationConfig = JSONObject().put("maxOutputTokens", 512)
        if (config.model.startsWith("gemini-3")) {
            // Gemini 3.x recommends keeping sampling parameters at their defaults.
            // Low thinking keeps short player-control requests responsive.
            generationConfig.put(
                "thinkingConfig",
                JSONObject().put("thinkingLevel", "low")
            )
        } else {
            generationConfig.put("temperature", 0.4)
        }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", generationConfig)
        val response = request(endpoint, body, authHeaders)
        val candidates = response.optJSONArray("candidates") ?: JSONArray()
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
        return (0 until parts.length()).mapNotNull { parts.optJSONObject(it)?.optString("text") }
            .filter { it.isNotBlank() }.joinToString("\n")
            .ifBlank { throw IllegalStateException("Gemini не вернул текст ответа") }
    }

    private fun request(
        endpoint: String,
        body: JSONObject,
        headers: Map<String, String>
    ): JSONObject = performRequest("POST", endpoint, body, headers)

    private fun requestGet(
        endpoint: String,
        headers: Map<String, String>
    ): JSONObject = performRequest("GET", endpoint, null, headers)

    private fun performRequest(
        method: String,
        endpoint: String,
        body: JSONObject?,
        headers: Map<String, String>
    ): JSONObject {
        val url = URL(endpoint)
        val uri = url.toURI()
        val host = uri.host.orEmpty().removePrefix("[").removeSuffix("]")
        val localHost = host.equals("localhost", ignoreCase = true) ||
            host == "127.0.0.1"
        require(uri.userInfo == null && uri.fragment == null) {
            "URL провайдера не должна содержать логин, пароль или fragment"
        }
        require(uri.scheme.equals("https", ignoreCase = true) ||
            (uri.scheme.equals("http", ignoreCase = true) && localHost)
        ) {
            "Для удалённых AI-провайдеров требуется HTTPS; HTTP разрешён только для loopback"
        }
        require(host.isNotBlank()) { "Не указан адрес AI-провайдера" }

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 90_000
            instanceFollowRedirects = false
            useCaches = false
            doOutput = body != null
            setRequestProperty("Accept", "application/json")
            if (body != null) setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (name, value) ->
                if (value.isNotBlank()) setRequestProperty(name, value)
            }
        }
        try {
            if (body != null) {
                connection.outputStream.use {
                    it.write(body.toString().toByteArray(StandardCharsets.UTF_8))
                }
            }
            val status = connection.responseCode
            if (status in 300..399) {
                throw IllegalStateException(
                    "AI API вернул перенаправление HTTP $status. Укажи конечный HTTPS endpoint."
                )
            }
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = readBoundedResponse(stream)
            if (status !in 200..299) {
                val message = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    "AI API HTTP $status: ${message?.takeIf { it.isNotBlank() } ?: text.take(600)}"
                )
            }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun readBoundedResponse(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return stream.bufferedReader(StandardCharsets.UTF_8).use { reader ->
            val result = StringBuilder()
            val buffer = CharArray(8_192)
            var total = 0
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_RESPONSE_CHARS) {
                    "Ответ AI-провайдера превысил допустимый размер 1 МБ"
                }
                result.append(buffer, 0, count)
            }
            result.toString()
        }
    }

    private companion object {
        const val MAX_RESPONSE_CHARS = 1_048_576
    }
}
