package com.glitch.agentconnect

import android.net.Uri
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ProviderClient {
    suspend fun complete(
        protocol: String,
        baseUrl: String,
        model: String,
        apiKey: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        require(prompt.isNotBlank() && prompt.length <= 8_000) {
            "Текст запроса должен содержать от 1 до 8 000 символов."
        }
        require(model.isNotBlank() && model.length <= 160) { "Укажи Model ID." }

        val normalized = baseUrl.trim().trimEnd('/')
        val uri = Uri.parse(normalized)
        val host = uri.host?.lowercase().orEmpty()
        val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
        require(uri.scheme == "https" || (uri.scheme == "http" && loopback)) {
            "Для удалённого API нужен HTTPS. HTTP разрешён только для localhost."
        }
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Base URL не должен содержать логин, пароль, query или fragment."
        }

        val client = HttpClient(CIO) {
            followRedirects = false
            install(HttpTimeout) {
                connectTimeoutMillis = 8_000
                requestTimeoutMillis = 35_000
                socketTimeoutMillis = 35_000
            }
        }
        try {
            val endpoint: String
            val payload: JSONObject
            val headers = mutableMapOf<String, String>()

            when (protocol.lowercase()) {
                "anthropic" -> {
                    require(apiKey.isNotBlank()) { "Anthropic требует собственный API key." }
                    endpoint = normalized + "/v1/messages"
                    headers["x-api-key"] = apiKey
                    headers["anthropic-version"] = "2023-06-01"
                    payload = JSONObject()
                        .put("model", model)
                        .put("max_tokens", 900)
                        .put(
                            "messages",
                            JSONArray().put(
                                JSONObject()
                                    .put("role", "user")
                                    .put("content", prompt)
                            )
                        )
                }
                "gemini" -> {
                    require(apiKey.isNotBlank()) { "Gemini API требует собственный API key." }
                    val base = normalized.removeSuffix("/v1beta")
                    endpoint = base + "/v1beta/models/" + Uri.encode(model) + ":generateContent"
                    headers["x-goog-api-key"] = apiKey
                    payload = JSONObject()
                        .put(
                            "contents",
                            JSONArray().put(
                                JSONObject()
                                    .put("role", "user")
                                    .put(
                                        "parts",
                                        JSONArray().put(JSONObject().put("text", prompt))
                                    )
                            )
                        )
                        .put(
                            "generationConfig",
                            JSONObject().put("maxOutputTokens", 900)
                        )
                }
                "openai-responses" -> {
                    require(apiKey.isNotBlank()) { "OpenAI Responses API требует собственный API key." }
                    endpoint = normalized + "/responses"
                    headers[HttpHeaders.Authorization] = "Bearer " + apiKey
                    payload = JSONObject()
                        .put("model", model)
                        .put("input", prompt)
                        .put("max_output_tokens", 900)
                }
                "openai-compatible" -> {
                    endpoint = normalized + "/chat/completions"
                    if (apiKey.isNotBlank()) {
                        headers[HttpHeaders.Authorization] = "Bearer " + apiKey
                    }
                    payload = JSONObject()
                        .put("model", model)
                        .put(
                            "messages",
                            JSONArray().put(
                                JSONObject()
                                    .put("role", "user")
                                    .put("content", prompt)
                            )
                        )
                        .put("max_tokens", 900)
                }
                else -> error(
                                    "Неподдерживаемый протокол. Используй openai-responses, openai-compatible, anthropic или gemini."
                )
            }

            val response = client.post(endpoint) {
                contentType(ContentType.Application.Json)
                headers.forEach { (name, value) -> header(name, value) }
                setBody(payload.toString())
            }

            val responseText = response.bodyAsText()
            if (response.status.value !in 200..299) {
                error(
                    "API вернул HTTP " + response.status.value +
                        ". Проверь URL, ключ, модель, протокол и лимит."
                )
            }
            val json = JSONObject(responseText)
            val answer = when (protocol.lowercase()) {
                "openai-responses" -> {
                    val output = json.optJSONArray("output") ?: JSONArray()
                    buildString {
                        for (index in 0 until output.length()) {
                            val item = output.optJSONObject(index) ?: continue
                            if (item.optString("type") != "message") continue
                            val blocks = item.optJSONArray("content") ?: JSONArray()
                            for (blockIndex in 0 until blocks.length()) {
                                val block = blocks.optJSONObject(blockIndex) ?: continue
                                val type = block.optString("type")
                                if (type == "output_text" || type == "text") {
                                    val value = block.optString("text")
                                    if (value.isNotBlank()) {
                                        if (isNotEmpty()) append('\\n')
                                        append(value)
                                    }
                                }
                            }
                        }
                    }
                }
                "anthropic" -> {
                    val blocks = json.optJSONArray("content") ?: JSONArray()
                    buildString {
                        for (index in 0 until blocks.length()) {
                            val block = blocks.optJSONObject(index) ?: continue
                            if (block.optString("type") == "text") {
                                val value = block.optString("text")
                                if (value.isNotBlank()) {
                                    if (isNotEmpty()) append('\n')
                                    append(value)
                                }
                            }
                        }
                    }
                }
                "gemini" -> {
                    val candidates = json.optJSONArray("candidates") ?: JSONArray()
                    val first = candidates.optJSONObject(0)
                        ?: error("Gemini не вернул кандидата ответа.")
                    val parts = first.optJSONObject("content")?.optJSONArray("parts")
                        ?: JSONArray()
                    buildString {
                        for (index in 0 until parts.length()) {
                            val part = parts.optJSONObject(index) ?: continue
                            val value = part.optString("text")
                            if (value.isNotBlank()) {
                                if (isNotEmpty()) append('\n')
                                append(value)
                            }
                        }
                    }
                }
                else -> {
                    val choices = json.optJSONArray("choices")
                        ?: error("Ответ API не содержит choices.")
                    val first = choices.optJSONObject(0)
                        ?: error("Провайдер вернул пустой ответ.")
                    val message = first.optJSONObject("message")
                        ?: error("В ответе нет message.")
                    message.optString("content")
                }
            }
            answer.takeIf { it.isNotBlank() } ?: error("Провайдер вернул пустой текст.")
        } finally {
            client.close()
        }
    }
}
