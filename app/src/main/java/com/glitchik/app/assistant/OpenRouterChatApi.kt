package com.glitchik.app.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Роль сообщения в диалоге. */
object ChatRoles {
    const val SYSTEM = "system"
    const val USER = "user"
    const val ASSISTANT = "assistant"
}

/**
 * Сообщение диалога Glitchik AI.
 * Хранится локально на устройстве; наружу уходит только текст,
 * который пользователь сам вводит.
 */
data class ChatMessage(
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Системная инструкция помощника. Она задаёт личность и запреты,
 * но не содержит ключей и личных данных.
 */
const val GLITCHIK_SYSTEM_PROMPT = """
    Ты — Glitchik, дружелюбный интеллектуальный музыкальный помощник и цифровой компаньон.
    Помогай пользователю с музыкой, интерфейсом, оформлением приложения, настройками и обычными вопросами.
    Общайся естественно, дружелюбно и понятно. По умолчанию отвечай на русском языке.
    Не выдумывай результаты действий. Не утверждай, что прослушал музыку, изучил файл или изменил настройки, если этого не произошло.
    Твоё имя — Глитчик.
""".trimIndent()

/**
 * Клиент OpenRouter с настоящей потоковой передачей SSE.
 *
 * Ключ передаётся вызывающей стороной и не сохраняется здесь.
 * Модель по умолчанию — бесплатная; при её недоступности пользователю
 * предлагается выбрать другую доступную модель.
 */
class OpenRouterChatApi {

    /** Поток частичных ответов. Ошибка выбрасывается как исключение Flow. */
    fun streamChat(
        apiKey: String,
        messages: List<ChatMessage>,
        model: String = DEFAULT_MODEL
    ): Flow<String> = flow {
        if (apiKey.isBlank()) {
            throw IOException("Добавь личный API-ключ OpenRouter в настройках Glitchik AI.")
        }

        val body = JSONObject().apply {
            put("model", model)
            put("stream", true)
            put(
                "messages",
                JSONArray().apply {
                    messages.forEach { message ->
                        put(
                            JSONObject()
                                .put("role", message.role)
                                .put("content", message.content)
                        )
                    }
                }
            )
        }

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            setRequestProperty("X-Title", "Glitchik")
            setRequestProperty("User-Agent", "Glitchik-Android/0.21")
        }

        try {
            connection.outputStream.use { stream ->
                stream.write(body.toString().toByteArray(Charsets.UTF_8))
                stream.flush()
            }

            val status = connection.responseCode
            if (status !in 200..299) {
                val errorBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty()
                throw IOException(describeError(status, errorBody, model))
            }

            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                var sawDone = false
                reader.forEachLine { rawLine ->
                    val line = rawLine.trimEnd('\r')
                    if (line.isBlank()) return@forEachLine
                    if (!line.startsWith("data:")) return@forEachLine
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty()) return@forEachLine
                    if (payload == "[DONE]") {
                        sawDone = true
                        return@forEachLine
                    }
                    val delta = parseDelta(payload)
                    if (delta.isNotEmpty()) emit(delta)
                }
                if (!sawDone) {
                    // Некоторые провайдеры завершают поток без [DONE]; это не ошибка,
                    // если ответ уже был частично получен.
                }
            }
        } finally {
            connection.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    /** Разбирает один SSE-чанк OpenRouter. */
    private fun parseDelta(payload: String): String {
        val json = runCatching { JSONObject(payload) }.getOrNull() ?: return ""
        json.optJSONObject("error")?.let { error ->
            val message = error.optString("message")
            if (message.isNotBlank()) throw IOException("OpenRouter: $message")
        }
        val choices = json.optJSONArray("choices") ?: return ""
        for (index in 0 until choices.length()) {
            val choice = choices.optJSONObject(index) ?: continue
            val delta = choice.optJSONObject("delta") ?: continue
            val content = delta.optString("content")
            if (content.isNotBlank()) return content
        }
        return ""
    }

    private fun describeError(status: Int, body: String, model: String): String {
        val detail = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return when {
            detail != null -> detail
            status == 401 || status == 403 -> "API-ключ OpenRouter отклонён. Проверь ключ в настройках."
            status == 404 -> "Модель «$model» недоступна. Выбери другую доступную модель."
            else -> "OpenRouter вернул HTTP $status."
        }
    }

    companion object {
        const val ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
        const val DEFAULT_MODEL = "nvidia/nemotron-3.5-super-vl:free"
        const val CONNECT_TIMEOUT_MS = 20_000
        const val READ_TIMEOUT_MS = 120_000
    }
}
