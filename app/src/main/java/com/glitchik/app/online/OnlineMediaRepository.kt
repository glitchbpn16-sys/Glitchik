package com.glitchik.app.online

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

enum class ArchiveMediaKind(val mediaType: String) {
    AUDIO("audio"),
    VIDEO("movies")
}

data class ArchiveMediaItem(
    val identifier: String,
    val title: String,
    val creator: String,
    val kind: ArchiveMediaKind,
    val licenseUrl: String
)

data class ArchiveMediaFile(
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val downloadUrl: String
)

data class ArchiveMediaDetails(
    val item: ArchiveMediaItem,
    val audioFile: ArchiveMediaFile?,
    val videoFile: ArchiveMediaFile?
)

/**
 * Read-only Internet Archive catalogue client.
 *
 * Search results are admitted only when an item advertises a recognised
 * Creative Commons or Public Domain licence. A licence field is a discovery
 * filter, not a legal guarantee: the item's rights page remains authoritative.
 */
object ArchiveMediaRepository {
    private const val MAX_FILE_BYTES = 2_000_000_000L
    private val audioExtensions = setOf("mp3", "ogg", "oga", "flac", "wav", "m4a", "opus")
    private val videoExtensions = setOf("mp4", "m4v", "webm")

    suspend fun search(query: String, kind: ArchiveMediaKind): List<ArchiveMediaItem> =
        withContext(Dispatchers.IO) {
            val terms = query.trim()
                .take(80)
                .split(Regex("\\s+"))
                .map { it.filter(Char::isLetterOrDigit) }
                .filter(String::isNotBlank)
                .take(6)

            val lucene = buildString {
                append("mediatype:")
                append(kind.mediaType)
                append(" AND licenseurl:http*")
                terms.forEach { term ->
                    append(" AND title:")
                    append(term)
                }
            }
            val parameters = buildList {
                add("q=" + encode(lucene))
                listOf("identifier", "title", "creator", "licenseurl")
                    .forEach { add("fl[]=" + encode(it)) }
                add("rows=30")
                add("page=1")
                add("output=json")
            }.joinToString("&")

            val response = requestJson("https://archive.org/advancedsearch.php?$parameters")
            val docs = response.optJSONObject("response")?.optJSONArray("docs") ?: JSONArray()
            buildList {
                for (index in 0 until docs.length()) {
                    val doc = docs.optJSONObject(index) ?: continue
                    val identifier = doc.optString("identifier").trim()
                    val title = doc.optString("title").trim()
                    val license = valueAsText(doc.opt("licenseurl"))
                    if (identifier.isBlank() || title.isBlank() || !isSupportedLicense(license)) continue
                    add(
                        ArchiveMediaItem(
                            identifier = identifier,
                            title = title,
                            creator = valueAsText(doc.opt("creator")).ifBlank { "Автор не указан" },
                            kind = kind,
                            licenseUrl = license
                        )
                    )
                }
            }
        }

    suspend fun details(item: ArchiveMediaItem): ArchiveMediaDetails = withContext(Dispatchers.IO) {
        require(item.identifier.matches(Regex("[A-Za-z0-9._-]{1,160}"))) {
            "Некорректный идентификатор архива"
        }
        val response = requestJson("https://archive.org/metadata/${item.identifier}")
        val metadata = response.optJSONObject("metadata")
            ?: throw IOException("Архив не вернул метаданные элемента")
        val license = valueAsText(metadata.opt("licenseurl")).ifBlank { item.licenseUrl }
        if (!isSupportedLicense(license)) {
            throw IOException("Для элемента не удалось подтвердить поддерживаемую открытую лицензию")
        }

        val files = response.optJSONArray("files") ?: JSONArray()
        val audioFiles = mutableListOf<ArchiveMediaFile>()
        val videoFiles = mutableListOf<ArchiveMediaFile>()
        for (index in 0 until files.length()) {
            val file = files.optJSONObject(index) ?: continue
            if (file.optString("private") == "true" || file.optString("source") == "metadata") continue
            val name = file.optString("name").trim()
            if (name.isBlank() || name.startsWith("__")) continue
            val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val size = file.optString("size").toLongOrNull() ?: 0L
            if (size !in 1L..MAX_FILE_BYTES) continue

            val entry = ArchiveMediaFile(
                name = name,
                sizeBytes = size,
                mimeType = mimeType(extension),
                downloadUrl = fileUrl(item.identifier, name)
            )
            when (extension) {
                in audioExtensions -> audioFiles += entry
                in videoExtensions -> videoFiles += entry
            }
        }

        ArchiveMediaDetails(
            item = item.copy(
                title = valueAsText(metadata.opt("title")).ifBlank { item.title },
                creator = valueAsText(metadata.opt("creator")).ifBlank { item.creator },
                licenseUrl = license
            ),
            audioFile = audioFiles.maxByOrNull { qualityScore(it) },
            videoFile = videoFiles.maxByOrNull { qualityScore(it) }
        )
    }

