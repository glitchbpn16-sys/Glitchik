package com.glitchik.app.ai

import java.net.URI
import java.util.Locale

/**
 * Validates provider endpoints before credentials are attached to a request.
 *
 * Remote endpoints must use HTTPS. Plain HTTP is deliberately limited to
 * loopback hosts for on-device Ollama / LM Studio instances.
 */
object AiEndpointPolicy {
    const val MAX_ENDPOINT_LENGTH = 2_048

    fun normalizeBaseUrl(raw: String): String {
        val value = raw.trim()
        require(value.isNotEmpty()) { "Укажи API Base URL." }
        require(value.length <= MAX_ENDPOINT_LENGTH) { "API endpoint слишком длинный." }
        require(value.none(Char::isWhitespace)) { "API endpoint не должен содержать пробелы." }

        val uri = try {
            URI(value)
        } catch (_: Exception) {
            throw IllegalArgumentException("Некорректный API endpoint.")
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
            ?: throw IllegalArgumentException("В API endpoint отсутствует схема HTTPS.")
        val host = uri.host?.trim('[', ']')?.lowercase(Locale.ROOT)
            ?: throw IllegalArgumentException("В API endpoint отсутствует корректный адрес сервера.")

        require(uri.isAbsolute && !uri.isOpaque) { "Укажи полный URL API endpoint." }
        require(uri.rawUserInfo == null) { "Логины и ключи нельзя помещать в URL." }
        require(uri.rawQuery == null && uri.rawFragment == null) {
            "Query-параметры и фрагменты запрещены в API Base URL."
        }
        require(uri.port == -1 || uri.port in 1..65_535) { "Некорректный порт API endpoint." }
        require(host != "openrouter.ai" && !host.endsWith(".openrouter.ai")) {
            "OpenRouter доступен только пользователям от 18 лет; это подключение отключено в этой сборке."
        }

        when (scheme) {
            "https" -> Unit
            "http" -> require(isLoopback(host)) {
                "Для удалённых AI-провайдеров требуется HTTPS. HTTP разрешён только для localhost."
            }
            else -> throw IllegalArgumentException("Разрешены только HTTPS и локальный HTTP.")
        }

        return value.trimEnd('/').also {
            require(it.isNotEmpty()) { "Укажи корректный API endpoint." }
        }
    }

    private fun isLoopback(host: String): Boolean =
        host == "localhost" || host == "127.0.0.1"
}
