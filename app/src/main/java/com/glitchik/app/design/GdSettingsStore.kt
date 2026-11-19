package com.glitchik.app.design

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Small persistent settings store; uses Android SharedPreferences so it does not add a Gradle dependency.
 * Call rememberGdSettings() in the Activity's Compose content and pass the pair to GdApp.
 */
object GdSettingsStore {
    private const val PREFS = "glitchik_design_settings"

    fun load(context: Context): GdSettings {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fun <T : Enum<T>> enumValue(key: String, values: Array<T>, fallback: T): T {
            val saved = p.getString(key, null) ?: return fallback
            return values.firstOrNull { it.name == saved } ?: fallback
        }
        val accent = if (p.getBoolean("accent_present", false)) {
            Color(p.getInt("accent_argb", android.graphics.Color.WHITE))
        } else null
        return GdSettings(
            style = enumValue("style", GdStyle.values(), GdStyle.LIQUID_GLASS),
            dark = p.getBoolean("dark", true),
            accent = accent,
            corners = p.getFloat("corners", 1f).coerceIn(0.4f, 1.6f),
            density = p.getFloat("density", 1f).coerceIn(0.85f, 1.2f),
            mini = enumValue("mini", GdMiniPos.values(), GdMiniPos.BOTTOM),
            cover = enumValue("cover", GdCover.values(), GdCover.ROUNDED),
            glass = enumValue("glass", GdGlassQuality.values(), GdGlassQuality.FULL),
            compactMini = p.getBoolean("compact_mini", false),
            m3Version = enumValue("m3_version", GdM3Version.values(), GdM3Version.V4),
            navOverride = p.getString("nav_override", null)?.let { saved ->
                GdNavKind.values().firstOrNull { it.name == saved }
            },
        )
    }

    fun save(context: Context, settings: GdSettings) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("style", settings.style.name)
            .putBoolean("dark", settings.dark)
            .putBoolean("accent_present", settings.accent != null)
            .putInt("accent_argb", settings.accent?.toArgb() ?: android.graphics.Color.WHITE)
            .putFloat("corners", settings.corners.coerceIn(0.4f, 1.6f))
            .putFloat("density", settings.density.coerceIn(0.85f, 1.2f))
            .putString("mini", settings.mini.name)
            .putString("cover", settings.cover.name)
            .putString("glass", settings.glass.name)
            .putBoolean("compact_mini", settings.compactMini)
            .putString("m3_version", settings.m3Version.name)
            .putString("nav_override", settings.navOverride?.name)
            .apply()
    }
}

/** Returns the current settings and an updater that saves each change immediately. */
@Composable
fun rememberGdSettings(): Pair<GdSettings, (GdSettings) -> Unit> {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var settings by remember(context) { mutableStateOf(GdSettingsStore.load(context)) }
    val update: (GdSettings) -> Unit = remember(context) {
        { next ->
            GdSettingsStore.save(context, next)
            settings = next
        }
    }
    return settings to update
}