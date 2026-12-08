package com.glitchik.app.lyrics

import java.util.Locale

data class LrcLine(val timeMs: Long, val text: String)

data class LrcDocument(
    val title: String?,
    val artist: String?,
    val album: String?,
    val lines: List<LrcLine>
) {
    /** Returns the latest line whose timestamp is not later than positionMs. */
    fun lineIndexAt(positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val middle = (low + high) ushr 1
            if (lines[middle].timeMs <= positionMs) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    fun lineAt(positionMs: Long): LrcLine? = lines.getOrNull(lineIndexAt(positionMs))
}

/** Parses standard LRC metadata, offsets, centisecond timestamps and repeated timestamps. */
object LrcParser {
    private val timestamp = Regex("""\[(\d{1,4}):(\d{2})(?:\.(\d{1,3}))?]""")
    private val metadata = Regex("""^\[([a-zA-Z]+):(.*)]$""")
    private val offset = Regex("""^\[offset:([+-]?\d+)]$""", RegexOption.IGNORE_CASE)

    fun parse(source: String): LrcDocument {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var offsetMs = 0L
        val parsedLines = ArrayList<LrcLine>()

        source.removePrefix("\uFEFF").lineSequence().forEach lineLoop@{ rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@lineLoop

            offset.matchEntire(line)?.let { match ->
                offsetMs = match.groupValues[1].toLongOrNull() ?: 0L
                return@lineLoop
            }

            val meta = metadata.matchEntire(line)
            if (meta != null && !timestamp.containsMatchIn(line)) {
                val value = meta.groupValues[2].trim().takeIf(String::isNotEmpty)
                when (meta.groupValues[1].lowercase(Locale.ROOT)) {
                    "ti" -> title = value
                    "ar" -> artist = value
                    "al" -> album = value
                }
                return@lineLoop
            }

            val stamps = timestamp.findAll(line).toList()
            if (stamps.isEmpty()) return@lineLoop
            val lyricText = line.replace(timestamp, "").trim()

            stamps.forEach stampLoop@{ stamp ->
                val minutes = stamp.groupValues[1].toLongOrNull() ?: return@stampLoop
                val seconds = stamp.groupValues[2].toLongOrNull() ?: return@stampLoop
                if (seconds !in 0L..59L) return@stampLoop

                val fractionText = stamp.groupValues[3]
                val fractionMs = when (fractionText.length) {
                    0 -> 0L
                    1 -> fractionText.toLong() * 100L
                    2 -> fractionText.toLong() * 10L
                    else -> fractionText.take(3).toLong()
                }
                val unshifted = minutes * 60_000L + seconds * 1_000L + fractionMs
                val adjusted = runCatching { Math.addExact(unshifted, offsetMs) }
                    .getOrNull()
                    ?.coerceAtLeast(0L)
                    ?: return@stampLoop
                parsedLines += LrcLine(adjusted, lyricText)
            }
        }

        return LrcDocument(
            title = title,
            artist = artist,
            album = album,
            lines = parsedLines.sortedBy(LrcLine::timeMs)
        )
    }
}
