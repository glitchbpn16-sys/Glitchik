package com.glitchik.app.lyrics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LrcParserTest {
    @Test
    fun parsesSyncedLinesAndIgnoresMetadata() {
        val text = """
            [ti:Дождь]
            [ar:Три дня дождя]
            [00:11.50]Первая строка
            [00:21:75]Вторая строка
            [01:02.345]Третья строка
        """.trimIndent()

        val lines = LrcParser.parse(text)
        assertEquals(3, lines.size)
        assertEquals(11_500L, lines[0].timeMs)
        assertEquals("Первая строка", lines[0].text)
        assertEquals(21_750L, lines[1].timeMs)
        assertEquals(62_345L, lines[2].timeMs)
    }

    @Test
    fun multipleTimestampsOnOneLine() {
        val lines = LrcParser.parse("[00:10.00][00:20.00]Припев")
        assertEquals(2, lines.size)
        assertEquals(10_000L, lines[0].timeMs)
        assertEquals(20_000L, lines[1].timeMs)
        assertEquals("Припев", lines[1].text)
    }

    @Test
    fun indexAtTracksCurrentLine() {
        val lines = LrcParser.parse("[00:10.00]A\n[00:20.00]B\n[00:30.00]C")
        assertEquals(-1, LrcParser.indexAt(lines, 5_000L))
        assertEquals(0, LrcParser.indexAt(lines, 10_000L))
        assertEquals(1, LrcParser.indexAt(lines, 25_000L))
        assertEquals(2, LrcParser.indexAt(lines, 90_000L))
    }

    @Test
    fun plainTextFallback() {
        val lines = LrcParser.plainLines("  Первая  \n\nВторая\n")
        assertEquals(listOf("Первая", "Вторая"), lines)
        assertEquals(emptyList<LyricLine>(), LrcParser.parse("без меток"))
        assertTrue(LrcParser.parse("").isEmpty())
    }
}
