package com.glitchik.app.network

import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BoundedResponseReaderTest {
    @Test
    fun readsUtf8WithinLimit() {
        val result = ByteArrayInputStream("Bloobbyfy — музыка".toByteArray(Charsets.UTF_8))
            .readUtf8Limited(128)

        assertEquals("Bloobbyfy — музыка", result)
    }

    @Test
    fun acceptsResponseExactlyAtByteLimit() {
        val bytes = "тест".toByteArray(Charsets.UTF_8)

        val result = ByteArrayInputStream(bytes).readUtf8Limited(bytes.size)

        assertEquals("тест", result)
    }

    @Test
    fun rejectsResponseThatExceedsByteLimit() {
        val input = ByteArrayInputStream("12345".toByteArray(Charsets.UTF_8))

        assertThrows(IOException::class.java) {
            input.readUtf8Limited(4)
        }
    }

    @Test
    fun rejectsNonPositiveLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            ByteArrayInputStream(byteArrayOf()).readUtf8Limited(0)
        }
    }
}
