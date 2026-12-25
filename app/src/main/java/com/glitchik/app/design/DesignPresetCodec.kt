package com.glitchik.app.design

/**
 * Serializable snapshot of every Design Studio choice.
 *
 * Stored as a compact `key=value;key=value` string so it can live in
 * SharedPreferences, be copied through the clipboard for export/import,
 * and power the Studio undo stack. Pure Kotlin — unit tested on the JVM.
 */
data class DesignSettingsSnapshot(
    val visualPreset: String,
    val accent: String,
    val surface: String,
    val miniPlacement: String,
    val playerStyle: String,
    val cornerFactor: Float,
    val surfaceAlpha: Float,
    val mascotEnabled: Boolean,
    val mascotVolume: Float,
    val mascotChattiness: Float
)

object DesignPresetCodec {
    const val KEY_PRESET = "visual_preset"
    const val KEY_ACCENT = "accent"
    const val KEY_SURFACE = "surface"
    const val KEY_MINI = "mini"
    const val KEY_STYLE = "style"
    const val KEY_CORNER = "corner"
    const val KEY_ALPHA = "alpha"
    const val KEY_MASCOT_ON = "mascot_on"
    const val KEY_MASCOT_VOL = "mascot_vol"
    const val KEY_MASCOT_CHAT = "mascot_chat"

    fun encode(snapshot: DesignSettingsSnapshot): String {
        val values = listOf(
            KEY_PRESET to snapshot.visualPreset,
            KEY_ACCENT to snapshot.accent,
            KEY_SURFACE to snapshot.surface,
            KEY_MINI to snapshot.miniPlacement,
            KEY_STYLE to snapshot.playerStyle,
            KEY_CORNER to snapshot.cornerFactor.toString(),
            KEY_ALPHA to snapshot.surfaceAlpha.toString(),
            KEY_MASCOT_ON to if (snapshot.mascotEnabled) "1" else "0",
            KEY_MASCOT_VOL to snapshot.mascotVolume.toString(),
            KEY_MASCOT_CHAT to snapshot.mascotChattiness.toString()
        )
        return values.joinToString(";") { (key, value) -> "$key=$value" }
    }

    fun decode(text: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (part in text.split(";")) {
            val trimmed = part.trim()
            val separator = trimmed.indexOf('=')
            if (separator <= 0 || separator == trimmed.lastIndex) continue
            val key = trimmed.substring(0, separator).trim()
            val value = trimmed.substring(separator + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty()) result[key] = value
        }
        return result
    }

    fun snapshotFrom(values: Map<String, String>, fallback: DesignSettingsSnapshot): DesignSettingsSnapshot =
        fallback.copy(
            visualPreset = values[KEY_PRESET]?.takeIf { it.isNotBlank() } ?: fallback.visualPreset,
            accent = values[KEY_ACCENT]?.takeIf { it.isNotBlank() } ?: fallback.accent,
            surface = values[KEY_SURFACE]?.takeIf { it.isNotBlank() } ?: fallback.surface,
            miniPlacement = values[KEY_MINI]?.takeIf { it.isNotBlank() } ?: fallback.miniPlacement,
            playerStyle = values[KEY_STYLE]?.takeIf { it.isNotBlank() } ?: fallback.playerStyle,
            cornerFactor = values[KEY_CORNER]?.toFloatOrNull()?.coerceIn(0.4f, 2f) ?: fallback.cornerFactor,
            surfaceAlpha = values[KEY_ALPHA]?.toFloatOrNull()?.coerceIn(0.2f, 2f) ?: fallback.surfaceAlpha,
            mascotEnabled = when (values[KEY_MASCOT_ON]) {
                "1", "true" -> true
                "0", "false" -> false
                else -> fallback.mascotEnabled
            },
            mascotVolume = values[KEY_MASCOT_VOL]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: fallback.mascotVolume,
            mascotChattiness = values[KEY_MASCOT_CHAT]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: fallback.mascotChattiness
        )
}
