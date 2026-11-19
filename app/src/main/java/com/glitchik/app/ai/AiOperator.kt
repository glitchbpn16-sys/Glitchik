package com.glitchik.app.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Minimal playback state for the AI remote.
 * The local-only identity token is never serialized or sent to a provider.
 */
data class AiOperatorSnapshot(
    val isPlaying: Boolean,
    val currentTitle: String?,
    val currentArtist: String?,
    val positionMs: Long,
    val durationMs: Long,
    val playbackToken: String? = null
) {
    fun toPromptJson(): JSONObject = JSONObject()
        .put("is_playing", isPlaying)
        .put("current_title", currentTitle ?: JSONObject.NULL)
        .put("current_artist", currentArtist ?: JSONObject.NULL)
        .put("position_ms", positionMs.coerceAtLeast(0L))
        .put("duration_ms", durationMs.coerceAtLeast(0L))
}

data class AiOperatorCommand(
    val type: String,
    val positionMs: Long = -1L,
    val deltaMs: Long = 0L,
    val percent: Float = -1f
)

data class AiOperatorPlan(
    val reply: String,
    val commands: List<AiOperatorCommand>,
    val rejectedAction: Boolean = false
)

/** Only current-player transport commands are accepted. */
object AiOperatorPlanParser {
    private val allowed = setOf(
        "play", "pause", "toggle", "stop", "next", "previous",
        "seek_ms", "seek_percent", "seek_relative_ms", "restart"
    )

    fun parse(raw: String, snapshot: AiOperatorSnapshot): AiOperatorPlan {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "ИИ не вернул JSON-команды" }

        val root = JSONObject(raw.substring(start, end + 1))
        val reply = root.optString("reply").take(1_000)
        val source = root.optJSONArray("actions") ?: JSONArray()
        val result = ArrayList<AiOperatorCommand>(1)

        // Reject the complete plan rather than partially executing a multi-action response.
        var rejectedAction = source.length() > 1
        if (source.length() == 1) {
            val item = source.optJSONObject(0)
            if (item == null) {
                rejectedAction = true
            } else {
                val type = item.optString("type").lowercase()
                if (type !in allowed) {
                    rejectedAction = true
                } else {
                    val command = AiOperatorCommand(
                        type = type,
                        positionMs = item.optLong("position_ms", -1L),
                        deltaMs = item.optLong("delta_ms", 0L),
                        percent = item.optDouble("percent", -1.0).toFloat()
                    )
                    if (isValid(command, snapshot)) result += command
                    else rejectedAction = true
                }
            }
        }

        return AiOperatorPlan(reply, result, rejectedAction)
    }

    private fun isValid(
        command: AiOperatorCommand,
        snapshot: AiOperatorSnapshot
    ): Boolean = when (command.type) {
        "seek_ms" -> snapshot.durationMs > 0L &&
            command.positionMs in 0L..snapshot.durationMs
        "seek_percent" -> snapshot.durationMs > 0L &&
            command.percent.isFinite() && command.percent in 0f..100f
        "seek_relative_ms" -> snapshot.durationMs > 0L &&
            command.deltaMs != 0L &&
            command.deltaMs in -snapshot.durationMs..snapshot.durationMs
        else -> true
    }
}
