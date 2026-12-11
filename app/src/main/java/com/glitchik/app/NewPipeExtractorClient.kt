package com.glitchik.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.services.peertube.PeertubeInstance
import org.schabi.newpipe.extractor.services.peertube.PeertubeService
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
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
 * Only PeerTube, Bandcamp and media.ccc.de use NewPipe to resolve audio streams.
 * YouTube is metadata-only in this adapter; SoundCloud uses its official gateway.
 */
internal fun isNewPipeAudioExtractionAllowed(source: CatalogSource): Boolean =
    source == CatalogSource.PEERTUBE ||
        source == CatalogSource.BANDCAMP ||
        source == CatalogSource.MEDIA_CCC

/**
 * NewPipe integration for public catalogue search and permitted public audio
 * streams from PeerTube, Bandcamp and media.ccc.de. YouTube remains metadata
 * only, while SoundCloud uses its separate official-API gateway.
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

    /**
     * Search the public PeerTube federation through its Sepia index. Results
     * remain metadata until the user explicitly selects a result.
     */
    suspend fun searchPeerTube(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.PEERTUBE,
            service = ServiceList.PeerTube,
            contentFilter = listOf("sepia_videos"),
            kind = CatalogItemKind.TRACK,
            attribution = "PeerTube · публичный федеративный каталог"
        )

    suspend fun searchBandcamp(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.BANDCAMP,
            service = ServiceList.Bandcamp,
            contentFilter = emptyList(),
            kind = CatalogItemKind.TRACK,
            attribution = "Bandcamp · публичные результаты NewPipe Extractor"
        )

    suspend fun searchMediaCcc(query: String): List<OnlineCatalogItem> =
        search(
            query = query,
            source = CatalogSource.MEDIA_CCC,
            service = ServiceList.MediaCCC,
            contentFilter = emptyList(),
            kind = CatalogItemKind.TRACK,
            attribution = "media.ccc.de · публичный каталог лекций и аудио"
        )

    /**
     * Extracts a public audio stream only for non-YouTube open-source
     * providers. YouTube and SoundCloud deliberately stay on their separate
     * official playback integrations.
     */
    suspend fun extractOpenSourceAudio(
        rawUrl: String,
        source: CatalogSource
    ): ExtractedAudioStream = withContext(Dispatchers.IO) {
        require(isNewPipeAudioExtractionAllowed(source)) {
            "Этот источник не поддерживает NewPipe audio extraction."
        }
        val uri = java.net.URI(rawUrl)
        require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() &&
            uri.userInfo == null) {
            "Для извлечения аудио нужна безопасная HTTPS-ссылка."
        }

        val service = when (source) {
            CatalogSource.PEERTUBE -> PeertubeService(
                ServiceList.PeerTube.serviceId,
                PeertubeInstance("${uri.scheme}://${uri.rawAuthority}")
            )
            CatalogSource.BANDCAMP,
            CatalogSource.MEDIA_CCC -> NewPipe.getServiceByUrl(rawUrl).also { detected ->
                val expectedName = if (source == CatalogSource.BANDCAMP) "Bandcamp" else "media.ccc.de"
                require(detected.serviceInfo.name.equals(expectedName, ignoreCase = true)) {
                    "Ссылка не принадлежит выбранному источнику."
                }
            }
            else -> error("Unsupported extractor source.")
        }

        val info = StreamInfo.getInfo(service, rawUrl)
        val stream = info.audioStreams
            .asSequence()
            .filter { it.isUrl && it.content.startsWith("https://", ignoreCase = true) }
            .filter { it.deliveryMethod != DeliveryMethod.TORRENT }
            .sortedBy { it.deliveryMethod != DeliveryMethod.PROGRESSIVE_HTTP }
            .firstOrNull()
            ?: throw IllegalStateException("Источник не предоставил доступный аудиопоток.")

        val format = stream.format
        ExtractedAudioStream(
            url = stream.content,
            mimeType = format?.mimeType ?: "audio/*",
            fileExtension = format?.suffix?.lowercase()?.takeIf { it.matches(Regex("[a-z0-9]{2,8}")) },
            isDirectDownload = stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
        )
    }

    /**
     * PeerTube downloads are offered only when the creator enabled downloads
     * and the instance metadata explicitly declares one of PeerTube's standard
     * Creative Commons / public-domain licences. The returned URL is the
     * provider's audio-only stream, not a page URL or a reconstructed endpoint.
     */
    suspend fun resolvePermittedPeerTubeAudioDownload(rawUrl: String): ExtractedAudioStream =
        withContext(Dispatchers.IO) {
            val uri = java.net.URI(rawUrl)
            require(uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() && uri.userInfo == null) {
                "Для PeerTube нужна безопасная HTTPS-ссылка."
            }

            val videoId = extractPeerTubeVideoId(uri.path)
            val detailsUrl = "${uri.scheme}://${uri.rawAuthority}/api/v1/videos/$videoId"
            val details = fetchProviderJson(detailsUrl)
            val downloadEnabled = details.optBoolean("downloadEnabled", false)
            val licenceId = details.optJSONObject("licence")?.optInt("id", -1) ?: -1
            require(peerTubeDownloadAllowed(downloadEnabled, licenceId)) {
                "PeerTube не разрешил скачивание этого видео или не указал поддерживаемую свободную лицензию."
            }

            val stream = extractOpenSourceAudio(rawUrl, CatalogSource.PEERTUBE)
            require(stream.isDirectDownload && stream.fileExtension in PEERTUBE_AUDIO_EXTENSIONS) {
                "PeerTube не предоставил прямой аудиофайл для скачивания. Потоковый HLS/DASH URL не скачивается как обычный файл."
            }
            stream
        }

    private fun extractPeerTubeVideoId(path: String): String {
        val segments = path.split('/').filter(String::isNotBlank)
        val markerIndex = segments.indexOfLast { it == "watch" || it == "w" || it == "embed" }
        val candidate = if (markerIndex >= 0) segments.getOrNull(markerIndex + 1) else segments.lastOrNull()
        require(!candidate.isNullOrBlank() && candidate.matches(Regex("[A-Za-z0-9_-]{8,64}"))) {
            "Не удалось распознать ID видео PeerTube."
        }
        return candidate
    }

    private fun fetchProviderJson(rawUrl: String): org.json.JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Glitchik-Android/0.27")
        }
        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.use { ExtractorResponseReader.readUtf8Limited(it, MAX_PROVIDER_METADATA_BYTES) }
                .orEmpty()
            require(status in 200..299) {
                "PeerTube API вернул HTTP $status."
            }
            return org.json.JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private const val MAX_PROVIDER_METADATA_BYTES = 2 * 1024 * 1024
    private val PEERTUBE_AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "webm")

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
                val creator = item.uploaderName?.takeIf(String::isNotBlank) ?: source.label
                OnlineCatalogItem(
                    source = source,
                    kind = kind,
                    id = url,
                    title = title,
                    creator = creator,
                    artworkUrl = thumbnail,
                    durationMs = item.duration.takeIf { it > 0L }?.times(1_000L),
                    permalinkUrl = url,
                    playable = source in setOf(
                        CatalogSource.PEERTUBE,
                        CatalogSource.BANDCAMP,
                        CatalogSource.MEDIA_CCC
                    ),
                    attribution = attribution + " · аудио запрашивается у источника только после выбора результата"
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
