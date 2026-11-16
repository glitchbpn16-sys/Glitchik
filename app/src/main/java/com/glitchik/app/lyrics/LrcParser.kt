package com.glitchik.app.lyrics

import java.util.Locale

data class LrcLine(val timeMs: Long, val text: String)

data class LrcDocument(
    val title: String?,
    val artist: String?,
    val album: String?,
    val lines: List<LrcLine>
) {
    fun lineIndexAt(positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var answer = -1
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (lines[middle].timeMs <= positionMs) {
                answer = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return answer
    }

    fun lineAt(positionMs: Long): LrcLine? = lines.getOrNull(lineIndexAt(positionMs))
}

/** Standard LRC parser with metadata, signed offset and repeated timestamps. */
object LrcParser {
    private val timestamp = Regex("""\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?]""")
    private val metadata = Regex("""^\[([a-zA-Z]+):(.*)]$""")
    private val offset = Regex("""^\[offset:([+-]?\d+)]$""", RegexOption.IGNORE_CASE)

    fun parse(source: String): LrcDocument {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var offsetMs = 0L
        val result = ArrayList<LrcLine>()

        source.removePrefix("\uFEFF").lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach

            offset.matchEntire(line)?.let {
                offsetMs = it.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            val meta = metadata.matchEntire(line)
            if (meta != null && !timestamp.containsMatchIn(line)) {
                when (meta.groupValues[1].lowercase(Locale.ROOT)) {
                    "ti" -> title = meta.groupValues[2].trim().takeIf(String::isNotEmpty)
                    "ar" -> artist = meta.groupValues[2].trim().takeIf(String::isNotEmpty)
                    "al" -> album = meta.groupValues[2].trim().takeIf(String::isNotEmpty)
                }
                return@forEach
            }

            val stamps = timestamp.findAll(line).toList()
            if (stamps.isEmpty()) return@forEach
            val text = line.replace(timestamp, "").trim()
            for (stamp in stamps) {
                val minutes = stamp.groupValues[1].toLongOrNull() ?: continue
                val seconds = stamp.groupValues[2].toLongOrNull() ?: continue
                if (seconds !in 0L..59L) continue
                val fractionText = stamp.groupValues[3]
                val fraction = when (fractionText.length) {
                    0 -> 0L
                    1 -> fractionText.toLong() * 100L
                    2 -> fractionText.toLong() * 10L
                    else -> fractionText.take(3).toLong()
                }
                val time = (minutes * 60_000L + seconds * 1_000L + fraction + offsetMs)
                    .coerceAtLeast(0L)
                result += LrcLine(time, text)
            }
        }

        return LrcDocument(
            title = title,
            artist = artist,
            album = album,
            lines = result.sortedBy { it.timeMs }
        )
    }
}
