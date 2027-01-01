package com.glitchik.app.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Локальное хранилище истории диалогов Glitchik AI.
 *
 * История остаётся на устройстве. Снаружи отправляется только текст,
 * который пользователь вводит сам. Библиотека Room для этой сущности
 * запланирована отдельно (см. PROJECT_STATUS.md).
 */
class ChatHistoryStore(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): List<ChatMessage> = runCatching {
        val root = JSONArray(preferences.getString(KEY_MESSAGES, "[]") ?: "[]")
        buildList {
            for (index in 0 until minOf(root.length(), MAX_ENTRIES)) {
                val item = root.optJSONObject(index) ?: continue
                val role = item.optString(FIELD_ROLE).takeIf { it.isNotBlank() } ?: continue
                val content = item.optString(FIELD_CONTENT)
                if (content.isBlank()) continue
                add(
                    ChatMessage(
                        role = role,
                        content = content,
                        createdAt = item.optLong(FIELD_CREATED_AT, 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun save(messages: List<ChatMessage>) {
        val root = JSONArray()
        messages.takeLast(MAX_ENTRIES).forEach { message ->
            root.put(
                JSONObject()
                    .put(FIELD_ROLE, message.role)
                    .put(FIELD_CONTENT, message.content)
                    .put(FIELD_CREATED_AT, message.createdAt)
            )
        }
        preferences.edit().putString(KEY_MESSAGES, root.toString()).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_MESSAGES).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_ai_history"
        const val KEY_MESSAGES = "messages_json"
        const val MAX_ENTRIES = 400
        const val FIELD_ROLE = "role"
        const val FIELD_CONTENT = "content"
        const val FIELD_CREATED_AT = "created_at"
    }
}

/**
 * Хранилище личного API-ключа пользователя.
 *
 * Внимание: сейчас ключ лежит в обычных SharedPreferences приложения.
 * Это не аппаратная защита; переход на EncryptedSharedPreferences/Keystore
 * зафиксирован в ROADMAP.md. Ключ никогда не попадает в APK, Git, логи
 * и экспорт настроек.
 */
class AssistantKeyStore(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun read(): String = preferences.getString(KEY_API, "").orEmpty()

    fun write(value: String) {
        preferences.edit().putString(KEY_API, value.trim()).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_API).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_ai_settings"
        const val KEY_API = "openrouter_api_key"
    }
}
