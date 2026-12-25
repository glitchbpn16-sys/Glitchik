package com.glitchik.app.connect

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptography for Glitchik Connect pairing.
 *
 * Key derivation: PBKDF2WithHmacSHA256 (with a PBKDF2WithHmacSHA1 fallback
 * on API 21–25, where the SHA-256 variant is unavailable) over the 6-digit
 * pairing PIN shown on the hosting device, with a random per-session salt
 * exchanged in plaintext during the handshake.
 *
 * Message encryption: AES-256-GCM (AEAD) with a fresh random 96-bit IV per
 * message, prepended to the ciphertext. A wrong PIN or any tampering makes
 * decryption fail with an AEAD tag error, which the transport layer turns
 * into a dropped connection. Both primitives are long-standard JCA
 * algorithms available on the JVM and on Android API 21+.
 *
 * Honest limitation: a 6-digit PIN has ~20 bits of entropy, so a passive
 * LAN observer who captures a session could brute-force it offline. The
 * high PBKDF2 iteration count makes that expensive but not impossible.
 * Treat Connect as protection against casual snooping and unauthorized
 * control on a trusted home network, not as a banking-grade channel.
 */
object ConnectCrypto {
    private const val PBKDF2_ITERATIONS = 210_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    fun randomSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return salt
    }

    /** Six-digit pairing code shown on the hosting device (leading zeros allowed). */
    fun newPairCode(): String = secureRandom.nextInt(1_000_000).toString().padStart(6, '0')

    fun deriveKey(pin: String, salt: ByteArray): SecretKeySpec {
        require(pin.isNotBlank()) { "PIN пустой." }
        require(salt.isNotEmpty()) { "Соль пустая." }
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        } catch (_: Exception) {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        }
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }

    fun encrypt(key: SecretKeySpec, plaintext: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return iv + ciphertext
    }

    fun decrypt(key: SecretKeySpec, payload: ByteArray): ByteArray {
        require(payload.size > GCM_IV_BYTES) { "Слишком короткое сообщение." }
        val iv = payload.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }
}
