package com.glitchik.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Native HTTP client for OpenAI-compatible chat completions, Anthropic Messages
 * and Gemini generateContent. Invoke complete() from a coroutine; network I/O
 * is dispatched to Dispatchers.IO.
 */
class AiProviderClient(private val config: AiProviderConfig) {
    suspend fun complete(
        messages: List<AiChatMessage>,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT
    ): String = withContext(Dispatchers.IO) {
        completeBlocking(messages, systemPrompt)
    }

    private fun completeBlocking(
        messages: List<AiChatMessage>,
        systemPrompt: String
    ): String {
        validateInput(messages, systemPrompt)
        val baseUrl = AiEndpointPolicy.normalizeBaseUrl(config.baseUrl)
        val endpoint = AiEndpointPolicy.normalizeBaseUrl(buildEndpoint(baseUrl))
        val body = buildRequestBody(messages, systemPrompt)
        val headers = buildHeaders()
        val response = postJson(endpoint, body, headers)
        return parseResponse(response).ifBlank {
            throw IllegalStateException("AI-провайдер вернул пустой текстовый ответ.")
        }
    }

    private fun validateInput(messages: List<AiChatMessage>, systemPrompt: String) {
        require(config.name.isNotBlank()) { "Не указано название AI-подключения." }
        require(config.model.isNotBlank() && config.model.length <= MAX_MODEL_LENGTH) {
            "Укажи корректный ID модели."
        }
        require(config.apiKey.length <= MAX_API_KEY_LENGTH) { "API key слишком длинный." }
        require(messages.isNotEmpty()) { "Диалог пустой." }
        require(messages.size <= MAX_HISTORY_MESSAGES) {
            "Слишком длинная история диалога. Начни новый чат."
        }
        require(messages.last().role == "user") { "Последнее сообщение должно быть от пользователя." }
        val messageBytes = messages.sumOf {
            it.content.toByteArray(StandardCharsets.UTF_8).size
        }
        require(messageBytes <= MAX_HISTORY_BYTES) {
            "История диалога слишком большая. Начни новый чат."
        }
        require(systemPrompt.toByteArray(StandardCharsets.UTF_8).size <= MAX_SYSTEM_BYTES) {
            "Системная инструкция слишком большая."
        }
    }

    private fun buildEndpoint(baseUrl: String): String = when (config.protocol) {
        AiProtocol.OPENAI_COMPATIBLE -> {
            if (baseUrl.endsWith("/chat/completions")) baseUrl
            else "$baseUrl/chat/completions"
        }
        AiProtocol.ANTHROPIC -> when {
            baseUrl.endsWith("/v1/messages") -> baseUrl
            baseUrl.endsWith("/v1") -> "$baseUrl/messages"
            else -> "$baseUrl/v1/messages"
        }
        AiProtocol.GEMINI -> {
            if (baseUrl.endsWith(":generateContent")) {
                baseUrl
            } else {
                val modelPath = URLEncoder.encode(
                    config.model.removePrefix("models/"),
                    StandardCharsets.UTF_8.name()
                ).replace("+", "%20")
                "$baseUrl/v1beta/models/$modelPath:generateContent"
            }
        }
    }

    private fun buildHeaders(): Map<String, String> = buildMap {
        when (config.protocol) {
            AiProtocol.OPENAI_COMPATIBLE -> {
                if (config.apiKey.isNotBlank()) {
                    put("Authorization", "Bearer " + config.apiKey)
                }
            }
            AiProtocol.ANTHROPIC -> {
                put("anthropic-version", ANTHROPIC_API_VERSION)
                if (config.apiKey.isNotBlank()) put("x-api-key", config.apiKey)
            }
            AiProtocol.GEMINI -> {
                if (config.apiKey.isNotBlank()) put("x-goog-api-key", config.apiKey)
            }
        }
    }

