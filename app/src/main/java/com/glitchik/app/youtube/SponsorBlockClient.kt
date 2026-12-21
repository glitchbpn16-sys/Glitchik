package com.glitchik.app.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * SponsorBlock integration for the YouTube client.
 *
 * SponsorBlock is a community crowd-sourced segment database and has nothing
 * to do with YouTube's own advertising system — the two are never mixed.
 * Segments are fetched from the public API and applied by the official embed
 * player page (skip + timeline markers) without touching any media stream.
 */
object SponsorBlockClient {

    /** Categories known to SponsorBlock (wire names). */
    val ALL_CATEGORIES = listOf(
        "sponsor" to "Спонсор",
        "intro" to "Интро",
        "outro" to "Аутро",
        "selfpromo" to "Самореклама",
        "interaction" to "Призыв к действию",
        "music_offtopic" to "Немузыкальная часть",
        "preview" to "Превью",
        "filler" to "Заполнитель",
        "chapter" to "Главы",
        "non_music_section" to "Не-музыкальная секция"
    )

    data class Segment(
        val category: String,
        val startSec: Double,
        val endSec: Double,
        val uuid: String
    ) {
        fun contains(positionSec: Double): Boolean =
            positionSec >= startSec && positionSec < endSec
    }

    /**
     * Fetch segments for a video. Returns an empty list when the API has no
     * data for the video (404) — never an error, never fabricated segments.
     * Network/parse failures are reported as failure so the UI can show them.
     */
    suspend fun fetchSegments(
        videoId: String,
        categories: Set<String>,
        enabled: Boolean = true
    ): Result<List<Segment>> = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext Result.success(emptyList())
        if (videoId.isBlank() || !videoId.all { it.isLetterOrDigit() || it == '-' || it == '_' }) {
            return@withContext Result.failure(IllegalArgumentException("Некорректный video id"))
        }
        if (categories.isEmpty()) return@withContext Result.success(emptyList())
        val catJson = JSONArray(categories.toList()).toString()
        val url = "https://sponsor.ajay.app/api/skipSegments?videoID=" +
            java.net.URLEncoder.encode(videoId, "UTF-8") +
            "&categories=" + java.net.URLEncoder.encode(catJson, "UTF-8")
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("User-Agent", "Glitchik-Android/0.21 (SponsorBlock)")
            val code = connection.responseCode
            if (code == 404) {
                // No segments for this video: valid empty result.
                connection.disconnect()
                return@withContext Result.success(emptyList())
            }
            if (code != 200) {
                val err = connection.errorStream?.bufferedReader()?.readText().orEmpty()
                connection.disconnect()
                return@withContext Result.failure(Exception("SponsorBlock HTTP $code $err"))
            }
            val body = connection.inputStream.bufferedReader().readText()
            connection.disconnect()
            val array = JSONArray(body)
            val segments = buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val pair = o.optJSONArray("segment") ?: continue
                    if (pair.length() < 2) continue
                    val category = o.optString("category", "sponsor")
                    if (category !in categories) continue
                    add(
                        Segment(
                            category = category,
                            startSec = pair.optDouble(0, 0.0),
                            endSec = pair.optDouble(1, 0.0),
                            uuid = o.optString("UUID", "")
                        )
                    )
                }
            }
            Result.success(segments.sortedBy { it.startSec })
        } catch (e: Exception) {
            Result.failure(Exception("SponsorBlock: ${e.message}"))
        }
    }

    /** Position to jump to when inside a skippable segment (auto-skip). */
    fun skipTarget(segments: List<Segment>, positionSec: Double): Double? =
        segments.firstOrNull { it.contains(positionSec) }?.endSec

    /** Segments visible on the timeline for the given categories. */
    fun timelineMarkers(segments: List<Segment>, categories: Set<String>): List<Segment> =
        segments.filter { it.category in categories }
}
