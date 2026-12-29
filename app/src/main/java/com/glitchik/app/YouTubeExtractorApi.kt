package com.glitchik.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.net.HttpURLConnection
import java.net.URL

private object HttpDownloader : Downloader() {
    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    override fun execute(request: Request): Response {
        val connection = URL(request.url()).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = request.httpMethod()
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            request.headers().forEach { (name, values) ->
                values.forEachIndexed { i, value ->
                    if (i == 0) connection.setRequestProperty(name, value)
                    else connection.addRequestProperty(name, value)
                }
            }
            request.dataToSend()?.let { data ->
                connection.doOutput = true
                connection.outputStream.use { it.write(data) }
            }
            val code = connection.responseCode
            if (code == 429) throw ReCaptchaException("YouTube просит капчу", request.url())
            val stream = if (code < 400) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val headers = connection.headerFields.entries
                .mapNotNull { (key, value) -> key?.let { it to value } }
                .toMap()
            return Response(code, connection.responseMessage.orEmpty(), headers, body, connection.url.toString())
        } finally {
            connection.disconnect()
        }
    }
}

class YouTubeExtractorApi {
    init {
        if (NewPipe.getDownloader() == null) NewPipe.init(HttpDownloader)
    }

    suspend fun searchVideos(query: String): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        val extractor = ServiceList.YouTube.getSearchExtractor(query, listOf("videos"), "")
        extractor.fetchPage()
        extractor.initialPage.items.filterIsInstance<StreamInfoItem>().take(20).map { item ->
            OnlineCatalogItem(
                source = CatalogSource.YOUTUBE,
                kind = CatalogItemKind.VIDEO,
                id = item.url,
                title = item.name,
                creator = item.uploaderName ?: "YouTube",
                artworkUrl = item.thumbnails.lastOrNull()?.url,
                durationMs = item.duration.takeIf { it > 0 }?.times(1000),
                permalinkUrl = item.url,
                playable = true,
                attribution = "YouTube"
            )
        }
    }

    suspend fun searchSoundCloud(query: String): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        val extractor = ServiceList.SoundCloud.getSearchExtractor(query, listOf("tracks"), "")
        extractor.fetchPage()
        extractor.initialPage.items.filterIsInstance<StreamInfoItem>().take(20).map { item ->
            OnlineCatalogItem(
                source = CatalogSource.SOUNDCLOUD,
                kind = CatalogItemKind.VIDEO,
                id = item.url,
                title = item.name,
                creator = item.uploaderName ?: "SoundCloud",
                artworkUrl = item.thumbnails.lastOrNull()?.url,
                durationMs = item.duration.takeIf { it > 0 }?.times(1000),
                permalinkUrl = item.url,
                playable = true,
                attribution = "SoundCloud"
            )
        }
    }

    suspend fun resolveSoundCloud(trackUrl: String): Pair<String, String?> = withContext(Dispatchers.IO) {
        val streams = StreamInfo.getInfo(ServiceList.SoundCloud, trackUrl).audioStreams.filter { it.isUrl }
        val best = streams.firstOrNull { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            ?: streams.firstOrNull { it.deliveryMethod == DeliveryMethod.HLS }
            ?: error("У этого трека нет доступного потока")
        val mime = if (best.deliveryMethod == DeliveryMethod.HLS) "application/x-mpegURL" else best.format?.mimeType
        best.content to mime
    }

    /** Запасной путь: свой сервер cobalt. */
    suspend fun resolveWithCobalt(instance: String, videoUrl: String): Pair<String, String?> = withContext(Dispatchers.IO) {
        val connection = URL(instance).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "application/json")
            val body = org.json.JSONObject().put("url", videoUrl).put("downloadMode", "audio")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            check(connection.responseCode in 200..299) { "cobalt ответил HTTP ${connection.responseCode}" }
            val json = org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            check(json.optString("status") in setOf("tunnel", "redirect")) { "cobalt не вернул поток" }
            json.getString("url") to null
        } finally {
            connection.disconnect()
        }
    }

    /** Возвращает прямой адрес аудиопотока и его MIME-тип. */
    suspend fun resolveAudio(videoUrl: String): Pair<String, String?> = withContext(Dispatchers.IO) {
        val best = StreamInfo.getInfo(ServiceList.YouTube, videoUrl).audioStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { it.averageBitrate }
            ?: error("У этого видео нет доступного аудиопотока")
        best.content to best.format?.mimeType
    }
}


