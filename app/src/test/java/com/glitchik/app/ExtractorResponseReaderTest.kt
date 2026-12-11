package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class ExtractorResponseReaderTest {
    @Test
    fun readsUtf8ResponseWithinConfiguredByteLimit() {
        val input = ByteArrayInputStream("Глитчик".toByteArray(StandardCharsets.UTF_8))

        val actual = ExtractorResponseReader.readUtf8Limited(input, 32)

        assertEquals("Глитчик", actual)
    }

    @Test
    fun rejectsResponseWhenByteLimitIsExceeded() {
        val input = ByteArrayInputStream(byteArrayOf(1, 2, 3, 4))

        assertThrows(IllegalStateException::class.java) {
            ExtractorResponseReader.readUtf8Limited(input, 3)
        }
    }

    @Test
    fun acceptsResponseExactlyAtByteLimit() {
        val input = ByteArrayInputStream(byteArrayOf(10, 20, 30))

        val actual = ExtractorResponseReader.readUtf8Limited(input, 3)

        assertEquals(String(byteArrayOf(10, 20, 30), StandardCharsets.UTF_8), actual)
    }
}
