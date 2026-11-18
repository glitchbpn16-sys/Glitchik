package com.glitch.agentconnect

import android.net.Uri
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ProviderClient {
    suspend fun complete(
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
            val payload = JSONObject()
                .put("model", model)
                .put("messages", org.json.JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt)
                ))
                .put("max_tokens", 900)

            val response = client.post(normalized + "/chat/completions") {
                contentType(ContentType.Application.Json)
                if (apiKey.isNotBlank()) {
                    headers.append(HttpHeaders.Authorization, "Bearer " + apiKey)
                }
                setBody(payload.toString())
            }

            if (response.status.value !in 200..299) {
                error("API вернул HTTP " + response.status.value + ". Проверь URL, ключ, модель и лимит.")
            }
            val json = JSONObject(response.bodyAsText())
            val choices = json.optJSONArray("choices") ?: error("Ответ API не содержит choices.")
            val first = choices.optJSONObject(0) ?: error("Провайдер вернул пустой ответ.")
            val message = first.optJSONObject("message") ?: error("В ответе нет message.")
            message.optString("content").takeIf { it.isNotBlank() }
                ?: error("Провайдер вернул пустой текст.")
        } finally {
            client.close()
        }
    }
}
