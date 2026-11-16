package com.glitchik.app.extractor

import java.text.Normalizer
import java.util.Locale

data class TrackMatchCandidate(
    val sourceId: String,
    val providerId: String,
    val title: String,
    val artist: String?,
    val durationMs: Long?
)

data class TrackMatch(
    val candidate: TrackMatchCandidate,
    val score: Float
)

/** Metadata-only matching. A match never grants stream or offline permissions. */
object TrackMapper {
    fun rank(
        title: String,
        artist: String?,
        durationMs: Long?,
        candidates: List<TrackMatchCandidate>
    ): List<TrackMatch> {
        if (title.isBlank()) return emptyList()
        return candidates.mapNotNull { candidate ->
            val titleScore = tokenSimilarity(title, candidate.title)
            if (titleScore < 0.45f) return@mapNotNull null
            val artistScore = if (artist.isNullOrBlank() || candidate.artist.isNullOrBlank()) {
                0.5f
            } else {
                tokenSimilarity(artist, candidate.artist)
            }
            val durationScore = durationSimilarity(durationMs, candidate.durationMs)
            val combined = (titleScore * 0.68f + artistScore * 0.24f +
                durationScore * 0.08f).coerceIn(0f, 1f)
            TrackMatch(candidate, combined)
        }.sortedByDescending { it.score }
    }

    fun bestMatch(
        title: String,
        artist: String?,
        durationMs: Long?,
        candidates: List<TrackMatchCandidate>,
        minimumScore: Float = 0.72f
    ): TrackMatch? {
        require(minimumScore in 0f..1f)
        return rank(title, artist, durationMs, candidates)
            .firstOrNull { it.score >= minimumScore }
    }

    private fun tokenSimilarity(left: String, right: String): Float {
        val a = normalize(left).split(' ').filter(String::isNotBlank).toSet()
        val b = normalize(right).split(' ').filter(String::isNotBlank).toSet()
        if (a.isEmpty() || b.isEmpty()) return 0f
        return a.intersect(b).size.toFloat() / a.union(b).size.toFloat()
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun durationSimilarity(first: Long?, second: Long?): Float {
        if (first == null || second == null || first <= 0L || second <= 0L) return 0.5f
        val difference = kotlin.math.abs(first - second).toDouble()
        val tolerance = maxOf(10_000.0, maxOf(first, second) * 0.08)
        return (1.0 - difference / tolerance).coerceIn(0.0, 1.0).toFloat()
    }
}
