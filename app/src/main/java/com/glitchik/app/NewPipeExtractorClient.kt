package com.glitchik.app

import android.net.Uri
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * NewPipe Extractor adapter for public catalogue metadata and provider-returned audio streams.
 *
 * This is a third-party extractor, not an authorization client. Spotify remains on its
 * official OAuth/Web API + Spotify Connect path. Provider stream URLs are short-lived and are
 * never persisted. Saving a service stream as a file is intentionally not inferred from
 * streamability; only sources that explicitly expose a download permission may be saved.
 */
data class ExtractedAudioStream(
    val url: String,
    val mimeType: String,
    val format: String,
    val bitrate: Int,
    val deliveryMethod: String
)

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
            source = CatalogSource.YOUTUBE,
            service = ServiceList.YouTube,
            contentFilter = listOf("music_songs"),
            kind = CatalogItemKind.TRACK,
            attribution = "YouTube Music · поиск NewPipe Extractor"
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

    suspend fun searchSoundCloud(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.SOUNDCLOUD,
            service = ServiceList.SoundCloud,
            contentFilter = emptyList(),
            kind = CatalogItemKind.TRACK,
            attribution = "SoundCloud · поиск NewPipe Extractor"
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
                    playable = true,
                    attribution = attribution
                )
            }
            .distinctBy { it.permalinkUrl }
            .take(30)
            .toList()
    }

    suspend fun resolveAudioStreams(permalinkUrl: String): List<ExtractedAudioStream> =
        withContext(Dispatchers.IO) {
            initialize()
            val uri = Uri.parse(permalinkUrl)
            val host = uri.host?.lowercase().orEmpty()
            require(uri.scheme == "https" && isSupportedHost(host)) {
                "Поддерживаются только HTTPS-ссылки YouTube, YouTube Music и SoundCloud."
            }

            val service = NewPipe.getServiceByUrl(permalinkUrl)
            val extractor = service.getStreamExtractor(permalinkUrl)
            extractor.fetchPage()

            val streams = extractor.audioStreams
                .asSequence()
                .filter { it.isUrl }
                .mapNotNull { stream ->
                    val streamUri = Uri.parse(stream.content)
                    if (streamUri.scheme != "https" || streamUri.host.isNullOrBlank()) {
                        return@mapNotNull null
                    }
                    val format = stream.format
                    val mimeType = if (stream.deliveryMethod == DeliveryMethod.HLS) {
                        MimeTypes.APPLICATION_M3U8
                    } else {
                        format?.mimeType ?: "audio/*"
                    }
                    ExtractedAudioStream(
                        url = stream.content,
                        mimeType = mimeType,
                        format = format?.suffix ?: "unknown",
                        bitrate = stream.averageBitrate,
                        deliveryMethod = stream.deliveryMethod.name
                    )
                }
                .distinctBy { it.url }
                .sortedWith(
                    compareByDescending<ExtractedAudioStream> {
                        it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP.name
                    }.thenByDescending { it.bitrate }
                )
                .toList()

            if (streams.isNotEmpty()) {
                streams
            } else {
                val dashUrl = extractor.dashMpdUrl
                if (dashUrl.startsWith("https://")) {
                    listOf(
                        ExtractedAudioStream(
                            url = dashUrl,
                            mimeType = "application/dash+xml",
                            format = "DASH",
                            bitrate = 0,
                            deliveryMethod = DeliveryMethod.DASH.name
                        )
                    )
                } else {
                    emptyList()
                }
            }
        }

    private fun isSupportedHost(host: String): Boolean =
        host == "youtube.com" ||
            host.endsWith(".youtube.com") ||
            host == "youtu.be" ||
            host == "soundcloud.com" ||
            host.endsWith(".soundcloud.com")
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
