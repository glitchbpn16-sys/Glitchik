package com.glitchik.extractors

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Tiny blocking HTTP helper. Extractor functions are blocking on purpose:
 * callers run them on Dispatchers.IO. Keeping coroutines out of this module
 * makes it reusable from any Android component and easy to unit test.
 */
object ExtractorHttp {
    private const val USER_AGENT = "Glitchik-Extractors/0.21 (Android)"

    fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    fun getText(url: String): String {
        val connection = open(url)
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("HTTP $status от ${connection.url.host}")
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Follows redirects (Audius stream/download endpoints answer with a
     * redirect to the actual media file) and returns the final URL.
     */
    fun resolveRedirectFinalUrl(url: String): String {
        val connection = open(url)
        try {
            connection.responseCode
            return connection.url.toString()
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/json, audio/*, */*")
        connection.setRequestProperty("User-Agent", USER_AGENT)
        return connection
    }
}
