package com.glitchik.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val PREFERENCES_FILE = "glitchik_preferences"

private val Context.glitchikDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_FILE,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, PREFERENCES_FILE))
    }
)

data class AppearancePreferences(
    val visualPreset: String = "LIQUID_GLASS",
    val designProfile: String = "GLITCHIK",
    val accentChoice: String = "AUTO",
    val surfaceTreatment: String = "GLASS",
    val customPrimaryHex: String = "",
    val customBackgroundHex: String = "",
    val customSurfaceHex: String = "",
    val customCornerRadiusDp: Int = 0
)

/**
 * Typed settings boundary. DataStore serializes updates and exposes them as a Flow.
 * Existing installs are migrated from the legacy SharedPreferences keys.
 */
class GlitchikPreferences(context: Context) {
    private val store = context.applicationContext.glitchikDataStore

    val appearance: Flow<AppearancePreferences> = store.data.map { values ->
        AppearancePreferences(
            visualPreset = values[VISUAL_PRESET] ?: "LIQUID_GLASS",
            designProfile = values[DESIGN_PROFILE] ?: "GLITCHIK",
            accentChoice = values[ACCENT_CHOICE] ?: "AUTO",
            surfaceTreatment = values[SURFACE_TREATMENT] ?: "GLASS",
            customPrimaryHex = values[CUSTOM_PRIMARY_HEX] ?: "",
            customBackgroundHex = values[CUSTOM_BACKGROUND_HEX] ?: "",
            customSurfaceHex = values[CUSTOM_SURFACE_HEX] ?: "",
            customCornerRadiusDp = values[CUSTOM_CORNER_RADIUS_DP] ?: 0
        )
    }

    suspend fun setAppearance(
        visualPreset: String,
        designProfile: String,
        accentChoice: String,
        surfaceTreatment: String,
        customPrimaryHex: String,
        customBackgroundHex: String,
        customSurfaceHex: String,
        customCornerRadiusDp: Int
    ) {
        store.edit {
            it[VISUAL_PRESET] = visualPreset
            it[DESIGN_PROFILE] = designProfile
            it[ACCENT_CHOICE] = accentChoice
            it[SURFACE_TREATMENT] = surfaceTreatment
            it[CUSTOM_PRIMARY_HEX] = customPrimaryHex
            it[CUSTOM_BACKGROUND_HEX] = customBackgroundHex
            it[CUSTOM_SURFACE_HEX] = customSurfaceHex
            it[CUSTOM_CORNER_RADIUS_DP] = customCornerRadiusDp
        }
    }

    suspend fun setVisualPreset(value: String) {
        store.edit { it[VISUAL_PRESET] = value }
    }

    suspend fun setDesignProfile(value: String) {
        store.edit { it[DESIGN_PROFILE] = value }
    }

    suspend fun setCustomPalette(primary: String, background: String, surface: String, cornerRadiusDp: Int) {
        store.edit {
            it[CUSTOM_PRIMARY_HEX] = primary
            it[CUSTOM_BACKGROUND_HEX] = background
            it[CUSTOM_SURFACE_HEX] = surface
            it[CUSTOM_CORNER_RADIUS_DP] = cornerRadiusDp
        }
    }

    suspend fun setAccentChoice(value: String) {
        store.edit { it[ACCENT_CHOICE] = value }
    }

    suspend fun setSurfaceTreatment(value: String) {
        store.edit { it[SURFACE_TREATMENT] = value }
    }

    private companion object {
        val VISUAL_PRESET = stringPreferencesKey("visual_preset")
        val DESIGN_PROFILE = stringPreferencesKey("design_profile")
        val ACCENT_CHOICE = stringPreferencesKey("accent_choice")
        val SURFACE_TREATMENT = stringPreferencesKey("surface_treatment")
        val CUSTOM_PRIMARY_HEX = stringPreferencesKey("custom_primary_hex")
        val CUSTOM_BACKGROUND_HEX = stringPreferencesKey("custom_background_hex")
        val CUSTOM_SURFACE_HEX = stringPreferencesKey("custom_surface_hex")
        val CUSTOM_CORNER_RADIUS_DP = intPreferencesKey("custom_corner_radius_dp")
    }
}
