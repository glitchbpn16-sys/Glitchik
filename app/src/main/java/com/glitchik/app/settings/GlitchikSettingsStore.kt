package com.glitchik.app.settings

import android.content.Context
import com.glitchik.app.services.OAuthTokenVault
import org.json.JSONObject
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.glitchikSettingsDataStore by preferencesDataStore(name = "glitchik_settings")

data class GlitchikSettingsSnapshot(
    val visualPreset: String = "MATERIAL3_EXPRESSIVE",
    val accentChoice: String = "ROSE",
    val surfaceTreatment: String = "SOFT",
    val miniPlayerPlacement: String = "BOTTOM",
    val uiCornerRadiusDp: Float = 24f,
    val uiDensityScale: Float = 1f,
    val uiNavigationStyle: String = "FLOATING_DOCK",
    val uiArtworkShape: String = "ROUNDED",
    val uiCompactMiniPlayer: Boolean = false,
    val uiShowMascot: Boolean = true,
    val spotifyClientId: String = "",
    val youtubeApiKey: String = ""
)

/**
 * Preferences DataStore for app settings and non-secret API configuration.
 * OAuth access/refresh tokens remain in the Android Keystore-backed vault.
 *
 * On first access, legacy SharedPreferences values are copied into DataStore.
 * Legacy preference files are retained so a failed/partial upgrade never
 * destroys the user's previous settings.
 */
class GlitchikSettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore: DataStore<Preferences> = appContext.glitchikSettingsDataStore
    private val credentialVault = OAuthTokenVault(appContext)

    suspend fun migrateLegacyPreferences() {
        val current = dataStore.data.first()
        if (current[LEGACY_MIGRATED] != true) {
            val appearance = appContext.getSharedPreferences("glitchik_preferences", Context.MODE_PRIVATE)
            val integrations = appContext.getSharedPreferences("glitchik_integrations", Context.MODE_PRIVATE)

            dataStore.edit { preferences ->
                if (preferences[LEGACY_MIGRATED] == true) return@edit

                copyString(appearance, preferences, "visual_preset", "MATERIAL3_EXPRESSIVE")
                copyString(appearance, preferences, "accent_choice", "ROSE")
                copyString(appearance, preferences, "surface_treatment", "SOFT")
                copyString(appearance, preferences, "mini_player_placement", "BOTTOM")
                copyFloat(appearance, preferences, "ui_corner_radius_dp", 24f)
                copyFloat(appearance, preferences, "ui_density_scale", 1f)
                copyString(appearance, preferences, "ui_navigation_style", "FLOATING_DOCK")
                copyString(appearance, preferences, "ui_artwork_shape", "ROUNDED")
                copyBoolean(appearance, preferences, "ui_compact_miniplayer", false)
                copyBoolean(appearance, preferences, "ui_show_mascot", true)
                copyString(integrations, preferences, "spotify_client_id", "")
                preferences[LEGACY_MIGRATED] = true
            }
        }
        migrateYouTubeApiKeyToVault()
    }

    private suspend fun migrateYouTubeApiKeyToVault() {
        val current = dataStore.data.first()
        if (current[YOUTUBE_SECRET_MIGRATED] == true) return

        val legacyIntegrations = appContext.getSharedPreferences(
            "glitchik_integrations",
            Context.MODE_PRIVATE
        )
        val dataStoreKey = current[YOUTUBE_API_KEY].orEmpty()
        val legacyKey = legacyIntegrations.getString("youtube_api_key", "").orEmpty()
        val apiKey = dataStoreKey.ifBlank { legacyKey }

        if (apiKey.isNotBlank()) {
            val payload = JSONObject().put("api_key", apiKey)
            credentialVault.save(YOUTUBE_API_VAULT_KEY, payload)
            val verified = credentialVault.read(YOUTUBE_API_VAULT_KEY)?.optString("api_key")
            check(verified == apiKey) { "Не удалось проверить защищённое хранилище YouTube API key" }
        }

        dataStore.edit { preferences ->
            preferences.remove(YOUTUBE_API_KEY)
            preferences[YOUTUBE_SECRET_MIGRATED] = true
        }
        legacyIntegrations.edit().remove("youtube_api_key").apply()
    }

    suspend fun readSnapshot(): GlitchikSettingsSnapshot {
        migrateYouTubeApiKeyToVault()
        val preferences = dataStore.data.first()
        return GlitchikSettingsSnapshot(
            visualPreset = preferences[VISUAL_PRESET] ?: "MATERIAL3_EXPRESSIVE",
            accentChoice = preferences[ACCENT_CHOICE] ?: "ROSE",
            surfaceTreatment = preferences[SURFACE_TREATMENT] ?: "SOFT",
            miniPlayerPlacement = preferences[MINI_PLAYER_PLACEMENT] ?: "BOTTOM",
            uiCornerRadiusDp = (preferences[UI_CORNER_RADIUS] ?: 24f).coerceIn(8f, 36f),
            uiDensityScale = (preferences[UI_DENSITY_SCALE] ?: 1f).coerceIn(0.82f, 1.22f),
            uiNavigationStyle = preferences[UI_NAVIGATION_STYLE] ?: "FLOATING_DOCK",
            uiArtworkShape = preferences[UI_ARTWORK_SHAPE] ?: "ROUNDED",
            uiCompactMiniPlayer = preferences[UI_COMPACT_MINI_PLAYER] ?: false,
            uiShowMascot = preferences[UI_SHOW_MASCOT] ?: true,
            spotifyClientId = preferences[SPOTIFY_CLIENT_ID] ?: "",
            youtubeApiKey = credentialVault.read(YOUTUBE_API_VAULT_KEY)
                ?.optString("api_key").orEmpty()
        )
    }

    suspend fun setString(key: String, value: String) {
        if (key == "youtube_api_key") {
            if (value.isBlank()) {
                credentialVault.remove(YOUTUBE_API_VAULT_KEY)
            } else {
                val payload = JSONObject().put("api_key", value.trim())
                credentialVault.save(YOUTUBE_API_VAULT_KEY, payload)
                check(credentialVault.read(YOUTUBE_API_VAULT_KEY)?.optString("api_key") == value.trim()) {
                    "Не удалось проверить сохранённый YouTube API key"
                }
            }
            dataStore.edit { it.remove(YOUTUBE_API_KEY) }
            return
        }
        val preferenceKey = stringPreferencesKey(key)
        dataStore.edit { it[preferenceKey] = value }
    }

    suspend fun setFloat(key: String, value: Float) {
        val preferenceKey = floatPreferencesKey(key)
        dataStore.edit { it[preferenceKey] = value }
    }

    suspend fun setBoolean(key: String, value: Boolean) {
        val preferenceKey = booleanPreferencesKey(key)
        dataStore.edit { it[preferenceKey] = value }
    }

    suspend fun saveUiBuilder(
        cornerRadiusDp: Float,
        densityScale: Float,
        navigationStyle: String,
        artworkShape: String,
        compactMiniPlayer: Boolean,
        showMascot: Boolean
    ) {
        dataStore.edit { preferences ->
            preferences[UI_CORNER_RADIUS] = cornerRadiusDp.coerceIn(8f, 36f)
            preferences[UI_DENSITY_SCALE] = densityScale.coerceIn(0.82f, 1.22f)
            preferences[UI_NAVIGATION_STYLE] = navigationStyle
            preferences[UI_ARTWORK_SHAPE] = artworkShape
            preferences[UI_COMPACT_MINI_PLAYER] = compactMiniPlayer
            preferences[UI_SHOW_MASCOT] = showMascot
        }
    }

    private fun copyString(
        source: android.content.SharedPreferences,
        target: androidx.datastore.preferences.core.MutablePreferences,
        key: String,
        fallback: String
    ) {
        target[stringPreferencesKey(key)] = source.getString(key, fallback) ?: fallback
    }

    private fun copyFloat(
        source: android.content.SharedPreferences,
        target: androidx.datastore.preferences.core.MutablePreferences,
        key: String,
        fallback: Float
    ) {
        target[floatPreferencesKey(key)] = source.getFloat(key, fallback)
    }

    private fun copyBoolean(
        source: android.content.SharedPreferences,
        target: androidx.datastore.preferences.core.MutablePreferences,
        key: String,
        fallback: Boolean
    ) {
        target[booleanPreferencesKey(key)] = source.getBoolean(key, fallback)
    }

    private companion object {
        val LEGACY_MIGRATED = booleanPreferencesKey("legacy_shared_preferences_imported")
        val VISUAL_PRESET = stringPreferencesKey("visual_preset")
        val ACCENT_CHOICE = stringPreferencesKey("accent_choice")
        val SURFACE_TREATMENT = stringPreferencesKey("surface_treatment")
        val MINI_PLAYER_PLACEMENT = stringPreferencesKey("mini_player_placement")
        val UI_CORNER_RADIUS = floatPreferencesKey("ui_corner_radius_dp")
        val UI_DENSITY_SCALE = floatPreferencesKey("ui_density_scale")
        val UI_NAVIGATION_STYLE = stringPreferencesKey("ui_navigation_style")
        val UI_ARTWORK_SHAPE = stringPreferencesKey("ui_artwork_shape")
        val UI_COMPACT_MINI_PLAYER = booleanPreferencesKey("ui_compact_miniplayer")
        val UI_SHOW_MASCOT = booleanPreferencesKey("ui_show_mascot")
        val SPOTIFY_CLIENT_ID = stringPreferencesKey("spotify_client_id")
        val YOUTUBE_API_KEY = stringPreferencesKey("youtube_api_key")
        val YOUTUBE_SECRET_MIGRATED = booleanPreferencesKey("youtube_api_key_migrated_to_vault_v1")
        const val YOUTUBE_API_VAULT_KEY = "youtube_api_credentials_v1"
    }
}
