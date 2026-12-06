package com.glitchik.app.services

import android.net.Uri
import com.glitchik.app.network.readUtf8Limited
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Public catalog connectors that do not require putting private API secrets in
 * the APK. Audius provides its own stream endpoint for catalog tracks; Radio
 * Browser supplies station metadata and HTTPS stream URLs.
 */
data class AudiusTrackResult(
    val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String?,
    val durationMs: Long?,
    val permalink: String,
    val streamUrl: String
)

data class RadioBrowserStation(
    val id: String,
    val name: String,
    val country: String,
    val tags: String,
    val codec: String,
    val bitrateKbps: Int,
    val faviconUrl: String?,
    val homepageUrl: String?,
    val streamUrl: String
)

class OpenCatalogConnectors {
    fun searchAudius(query: String, limit: Int = 12): List<AudiusTrackResult> {
        require(query.isNotBlank()) { "Введи запрос для Audius" }
        val uri = Uri.parse("$AUDIUS_API/tracks/search").buildUpon()
            .appendQueryParameter("query", query.trim())
            .appendQueryParameter("limit", limit.coerceIn(1, 25).toString())
            .build()
        val root = requestJson(uri.toString())
        val data = root.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = item.optString("title").ifBlank { "Трек Audius" }
                val user = item.optJSONObject("user")
                val artist = user?.optString("name").orEmpty().ifBlank { "Исполнитель Audius" }
                val album = item.optString("album_title").takeIf { it.isNotBlank() }
                val artwork = item.optJSONObject("artwork")
                val artworkUrl = sequenceOf("480x480", "1000x1000", "150x150")
                    .mapNotNull { size -> artwork?.optString(size)?.takeIf(::isHttps) }
                    .firstOrNull()
                val permalink = item.optString("permalink").takeIf { it.startsWith("https://") }
                    ?: "https://audius.co"
                val stream = "$AUDIUS_API/tracks/${Uri.encode(id)}/stream"
                add(
                    AudiusTrackResult(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        artworkUrl = artworkUrl,
                        durationMs = item.optLong("duration", 0L).takeIf { it > 0L }?.times(1_000L),
                        permalink = permalink,
                        streamUrl = stream
                    )
                )
            }
        }
    }

    fun searchRadioStations(query: String, limit: Int = 15): List<RadioBrowserStation> {
        require(query.isNotBlank()) { "Введи название радиостанции или жанр" }
        val safeLimit = limit.coerceIn(1, 30)
        var lastError: Exception? = null
        for (host in RADIO_HOSTS) {
            try {
                val uri = Uri.parse("$host/json/stations/search").buildUpon()
                    .appendQueryParameter("name", query.trim())
                    .appendQueryParameter("limit", safeLimit.toString())
                    .appendQueryParameter("hidebroken", "true")
                    .appendQueryParameter("order", "clickcount")
                    .appendQueryParameter("reverse", "true")
                    .build()
                val rows = requestArray(uri.toString())
                return buildList {
                    for (index in 0 until rows.length()) {
                        val item = rows.optJSONObject(index) ?: continue
                        val id = item.optString("stationuuid")
                            .takeIf { it.matches(Regex("[A-Fa-f0-9-]{16,40}")) } ?: continue
                        val stream = item.optString("url_resolved").takeIf(::isHttps) ?: continue
                        if (item.optInt("lastcheckok", 0) != 1 || item.optInt("hls", 0) != 0) continue
                        add(
                            RadioBrowserStation(
                                id = id,
                                name = item.optString("name").ifBlank { "Интернет-радио" },
                                country = item.optString("country"),
                                tags = item.optString("tags"),
                                codec = item.optString("codec"),
                                bitrateKbps = item.optInt("bitrate", 0).coerceAtLeast(0),
                                faviconUrl = item.optString("favicon").takeIf(::isHttps),
                                homepageUrl = item.optString("homepage").takeIf(::isHttps),
                                streamUrl = stream
                            )
                        )
                    }
                }
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IllegalStateException(lastError?.message ?: "Каталог Radio Browser временно недоступен")
    }

    /**
     * Notifies Radio Browser that the listener started a station. Its API
     * documents this click endpoint and returns the preferred resolved URL.
     */
    fun resolveRadioStation(station: RadioBrowserStation): String {
        val encodedId = Uri.encode(station.id)
        for (host in RADIO_HOSTS) {
            val url = "$host/json/url/$encodedId"
            val resolved = runCatching { requestJson(url).optString("url") }.getOrNull()
            if (resolved != null && isHttps(resolved)) return resolved
        }
        return station.streamUrl.takeIf(::isHttps)
            ?: throw IllegalStateException("У радиостанции нет безопасного HTTPS-потока")
    }

    private fun requestJson(url: String): JSONObject {
        val connection = openConnection(url)
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readUtf8Limited(MAX_JSON_RESPONSE_BYTES) }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("API вернул HTTP $status")
            if (body.isBlank()) throw IllegalStateException("API вернул пустой ответ")
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun requestArray(url: String): JSONArray {
        val connection = openConnection(url)
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { it.readUtf8Limited(MAX_JSON_RESPONSE_BYTES) }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("API вернул HTTP $status")
            if (body.isBlank()) throw IllegalStateException("API вернул пустой ответ")
            return JSONArray(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = NETWORK_TIMEOUT_MS
            readTimeout = NETWORK_TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }

    private fun isHttps(value: String): Boolean {
        val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
    }

    private companion object {
        const val AUDIUS_API = "https://api.audius.co/v1"
        const val NETWORK_TIMEOUT_MS = 12_000
        const val USER_AGENT = "Bloobbyfy-Android/0.21.0"
        const val MAX_JSON_RESPONSE_BYTES = 2 * 1024 * 1024
        val RADIO_HOSTS = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info"
        )
    }
}
