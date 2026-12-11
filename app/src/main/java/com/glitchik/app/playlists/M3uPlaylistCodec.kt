package com.glitchik.app.playlists

/**
 * Small bounded M3U/M3U8 codec. It preserves absolute and relative locations;
 * resolving relative locations is the caller's responsibility because Android
 * SAF document URIs do not expose a normal filesystem parent path.
 */
data class M3uPlaylistEntry(
    val location: String,
    val displayName: String? = null,
    val durationSeconds: Int? = null
)

object M3uPlaylistCodec {
    const val MAX_INPUT_CHARS = 1_048_576
    const val MAX_ENTRIES = 10_000
    private const val MAX_LOCATION_CHARS = 4_096

    fun parse(input: String): List<M3uPlaylistEntry> {
        require(input.length <= MAX_INPUT_CHARS) { "M3U-файл слишком большой." }

        val result = ArrayList<M3uPlaylistEntry>()
        var pendingName: String? = null
        var pendingDuration: Int? = null

        input.lineSequence().forEach { rawLine ->
            val line = rawLine.trim().removeSuffix("\r")
            when {
                line.isEmpty() || line.equals("#EXTM3U", ignoreCase = true) -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val payload = line.substringAfter(':', "")
                    val comma = payload.indexOf(',')
                    val rawDuration = if (comma >= 0) payload.substring(0, comma) else payload
                    pendingDuration = rawDuration.toIntOrNull()?.takeIf { it >= 0 }
                    pendingName = if (comma >= 0) {
                        payload.substring(comma + 1).trim().takeIf(String::isNotEmpty)
                    } else null
                }
                line.startsWith("#") -> Unit
                else -> {
                    require(line.length <= MAX_LOCATION_CHARS) {
                        "Путь трека в M3U слишком длинный."
                    }
                    require(line.none(Char::isISOControl)) {
                        "M3U содержит управляющие символы в пути трека."
                    }
                    result += M3uPlaylistEntry(
                        location = line,
                        displayName = pendingName,
                        durationSeconds = pendingDuration
                    )
                    require(result.size <= MAX_ENTRIES) {
                        "В M3U слишком много записей."
                    }
                    pendingName = null
                    pendingDuration = null
                }
            }
        }
        return result
    }

    fun encode(entries: List<M3uPlaylistEntry>): String {
        require(entries.size <= MAX_ENTRIES) { "В плейлисте слишком много записей." }
        return buildString {
            append("#EXTM3U\n")
            entries.forEach { entry ->
                val location = entry.location.trim()
                require(location.isNotEmpty() && location.length <= MAX_LOCATION_CHARS) {
                    "M3U содержит пустой или слишком длинный путь."
                }
                require(location.none(Char::isISOControl)) {
                    "M3U содержит управляющие символы в пути."
                }
                val name = entry.displayName.orEmpty()
                    .replace('\r', ' ')
                    .replace('\n', ' ')
                    .trim()
                val duration = entry.durationSeconds?.takeIf { it >= 0 } ?: -1
                append("#EXTINF:")
                append(duration)
                append(',')
                append(name)
                append('\n')
                append(location)
                append('\n')
            }
        }
    }
}
