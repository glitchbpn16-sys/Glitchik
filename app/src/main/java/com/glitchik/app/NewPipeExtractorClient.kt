package com.glitchik.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Metadata-only fallback for public YouTube search when the user has not
 * configured the official YouTube Data API key.
 *
 * This adapter is not used for authentication, playback or downloads.
 */
object NewPipeExtractorClient {
    private val initialized = AtomicBoolean(false)

    fun initialize() {
        if (initialized.compareAndSet(false, true)) {
            NewPipe.init(AndroidExtractorDownloader())
        }
    }

    suspend fun searchYoutubeMusic(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.YOUTUBE_MUSIC,
            service = ServiceList.YouTube,
            contentFilter = listOf("music_songs"),
            kind = CatalogItemKind.TRACK,
            attribution = "YouTube Music · результаты поиска метаданных"
        )

    suspend fun searchYoutubeVideos(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.YOUTUBE,
            service = ServiceList.YouTube,
            contentFilter = listOf("videos"),
            kind = CatalogItemKind.VIDEO,
            attribution = "YouTube · поиск NewPipe Extractor"
        )

    private suspend fun search(
        query: String,
        source: CatalogSource,
        service: org.schabi.newpipe.extractor.StreamingService,
        contentFilter: List<String>,
        kind: CatalogItemKind,
        attribution: String
    ): List<OnlineCatalogItem> = withContext(Dispatchers.IO) {
        initialize()
        require(query.isNotBlank()) { "Введи название композиции или исполнителя." }

        val extractor = service.getSearchExtractor(query.trim(), contentFilter, "")
        extractor.fetchPage()
        extractor.initialPage.items
            .asSequence()
            .filterIsInstance<StreamInfoItem>()
            .filter { it.infoType == InfoItem.InfoType.STREAM }
            .mapNotNull { item ->
                val url = item.url?.takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                val title = item.name?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val thumbnail = item.thumbnails.lastOrNull()?.url
                val creator = item.uploaderName?.takeIf(String::isNotBlank)
                    ?: if (source == CatalogSource.SOUNDCLOUD) "SoundCloud creator" else "YouTube"
                OnlineCatalogItem(
                    source = source,
                    kind = kind,
                    id = url,
                    title = title,
                    creator = creator,
                    artworkUrl = thumbnail,
                    durationMs = item.duration.takeIf { it > 0L }?.times(1_000L),
                    permalinkUrl = url,
                    playable = false,
                    attribution = attribution + " · метаданные без извлечения аудио"
                )
            }
            .distinctBy { it.permalinkUrl }
            .take(30)
            .toList()
    }


}

/**
 * Small HttpURLConnection-backed Downloader. It forwards the headers required by
 * the extractor and keeps redirects, timeouts and response bodies within one request.
 */
private class AndroidExtractorDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            connectTimeout = 15_000
            readTimeout = 25_000
            instanceFollowRedirects = true
            useCaches = false
        }

        try {
            request.headers().forEach { (name, values) ->
                values.forEach { value -> connection.addRequestProperty(name, value) }
            }
            if (request.headers().keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                connection.setRequestProperty("User-Agent", "Glitchik-Android/0.21 NewPipeExtractor")
            }

            val payload = request.dataToSend()
            if (payload != null && request.httpMethod() !in setOf("GET", "HEAD")) {
                connection.doOutput = true
                connection.outputStream.use { it.write(payload) }
            }

            val status = connection.responseCode
            val responseStream = if (status in 200..399) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val body = if (request.httpMethod() == "HEAD") {
                ""
            } else {
                responseStream?.use { ExtractorResponseReader.readUtf8Limited(it) }.orEmpty()
            }

            val headers = linkedMapOf<String, List<String>>()
            connection.headerFields.forEach { (name, values) ->
                if (!name.isNullOrBlank() && values != null) headers[name] = values
            }

            return Response(
                status,
                connection.responseMessage ?: "",
                headers,
                body,
                connection.url.toString()
            )
        } finally {
            connection.disconnect()
        }
    }
}


/**
 * Reads extractor responses with a hard byte ceiling.
 *
 * Extractor pages are remote input; never materialize an unbounded response in memory.
 * The reader probes at most one byte beyond the limit before aborting.
 */
internal object ExtractorResponseReader {
    const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024

    fun readUtf8Limited(input: InputStream, maxBytes: Int = MAX_RESPONSE_BYTES): String {
        require(maxBytes >= 0) { "Response byte limit cannot be negative." }
        val output = ByteArrayOutputStream(minOf(maxBytes, 8_192))
        val buffer = ByteArray(8_192)
        var total = 0

        while (true) {
            val readSize = minOf(buffer.size, maxBytes - total + 1)
            val count = input.read(buffer, 0, readSize)
            if (count < 0) break
            if (count == 0) continue

            total += count
            check(total <= maxBytes) {
                "Extractor response exceeds the " + maxBytes + "-byte limit."
            }
            output.write(buffer, 0, count)
        }

        return String(output.toByteArray(), Charsets.UTF_8)
    }
}
