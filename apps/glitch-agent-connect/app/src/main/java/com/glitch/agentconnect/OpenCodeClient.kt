package com.glitch.agentconnect

import android.net.Uri
import android.util.Base64
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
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

data class OpenCodeSession(
    val id: String,
    val title: String
)

class OpenCodeClient {
    suspend fun checkServer(baseUrl: String, username: String, password: String): String =
        withContext(Dispatchers.IO) {
            val response = request(baseUrl, username, password, "GET", "/api/info")
            val json = JSONObject(response)
            json.optString("name").ifBlank {
                json.optString("version").ifBlank { "OpenCode API отвечает." }
            }
        }

    suspend fun submitTask(
        baseUrl: String,
        username: String,
        password: String,
        prompt: String,
        existingSessionId: String? = null
    ): OpenCodeSession = withContext(Dispatchers.IO) {
        val task = prompt.trim()
        require(task.isNotEmpty()) { "Опиши задачу для кодирующего агента." }
        require(task.length <= MAX_PROMPT_CHARS) {
            "Задача слишком длинная. Максимум $MAX_PROMPT_CHARS символов."
        }

        val sessionId = existingSessionId?.takeIf { it.isNotBlank() } ?: run {
            val created = request(
                baseUrl,
                username,
                password,
                "POST",
                "/api/session",
                JSONObject()
                    .put("title", "Glitch Agent Connect task")
                    .toString()
            )
            val root = JSONObject(created)
            val data = root.optJSONObject("data") ?: root
            data.optString("id").takeIf { it.isNotBlank() }
                ?: error("OpenCode не вернул ID созданной сессии.")
        }

        request(
            baseUrl,
            username,
            password,
            "POST",
            "/api/session/${Uri.encode(sessionId)}/prompt",
            JSONObject()
                .put("text", task)
                .put("delivery", "steer")
                .toString()
        )

        OpenCodeSession(
            id = sessionId,
            title = "Coding task accepted"
        )
    }

    suspend fun readRecentMessages(
        baseUrl: String,
        username: String,
        password: String,
        sessionId: String
    ): List<String> = withContext(Dispatchers.IO) {
        require(sessionId.isNotBlank()) { "Сначала отправь задачу." }
        val raw = request(
            baseUrl,
            username,
            password,
            "GET",
            "/api/session/${Uri.encode(sessionId)}/message?limit=8&order=desc"
        )
        val trimmed = raw.trimStart()
        val root = if (trimmed.startsWith("{")) JSONObject(raw) else JSONObject()
        val data = root.optJSONArray("data")
            ?: root.optJSONArray("messages")
            ?: if (trimmed.startsWith("[")) JSONArray(raw) else JSONArray()

        buildList {
            for (index in 0 until data.length()) {
                val message = data.optJSONObject(index) ?: continue
                val info = message.optJSONObject("info") ?: message
                if (info.optString("type") != "assistant") continue

                // OpenCode v1 wrapped message text in "parts"; v2 exposes
                // assistant text blocks as "content". Accept both wire shapes.
                val parts = message.optJSONArray("parts")
                    ?: message.optJSONArray("content")
                    ?: info.optJSONArray("content")
                    ?: JSONArray()

                val text = buildString {
                    for (partIndex in 0 until parts.length()) {
                        val part = parts.optJSONObject(partIndex) ?: continue
                        if (part.optString("type") == "text") {
                            val value = part.optString("text")
                            if (value.isNotBlank()) {
                                if (isNotEmpty()) append('\n')
                                append(value)
                            }
                        }
                    }
                }.trim()

                if (text.isNotBlank()) add(text.take(MAX_MESSAGE_CHARS))
            }
        }
    }

    private suspend fun request(
        baseUrl: String,
        username: String,
        password: String,
        method: String,
        path: String,
        body: String? = null
    ): String {
        val normalized = baseUrl.trim().trimEnd('/')
        val uri = Uri.parse(normalized)
        val host = uri.host?.lowercase().orEmpty()
        val loopback = host == "localhost" || host == "127.0.0.1" || host == "::1"
        require(uri.scheme == "https" || (uri.scheme == "http" && loopback)) {
            "OpenCode Cloud должен использовать HTTPS. HTTP разрешён только для localhost."
        }
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Base URL не должен содержать логин, пароль, query или fragment."
        }
        require(username.isNotBlank() && password.isNotBlank()) {
            "Нужны имя пользователя и пароль OpenCode Server."
        }

        val auth = Base64.encodeToString(
            (username + ":" + password).toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        val client = HttpClient(CIO) {
            expectSuccess = false
            followRedirects = false
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 45_000
                socketTimeoutMillis = 45_000
            }
        }

        try {
            val response = when (method) {
                "GET" -> client.get(normalized + path) {
                    header(HttpHeaders.Authorization, "Basic " + auth)
                    header(HttpHeaders.Accept, "application/json")
                }
                "POST" -> client.post(normalized + path) {
                    header(HttpHeaders.Authorization, "Basic " + auth)
                    header(HttpHeaders.Accept, "application/json")
                    contentType(ContentType.Application.Json)
                    setBody(body ?: "{}")
                }
                else -> error("Unsupported HTTP method.")
            }

            val responseText = response.bodyAsText()
            if (response.status.value !in 200..299) {
                val safeHint = when (response.status.value) {
                    401, 403 -> "Проверь OpenCode Server username и password."
                    404 -> "Проверь адрес сервера и доступность API."
                    409 -> "Сессия занята. Подожди завершения текущей задачи."
                    else -> "HTTP ${response.status.value}. Проверь сервер и его логи."
                }
                error(safeHint)
            }
            return responseText
        } finally {
            client.close()
        }
    }

    companion object {
        const val MAX_PROMPT_CHARS = 12_000
        const val MAX_MESSAGE_CHARS = 8_000
    }
}