    fun isSupportedLicense(raw: String): Boolean {
        val value = raw.trim().lowercase(Locale.ROOT)
        val cc = Regex(
            """https?://creativecommons\.org/licenses/(by|by-sa|by-nc|by-nc-sa|by-nd|by-nc-nd)/[0-9]+(\.[0-9]+)?/?"""
        )
        return cc.matches(value) ||
            value.startsWith("https://creativecommons.org/publicdomain/zero/1.0") ||
            value.startsWith("https://creativecommons.org/publicdomain/mark/1.0")
    }

    fun isTrustedDownload(uri: Uri): Boolean {
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return uri.scheme == "https" &&
            (host == "archive.org" || host.endsWith(".archive.org")) &&
            uri.path.orEmpty().startsWith("/download/")
    }

    fun licenseLabel(raw: String): String {
        val value = raw.lowercase(Locale.ROOT)
        if (value.contains("/publicdomain/")) return "Public Domain / CC0"
        val code = Regex("/licenses/([^/]+)/").find(value)?.groupValues?.getOrNull(1)
            ?.uppercase(Locale.ROOT)?.replace('-', ' ') ?: "Creative Commons"
        val version = Regex("/licenses/[^/]+/([0-9.]+)").find(value)?.groupValues?.getOrNull(1).orEmpty()
        return if (version.isBlank()) code else "$code $version"
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> String.format(Locale.ROOT, "%.1f GB", bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> String.format(Locale.ROOT, "%.0f MB", bytes / 1_000_000.0)
        bytes >= 1_000L -> String.format(Locale.ROOT, "%.0f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }

    private fun qualityScore(file: ArchiveMediaFile): Long {
        val extension = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val preference = when (extension) {
            "flac", "mp4" -> 4L
            "mp3", "webm" -> 3L
            "ogg", "m4a", "m4v" -> 2L
            else -> 1L
        }
        return preference * 10_000_000_000L + file.sizeBytes.coerceAtMost(9_999_999_999L)
    }

    private fun fileUrl(identifier: String, name: String): String {
        val safeName = name.split('/').joinToString("/") { Uri.encode(it) }
        return "https://archive.org/download/${Uri.encode(identifier)}/$safeName"
    }

    private fun mimeType(extension: String): String = when (extension) {
        "mp3" -> "audio/mpeg"
        "ogg", "oga", "opus" -> "audio/ogg"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        else -> "application/octet-stream"
    }

    private fun valueAsText(value: Any?): String = when (value) {
        null -> ""
        is JSONArray -> (0 until value.length())
            .map { value.optString(it) }
            .filter(String::isNotBlank)
            .joinToString(", ")
        else -> value.toString().trim()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun requestJson(rawUrl: String): JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Glitchik/0.9 (open-media client)")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Сервис вернул HTTP $status")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }
}

data class SponsorBlockSegment(
    val startSeconds: Double,
    val endSeconds: Double,
    val category: String,
    val votes: Int,
    val description: String
)

/** Read-only SponsorBlock companion. It never submits segments or votes. */
object SponsorBlockRepository {
    private val idPatterns = listOf(
        Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
        Regex("""/shorts/([A-Za-z0-9_-]{11})"""),
        Regex("""/embed/([A-Za-z0-9_-]{11})""")
    )

    fun extractVideoId(input: String): String? {
        val value = input.trim()
        if (value.matches(Regex("[A-Za-z0-9_-]{11}"))) return value
        return idPatterns.firstNotNullOfOrNull { it.find(value)?.groupValues?.getOrNull(1) }
    }

    suspend fun segmentsFor(input: String): List<SponsorBlockSegment> = withContext(Dispatchers.IO) {
        val videoId = extractVideoId(input)
            ?: throw IOException("Вставь корректную ссылку или ID YouTube-видео")
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(videoId.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val query = listOf("sponsor", "intro", "outro", "selfpromo", "interaction")
            .joinToString("&") { "category=${URLEncoder.encode(it, "UTF-8")}" }
        val endpoint = "https://sponsor.ajay.app/api/skipSegments/${hash.take(4)}?$query&service=YouTube"
        val response = requestArray(endpoint)
        val video = (0 until response.length())
            .mapNotNull { response.optJSONObject(it) }
            .firstOrNull { it.optString("videoID") == videoId }
            ?: return@withContext emptyList()
        val segments = video.optJSONArray("segments") ?: JSONArray()
        buildList {
            for (index in 0 until segments.length()) {
                val entry = segments.optJSONObject(index) ?: continue
                val range = entry.optJSONArray("segment") ?: continue
                if (range.length() < 2) continue
                val start = range.optDouble(0, -1.0)
                val end = range.optDouble(1, -1.0)
                if (start < 0.0 || end <= start) continue
                add(
                    SponsorBlockSegment(
                        startSeconds = start,
                        endSeconds = end,
                        category = entry.optString("category", "sponsor"),
                        votes = entry.optInt("votes", 0),
                        description = entry.optString("description", "")
                    )
                )
            }
        }.sortedBy { it.startSeconds }
    }

    private fun requestArray(rawUrl: String): JSONArray {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Glitchik/0.9 (read-only SponsorBlock companion)")
        }
        try {
            if (connection.responseCode == 404) return JSONArray()
            if (connection.responseCode !in 200..299) throw IOException("SponsorBlock вернул HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONArray(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }
}
