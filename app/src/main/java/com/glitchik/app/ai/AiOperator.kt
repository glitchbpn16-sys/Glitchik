package com.glitchik.app.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Small, privacy-conscious playback snapshot. No library, queue titles or
 * unrelated app data are sent to the AI provider.
 */
data class AiOperatorSnapshot(
    val isPlaying: Boolean,
    val currentTitle: String?,
    val currentArtist: String?,
    val positionMs: Long,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeatMode: String,
    // Local-only identity token. It is deliberately omitted from the AI prompt.
    val playbackToken: String? = null
) {
    fun toPromptJson(): JSONObject = JSONObject()
        .put("is_playing", isPlaying)
        .put("current_title", currentTitle ?: JSONObject.NULL)
        .put("current_artist", currentArtist ?: JSONObject.NULL)
        .put("position_ms", positionMs.coerceAtLeast(0L))
        .put("duration_ms", durationMs.coerceAtLeast(0L))
        .put("shuffle", shuffle)
        .put("repeat_mode", repeatMode)
}

data class AiOperatorCommand(
    val type: String,
    val positionMs: Long = -1L,
    val deltaMs: Long = 0L,
    val percent: Float = -1f,
    val enabled: Boolean? = null,
    val mode: String = ""
)

data class AiOperatorPlan(
    val reply: String,
    val commands: List<AiOperatorCommand>,
    val rejectedAction: Boolean = false
)

/**
 * Only in-player transport and playback-mode commands are accepted.
 * Unknown operations are discarded before reaching Media3.
 */
object AiOperatorPlanParser {
    private val allowed = setOf(
        "play", "pause", "toggle", "stop", "next", "previous",
        "seek_ms", "seek_percent", "seek_relative_ms", "restart",
        "shuffle", "repeat"
    )

    fun parse(raw: String, snapshot: AiOperatorSnapshot): AiOperatorPlan {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "ИИ не вернул JSON-команды" }

        val root = JSONObject(raw.substring(start, end + 1))
        val reply = root.optString("reply").take(1_000)
        val source = root.optJSONArray("actions") ?: JSONArray()
        val result = ArrayList<AiOperatorCommand>(1)

        // One instruction must never partially execute a multi-action plan.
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
                        percent = item.optDouble("percent", -1.0).toFloat(),
                        enabled = if (item.has("enabled")) item.optBoolean("enabled") else null,
                        mode = item.optString("mode").uppercase()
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
        "repeat" -> command.mode in setOf("OFF", "ALL", "ONE")
        "shuffle" -> command.enabled != null
        else -> true
    }
}
