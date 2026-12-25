package com.glitchik.app.search

import android.content.Context
import org.json.JSONArray

/** Most-recent search queries, device-local only. */
class SearchHistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun load(): List<String> = runCatching {
        val json = JSONArray(preferences.getString(KEY_HISTORY, "[]") ?: "[]")
        buildList {
            for (index in 0 until json.length()) {
                val value = json.optString(index).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun record(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        val updated = (listOf(normalized) + load().filterNot {
            it.equals(normalized, ignoreCase = true)
        }).take(MAX_ENTRIES)
        val json = JSONArray()
        updated.forEach(json::put)
        preferences.edit().putString(KEY_HISTORY, json.toString()).apply()
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_search_history"
        const val KEY_HISTORY = "search_history_json"
        const val MAX_ENTRIES = 15
    }
}