    private fun buildRequestBody(
        messages: List<AiChatMessage>,
        systemPrompt: String
    ): JSONObject = when (config.protocol) {
        AiProtocol.OPENAI_COMPATIBLE -> {
            val chatMessages = JSONArray()
            if (systemPrompt.isNotBlank()) {
                chatMessages.put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", systemPrompt)
                )
            }
            messages.forEach { message ->
                chatMessages.put(
                    JSONObject()
                        .put("role", message.role)
                        .put("content", message.content)
                )
            }
            JSONObject()
                .put("model", config.model)
                .put("messages", chatMessages)
                .put("max_tokens", DEFAULT_MAX_OUTPUT_TOKENS)
        }
        AiProtocol.ANTHROPIC -> {
            val chatMessages = JSONArray()
            messages.forEach { message ->
                chatMessages.put(
                    JSONObject()
                        .put("role", message.role)
                        .put(
                            "content",
                            JSONArray().put(
                                JSONObject()
                                    .put("type", "text")
                                    .put("text", message.content)
                            )
                        )
                )
            }
            JSONObject()
                .put("model", config.model)
                .put("max_tokens", DEFAULT_MAX_OUTPUT_TOKENS)
                .put("system", systemPrompt)
                .put("messages", chatMessages)
        }
        AiProtocol.GEMINI -> {
            val contents = JSONArray()
            messages.forEach { message ->
                contents.put(
                    JSONObject()
                        .put("role", if (message.role == "assistant") "model" else "user")
                        .put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", message.content))
                        )
                )
            }
            JSONObject()
                .put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt))
                    )
                )
                .put("contents", contents)
                .put(
                    "generationConfig",
                    JSONObject().put("maxOutputTokens", DEFAULT_MAX_OUTPUT_TOKENS)
                )
        }
    }

    private fun postJson(
        endpoint: String,
        body: JSONObject,
        headers: Map<String, String>
    ): JSONObject {
        val payload = body.toString().toByteArray(StandardCharsets.UTF_8)
        require(payload.size <= MAX_REQUEST_BYTES) { "Размер AI-запроса превышает лимит." }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            doOutput = true
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (name, value) ->
                if (value.isNotBlank()) setRequestProperty(name, value)
            }
        }

        try {
            connection.outputStream.use { output -> output.write(payload) }
            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseText = stream?.use { readUtf8Limited(it, MAX_RESPONSE_BYTES) }.orEmpty()
            if (status !in 200..299) {
                val message = extractErrorMessage(responseText)
                val detail = message.takeIf(String::isNotBlank)?.let { ": " + it } ?: "."
                throw IllegalStateException("AI API вернул HTTP $status$detail")
            }
            if (responseText.isBlank()) {
                throw IllegalStateException("AI API вернул пустой ответ.")
            }
            return JSONObject(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseResponse(response: JSONObject): String = when (config.protocol) {
        AiProtocol.OPENAI_COMPATIBLE -> {
            val message = response.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
            extractOpenAiText(message?.opt("content"))
        }
        AiProtocol.ANTHROPIC -> {
            extractTextParts(response.optJSONArray("content"))
        }
        AiProtocol.GEMINI -> {
            val parts = response.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            extractTextParts(parts)
        }
    }

    private fun extractOpenAiText(value: Any?): String = when (value) {
        is String -> value.trim()
        is JSONArray -> extractTextParts(value)
        else -> ""
    }

    private fun extractTextParts(parts: JSONArray?): String {
        if (parts == null) return ""
        return (0 until parts.length())
            .mapNotNull { index -> parts.optJSONObject(index)?.optString("text") }
            .filter(String::isNotBlank)
            .joinToString("\n")
            .trim()
    }

    private fun extractErrorMessage(responseText: String): String {
        val json = runCatching { JSONObject(responseText) }.getOrNull()
        val error = json?.opt("error")
        val providerMessage = when (error) {
            is JSONObject -> error.optString("message")
            is String -> error
            else -> json?.optString("message").orEmpty()
        }
        return (providerMessage.ifBlank { responseText })
            .replace('\n', ' ')
            .take(MAX_ERROR_MESSAGE_CHARS)
    }

    private fun readUtf8Limited(input: InputStream, maxBytes: Int): String {
        val output = ByteArrayOutputStream(minOf(maxBytes, 8_192))
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Ответ AI API превышает допустимый размер." }
            output.write(buffer, 0, count)
        }
        return String(output.toByteArray(), StandardCharsets.UTF_8)
    }

    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "Ты — AI-помощник внутри Glitchik. Отвечай на русском, если пользователь не попросил другой язык. Не выдумывай факты; явно отмечай неопределённость."

        private const val ANTHROPIC_API_VERSION = "2023-06-01"
        private const val DEFAULT_MAX_OUTPUT_TOKENS = 1_024
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 90_000
        private const val MAX_MODEL_LENGTH = 200
        private const val MAX_API_KEY_LENGTH = 4_096
        private const val MAX_HISTORY_MESSAGES = 40
        private const val MAX_HISTORY_BYTES = 250 * 1_024
        private const val MAX_SYSTEM_BYTES = 10 * 1_024
        private const val MAX_REQUEST_BYTES = 512 * 1_024
        private const val MAX_RESPONSE_BYTES = 2 * 1_024 * 1_024
        private const val MAX_ERROR_MESSAGE_CHARS = 600
    }
}
