package com.glitchik.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted storage for user-supplied provider credentials and API keys.
 *
 * Only ciphertext is stored in SharedPreferences. The AES/GCM key is created
 * inside Android Keystore and is intentionally not exported with app backups.
 */
class SecureValueStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun get(name: String): String? {
        validateName(name)
        val encoded = preferences.getString(storageKey(name), null) ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            require(combined.size > IV_BYTES + TAG_BYTES / 8) {
                "Зашифрованное значение повреждено."
            }
            val iv = combined.copyOfRange(0, IV_BYTES)
            val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKey(),
                GCMParameterSpec(TAG_BITS, iv)
            )
            cipher.updateAAD(name.toByteArray(StandardCharsets.UTF_8))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrElse {
            // An Android Keystore key cannot be restored from a device backup.
            // Delete only the unusable ciphertext; never fall back to plaintext.
            preferences.edit().remove(storageKey(name)).commit()
            null
        }
    }

    @Synchronized
    fun put(name: String, value: String) {
        validateName(name)
        require(value.length <= MAX_VALUE_CHARS) {
            "Значение превышает допустимую длину."
        }
        if (value.isEmpty()) {
            remove(name)
            return
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(name.toByteArray(StandardCharsets.UTF_8))
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val combined = cipher.iv + encrypted
        val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
        check(
            preferences.edit()
                .putString(storageKey(name), encoded)
                .commit()
        ) { "Не удалось сохранить зашифрованное значение." }
    }

    @Synchronized
    fun remove(name: String) {
        validateName(name)
        check(preferences.edit().remove(storageKey(name)).commit()) {
            "Не удалось удалить зашифрованное значение."
        }
    }

    private fun validateName(name: String) {
        require(name.matches(Regex("[a-zA-Z0-9_.-]{1,80}"))) {
            "Некорректный идентификатор защищённого значения."
        }
    }

    private fun storageKey(name: String): String = VALUE_PREFIX + name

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
        const val PREFERENCES_NAME = "glitchik_secure_values"
        const val VALUE_PREFIX = "value_"
        const val KEY_ALIAS = "com.glitchik.secure.values.aes.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val TAG_BYTES = 16
        const val MAX_VALUE_CHARS = 8_192
    }
}
