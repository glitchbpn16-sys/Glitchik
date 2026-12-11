package com.glitchik.app.integration

import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class SpotifyHttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val connectTimeoutMs: Int = 20_000,
    val readTimeoutMs: Int = 20_000
)

data class SpotifyHttpResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterSeconds: Long? = null
)

fun interface SpotifyHttpTransport {
    fun execute(request: SpotifyHttpRequest): SpotifyHttpResponse
}

/** A small, synchronous transport; callers must execute it on Dispatchers.IO. */
class UrlConnectionSpotifyHttpTransport : SpotifyHttpTransport {
    override fun execute(request: SpotifyHttpRequest): SpotifyHttpResponse {
        val connection = (URL(request.url).openConnection() as HttpURLConnection).apply {
            requestMethod = request.method
            connectTimeout = request.connectTimeoutMs.coerceIn(1_000, 60_000)
            readTimeout = request.readTimeoutMs.coerceIn(1_000, 60_000)
            useCaches = false
            instanceFollowRedirects = true
            request.headers.forEach { (name, value) -> setRequestProperty(name, value) }
            if (request.body != null) doOutput = true
        }

        return try {
            request.body?.let { body ->
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            SpotifyHttpResponse(
                statusCode = status,
                body = responseBody,
                retryAfterSeconds = connection.getHeaderField("Retry-After")?.toLongOrNull()
            )
        } finally {
            connection.disconnect()
        }
    }
}
