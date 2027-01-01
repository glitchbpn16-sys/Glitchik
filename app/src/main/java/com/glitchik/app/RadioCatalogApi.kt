package com.glitchik.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Публичные каталоги интернет-радио без API-ключей.
 *
 * TuneIn: открытый RadioTime OPML/JSON API (поиск станций и выдача потока).
 * SomaFM: публичный список каналов channels.json и прямые HTTPS-потоки.
 * Оба источника только воспроизводят публичные радиопотоки и не обходят
 * платный доступ, DRM или авторизацию.
 */
class TuneInRadioApi {

    suspend fun searchStations(query: String): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Введи название станции или жанр." }
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val json = radioGetJson(
            "https://opml.radiotime.com/Search.ashx?render=json&filter=Stations&query=$encoded"
        )
        val body = json.optJSONArray("body") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until body.length()) {
                val item = body.optJSONObject(index) ?: continue
                if (!item.optString("type").equals("audio", ignoreCase = true)) continue
                val id = item.optString("guide_id").takeIf { it.matches(ID_REGEX) } ?: continue
                val title = item.optString("text").takeIf(String::isNotBlank) ?: continue
                val description = item.optString("subtext").takeIf(String::isNotBlank) ?: "TuneIn Radio"
                val image = item.optString("image").takeIf(String::isNotBlank)?.let(::httpsImage)
                add(
                    OnlineCatalogItem(
                        source = CatalogSource.TUNEIN,
                        kind = CatalogItemKind.TRACK,
                        id = id,
                        title = title,
                        creator = description,
                        collection = "TuneIn",
                        artworkUrl = image,
                        permalinkUrl = "https://tunein.com/",
                        playable = true,
                        attribution = "TuneIn · публичное интернет-радио"
                    )
                )
            }
        }
    }

    suspend fun resolveStream(itemId: String): Pair<String, String?> = withContext(Dispatchers.IO) {
        require(itemId.matches(ID_REGEX)) { "Некорректный идентификатор станции TuneIn." }
        val json = radioGetJson("https://opml.radiotime.com/Tune.ashx?render=json&id=$itemId")
        val body = json.optJSONArray("body") ?: error("TuneIn не вернул поток станции.")
        val candidates = buildList {
            for (index in 0 until body.length()) {
                val item = body.optJSONObject(index) ?: continue
                if (!item.optString("element").equals("audio", ignoreCase = true)) continue
                val url = item.optString("url").takeIf(String::isNotBlank) ?: continue
                val mime = when (item.optString("media_type").lowercase(Locale.ROOT)) {
                    "mp3" -> "audio/mpeg"
                    "aac", "aacp" -> "audio/aac"
                    "ogg" -> "audio/ogg"
                    else -> if (url.contains(".m3u8", ignoreCase = true)) "application/x-mpegURL" else null
                }
                add(url to mime)
            }
        }
        val chosen = candidates.firstOrNull { it.first.startsWith("https://") }
            ?: candidates.firstOrNull { it.first.startsWith("http://") }
                ?.let { (raw, mime) -> raw.replaceFirst("http://", "https://") to mime }
            ?: error("TuneIn не вернул HTTPS-поток для этой станции.")
        chosen
    }

    private fun httpsImage(url: String): String =
        if (url.startsWith("http://")) url.replaceFirst("http://", "https://") else url

    private companion object {
        val ID_REGEX = Regex("^[A-Za-z0-9]{1,32}$")
    }
}

class SomaFmApi {

    suspend fun searchChannels(query: String): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Введи название канала или жанр." }
        val channels = fetchChannels()
        val tokens = query.lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return@withContext emptyList()
        channels.filter { channel ->
            val haystack = listOf(
                channel.id, channel.title, channel.description, channel.genre
            ).joinToString(" ").lowercase(Locale.ROOT)
            tokens.all(haystack::contains)
        }.take(20).map { channel ->
            OnlineCatalogItem(
                source = CatalogSource.SOMAFM,
                kind = CatalogItemKind.TRACK,
                id = channel.id,
                title = channel.title,
                creator = "SomaFM · ${channel.genre.ifBlank { "radio" }}",
                collection = "SomaFM",
                artworkUrl = channel.image,
                permalinkUrl = "https://somafm.com/${channel.id}/",
                playable = true,
                attribution = "SomaFM · бесплатное интернет-радио"
            )
        }
    }

    fun resolveStream(itemId: String): Pair<String, String?> {
        require(itemId.matches(CHANNEL_REGEX)) { "Некорректный идентификатор канала SomaFM." }
        return "https://ice1.somafm.com/$itemId-128-mp3" to "audio/mpeg"
    }

    private fun fetchChannels(): List<SomaChannel> {
        val root = radioGetJson("https://somafm.com/channels.json")
        val channels = root.optJSONArray("channels") ?: return emptyList()
        return buildList {
            for (index in 0 until channels.length()) {
                val item = channels.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.matches(CHANNEL_REGEX) } ?: continue
                val title = item.optString("title").takeIf(String::isNotBlank) ?: continue
                add(
                    SomaChannel(
                        id = id,
                        title = title,
                        description = item.optString("description"),
                        genre = item.optString("genre"),
                        image = item.optString("image").takeIf(String::isNotBlank)
                    )
                )
            }
        }
    }

    private data class SomaChannel(
        val id: String,
        val title: String,
        val description: String,
        val genre: String,
        val image: String?
    )

    private companion object {
        val CHANNEL_REGEX = Regex("^[a-z0-9]{1,32}$")
    }
}

private fun radioGetJson(rawUrl: String): JSONObject {
    val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "Glitchik-Android/0.22")
    }
    try {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            error("Источник вернул HTTP $status.")
        }
        return JSONObject(body)
    } finally {
        connection.disconnect()
    }
}
