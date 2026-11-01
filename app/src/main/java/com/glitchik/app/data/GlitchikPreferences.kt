package com.glitchik.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
    val accentChoice: String = "ROSE",
    val surfaceTreatment: String = "GLASS"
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
            accentChoice = values[ACCENT_CHOICE] ?: "ROSE",
            surfaceTreatment = values[SURFACE_TREATMENT] ?: "GLASS"
        )
    }

    suspend fun setVisualPreset(value: String) {
        store.edit { it[VISUAL_PRESET] = value }
    }

    suspend fun setAccentChoice(value: String) {
        store.edit { it[ACCENT_CHOICE] = value }
    }

    suspend fun setSurfaceTreatment(value: String) {
        store.edit { it[SURFACE_TREATMENT] = value }
    }

    private companion object {
        val VISUAL_PRESET = stringPreferencesKey("visual_preset")
        val ACCENT_CHOICE = stringPreferencesKey("accent_choice")
        val SURFACE_TREATMENT = stringPreferencesKey("surface_treatment")
    }
}
