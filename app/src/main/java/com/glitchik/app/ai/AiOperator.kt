package com.glitchik.app.ai

import org.json.JSONArray
import org.json.JSONObject

data class AiOperatorTrack(
    val title: String,
    val artist: String
)

data class AiOperatorSnapshot(
    val isPlaying: Boolean,
    val currentTitle: String?,
    val currentArtist: String?,
    val positionMs: Long,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeatMode: String,
    val currentQueueIndex: Int,
    val queue: List<AiOperatorTrack>,
    val library: List<AiOperatorTrack>
) {
    fun toPromptJson(): JSONObject = JSONObject()
        .put("is_playing", isPlaying)
        .put("current_title", currentTitle ?: JSONObject.NULL)
        .put("current_artist", currentArtist ?: JSONObject.NULL)
        .put("position_ms", positionMs.coerceAtLeast(0L))
        .put("duration_ms", durationMs.coerceAtLeast(0L))
        .put("shuffle", shuffle)
        .put("repeat_mode", repeatMode)
        .put("current_queue_index", currentQueueIndex)
        .put("queue", JSONArray().apply {
            queue.take(60).forEachIndexed { index, track ->
                put(JSONObject().put("index", index).put("title", track.title).put("artist", track.artist))
            }
        })
        .put("local_library", JSONArray().apply {
            library.take(100).forEachIndexed { index, track ->
                put(JSONObject().put("index", index).put("title", track.title).put("artist", track.artist))
            }
        })
}

data class AiOperatorCommand(
    val type: String,
    val index: Int = -1,
    val positionMs: Long = -1L,
    val percent: Float = -1f,
    val enabled: Boolean? = null,
    val mode: String = "",
    val speed: Float = 1f,
    val query: String = ""
)

data class AiOperatorPlan(
    val reply: String,
    val commands: List<AiOperatorCommand>
)

/**
 * Parses the constrained command envelope returned by an AI model.
 * Unknown command types and malformed values are rejected, not executed.
 */
object AiOperatorPlanParser {
    private val allowed = setOf(
        "play", "pause", "toggle", "stop", "next", "previous",
        "seek_ms", "seek_percent", "shuffle", "repeat",
        "play_library", "play_queue", "enqueue_library", "play_next_library",
        "like_current", "set_speed", "search"
    )

    fun parse(raw: String, snapshot: AiOperatorSnapshot): AiOperatorPlan {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "ИИ не вернул JSON-команды" }

        val root = JSONObject(raw.substring(start, end + 1))
        val reply = root.optString("reply").take(1_000)
        val source = root.optJSONArray("actions") ?: JSONArray()
        val result = ArrayList<AiOperatorCommand>(3)

        for (index in 0 until minOf(source.length(), 3)) {
            val item = source.optJSONObject(index) ?: continue
            val type = item.optString("type").lowercase()
            if (type !in allowed) continue

            val command = AiOperatorCommand(
                type = type,
                index = item.optInt("index", -1),
                positionMs = item.optLong("position_ms", -1L),
                percent = item.optDouble("percent", -1.0).toFloat(),
                enabled = if (item.has("enabled")) item.optBoolean("enabled") else null,
                mode = item.optString("mode").uppercase(),
                speed = item.optDouble("value", 1.0).toFloat(),
                query = item.optString("query").take(160)
            )
            if (isValid(command, snapshot)) result += command
        }

        return AiOperatorPlan(reply, result)
    }

    private fun isValid(command: AiOperatorCommand, snapshot: AiOperatorSnapshot): Boolean =
        when (command.type) {
            "seek_ms" -> snapshot.durationMs > 0L &&
                command.positionMs in 0L..snapshot.durationMs
            "seek_percent" -> snapshot.durationMs > 0L &&
                command.percent in 0f..100f
            "repeat" -> command.mode in setOf("OFF", "ALL", "ONE")
            "play_library", "enqueue_library", "play_next_library" ->
                command.index in snapshot.library.indices
            "play_queue" -> command.index in snapshot.queue.indices
            "shuffle" -> command.enabled != null
            "set_speed" -> command.speed in 0.5f..2.0f
            "search" -> command.query.length >= 2
            else -> true
        }
    }
}
