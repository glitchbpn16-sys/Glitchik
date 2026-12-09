package com.glitchik.app.lyrics

import android.content.Context
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class StoredLyrics(
    val fileName: String,
    val sourceText: String
)

/** Stores imported user-owned LRC text against a stable Media3 media ID. */
class LyricsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun load(mediaId: String): StoredLyrics? {
        require(mediaId.isNotBlank()) { "Не указан идентификатор трека." }
        val raw = preferences.getString(storageKey(mediaId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            StoredLyrics(
                fileName = json.optString("file_name", "Lyrics.lrc"),
                sourceText = json.getString("source_text")
            )
        }.getOrNull()
    }

    fun save(mediaId: String, fileName: String, sourceText: String) {
        require(mediaId.isNotBlank()) { "Не указан идентификатор трека." }
        require(sourceText.toByteArray(StandardCharsets.UTF_8).size <= MAX_LRC_BYTES) {
            "LRC-файл превышает лимит 1 МБ."
        }
        require(LrcParser.parse(sourceText).lines.isNotEmpty()) {
            "В выбранном файле не найдены корректные LRC-метки времени."
        }
        val json = JSONObject()
            .put("file_name", fileName.take(MAX_FILE_NAME_LENGTH))
            .put("source_text", sourceText)
        check(preferences.edit().putString(storageKey(mediaId), json.toString()).commit()) {
            "Не удалось сохранить текст песни."
        }
    }

    fun delete(mediaId: String) {
        require(mediaId.isNotBlank()) { "Не указан идентификатор трека." }
        check(preferences.edit().remove(storageKey(mediaId)).commit()) {
            "Не удалось удалить текст песни."
        }
    }

    private fun storageKey(mediaId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(mediaId.toByteArray(StandardCharsets.UTF_8))
        val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
        return LYRICS_KEY_PREFIX + hex
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_local_lyrics"
        const val LYRICS_KEY_PREFIX = "lrc_"
        const val MAX_LRC_BYTES = 1 * 1_024 * 1_024
        const val MAX_FILE_NAME_LENGTH = 180
    }
}
