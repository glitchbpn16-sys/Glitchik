package com.glitchik.app.player

import org.json.JSONArray

data class SponsorBlockRange(
    val startMs: Long,
    val endMs: Long,
    val category: String
)

/** Applies community timecodes attached to a playable MediaItem. */
class SponsorBlockSkipController {
    private var ranges: List<SponsorBlockRange> = emptyList()
    private val handledStarts = HashSet<Long>()

    val hasSegments: Boolean
        get() = ranges.isNotEmpty()

    fun setSegments(newRanges: List<SponsorBlockRange>) {
        ranges = newRanges
            .filter { it.startMs >= 0L && it.endMs > it.startMs && it.category in SKIP_CATEGORIES }
            .sortedBy { it.startMs }
        handledStarts.clear()
    }

    fun setFromJson(json: String?) {
        if (json.isNullOrBlank()) {
            clear()
            return
        }
        val parsed = runCatching {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val segment = item.optJSONArray("segment") ?: continue
                    if (segment.length() < 2) continue
                    val start = (segment.optDouble(0, -1.0) * 1_000.0).toLong()
                    val end = (segment.optDouble(1, -1.0) * 1_000.0).toLong()
                    val category = item.optString("category").lowercase()
                    add(SponsorBlockRange(start, end, category))
                }
            }
        }.getOrDefault(emptyList())
        setSegments(parsed)
    }

    fun targetAt(positionMs: Long): Long? {
        if (positionMs < 0L) return null
        val active = ranges.firstOrNull {
            positionMs >= it.startMs && positionMs < it.endMs &&
                it.startMs !in handledStarts
        } ?: return null
        handledStarts += active.startMs
        return active.endMs
    }

    fun clear() {
        ranges = emptyList()
        handledStarts.clear()
    }

    companion object {
        const val EXTRA_SEGMENTS_JSON = "com.glitchik.extra.SPONSORBLOCK_SEGMENTS"
        private val SKIP_CATEGORIES = setOf(
            "sponsor", "selfpromo", "interaction", "intro", "outro", "preview", "filler"
        )
    }
}
