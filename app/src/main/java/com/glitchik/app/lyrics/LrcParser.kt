package com.glitchik.app.lyrics

data class LyricLine(val timeMs: Long, val text: String)

/**
 * Parser for LRC synced lyrics.
 *
 * Handles multiple leading timestamps on one line ("[00:12.00][00:24.00]text"),
 * fraction separators '.' or ':', and ignores metadata tags ([ti:], [ar:],
 * [offset:]) because they carry no mm:ss timestamp.
 */
object LrcParser {
    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(text: String): List<LyricLine> {
        if (text.isBlank()) return emptyList()
        val lines = mutableListOf<LyricLine>()
        for (rawLine in text.lineSequence()) {
            val matches = timestampRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val lyricText = rawLine.substring(matches.last().range.last + 1).trim()
            if (lyricText.isEmpty()) continue
            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: continue
                val seconds = match.groupValues[2].toLongOrNull() ?: continue
                val fractionRaw = match.groupValues[3]
                val fractionMs = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> fractionRaw.toLongOrNull()?.times(100L) ?: 0L
                    2 -> fractionRaw.toLongOrNull()?.times(10L) ?: 0L
                    else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                }
                lines += LyricLine(minutes * 60_000L + seconds * 1_000L + fractionMs, lyricText)
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    fun plainLines(text: String): List<String> =
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()

    /** Index of the line active at [positionMs], or -1 before the first line. */
    fun indexAt(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var result = -1
        for ((index, line) in lines.withIndex()) {
            if (line.timeMs <= positionMs) result = index else break
        }
        return result
    }
}
