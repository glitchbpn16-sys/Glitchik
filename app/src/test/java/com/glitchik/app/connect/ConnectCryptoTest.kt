package com.glitchik.app.connect

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ConnectCryptoTest {
    private val salt = ConnectCrypto.randomSalt()

    @Test
    fun encryptDecryptRoundTrip() {
        val key = ConnectCrypto.deriveKey("123456", salt)
        val plain = "PLAY_TRACK|hello".toByteArray(Charsets.UTF_8)
        val encrypted = ConnectCrypto.encrypt(key, plain)
        assertFalse(plain.contentEquals(encrypted))
        assertArrayEquals(plain, ConnectCrypto.decrypt(key, encrypted))
    }

    @Test
    fun samePinAndSaltDeriveSameKey() {
        val first = ConnectCrypto.deriveKey("654321", salt)
        val second = ConnectCrypto.deriveKey("654321", salt)
        val plain = "ping".toByteArray(Charsets.UTF_8)
        val encrypted = ConnectCrypto.encrypt(first, plain)
        assertArrayEquals(plain, ConnectCrypto.decrypt(second, encrypted))
    }

    @Test
    fun wrongPinFailsDecryption() {
        val key = ConnectCrypto.deriveKey("111111", salt)
        val wrongKey = ConnectCrypto.deriveKey("222222", salt)
        val encrypted = ConnectCrypto.encrypt(key, "secret".toByteArray(Charsets.UTF_8))
        assertThrows<Exception> { ConnectCrypto.decrypt(wrongKey, encrypted) }
    }

    @Test
    fun tamperedCiphertextFailsDecryption() {
        val key = ConnectCrypto.deriveKey("123456", salt)
        val encrypted = ConnectCrypto.encrypt(key, "secret".toByteArray(Charsets.UTF_8))
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        assertThrows<Exception> { ConnectCrypto.decrypt(key, tampered) }
    }

    @Test
    fun randomIvMakesCiphertextsDiffer() {
        val key = ConnectCrypto.deriveKey("123456", salt)
        val plain = "same".toByteArray(Charsets.UTF_8)
        val first = ConnectCrypto.encrypt(key, plain)
        val second = ConnectCrypto.encrypt(key, plain)
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun pairCodeFormat() {
        repeat(50) {
            val code = ConnectCrypto.newPairCode()
            assertEquals(6, code.length)
            assertTrue(code.all { it.isDigit() }, "code must be digits: $code")
        }
    }

    @Test
    fun saltsAreRandom() {
        assertFalse(ConnectCrypto.randomSalt().contentEquals(ConnectCrypto.randomSalt()))
    }
}
