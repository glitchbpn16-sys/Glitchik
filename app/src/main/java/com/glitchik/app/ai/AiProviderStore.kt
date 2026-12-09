package com.glitchik.app.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the selected AI provider and its API key as AES/GCM ciphertext.
 * The AES key is generated and retained by Android Keystore; it is never
 * written to app preferences or source control.
 */
class AiProviderStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): AiProviderConfig? {
        val encoded = preferences.getString(CONFIG_KEY, null) ?: return null
        return runCatching {
            val payload = decrypt(encoded)
            val protocol = AiProtocol.valueOf(
                payload.optString("protocol", AiProtocol.OPENAI_COMPATIBLE.name)
            )
            AiProviderConfig(
                name = payload.optString("name"),
                baseUrl = AiEndpointPolicy.normalizeBaseUrl(payload.optString("base_url")),
                model = payload.optString("model"),
                apiKey = payload.optString("api_key"),
                protocol = protocol
            ).also(::validateConfig)
        }.getOrNull()
    }

    fun save(config: AiProviderConfig) {
        validateConfig(config)
        val payload = JSONObject()
            .put("name", config.name.trim())
            .put("base_url", AiEndpointPolicy.normalizeBaseUrl(config.baseUrl))
            .put("model", config.model.trim())
            .put("api_key", config.apiKey)
            .put("protocol", config.protocol.name)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(payload.toString().toByteArray(StandardCharsets.UTF_8))
        val combined = cipher.iv + encrypted
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        check(preferences.edit().putString(CONFIG_KEY, encoded).commit()) {
            "Не удалось сохранить зашифрованные настройки AI."
        }
    }

    fun clear() {
        check(preferences.edit().remove(CONFIG_KEY).commit()) {
            "Не удалось удалить настройки AI."
        }
    }

    private fun validateConfig(config: AiProviderConfig) {
        require(config.name.isNotBlank() && config.name.length <= MAX_NAME_LENGTH) {
            "Название подключения должно содержать от 1 до $MAX_NAME_LENGTH символов."
        }
        require(config.model.isNotBlank() && config.model.length <= MAX_MODEL_LENGTH) {
            "Укажи ID модели (до $MAX_MODEL_LENGTH символов)."
        }
        require(config.apiKey.length <= MAX_API_KEY_LENGTH) {
            "API key превышает допустимую длину."
        }
        AiEndpointPolicy.normalizeBaseUrl(config.baseUrl)
    }

    private fun decrypt(encoded: String): JSONObject {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > GCM_IV_BYTES) { "Зашифрованные настройки повреждены." }
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        return JSONObject(String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8))
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "glitchik_ai_secure_config"
        const val CONFIG_KEY = "provider_config_v1"
        const val KEY_ALIAS = "com.glitchik.ai.provider.config.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val MAX_NAME_LENGTH = 80
        const val MAX_MODEL_LENGTH = 200
        const val MAX_API_KEY_LENGTH = 4_096
    }
}
