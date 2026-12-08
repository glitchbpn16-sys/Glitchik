package com.glitchik.app.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesMetadataOffsetsAndRepeatedTimestamps() {
        val document = LrcParser.parse(
            """
            [ti:Demo]
            [ar:Artist]
            [al:Album]
            [offset:-250]
            [00:02.30][00:03.5]First line
            [00:04.000]Second line
            """.trimIndent()
        )

        assertEquals("Demo", document.title)
        assertEquals("Artist", document.artist)
        assertEquals("Album", document.album)
        assertEquals(2_050L, document.lines[0].timeMs)
        assertEquals(3_250L, document.lines[1].timeMs)
        assertEquals(3_750L, document.lines[2].timeMs)
        assertEquals("First line", document.lines[0].text)
    }

    @Test
    fun stripsBomAndSortsOutOfOrderLines() {
        val document = LrcParser.parse("\uFEFF[00:03.00]Third\n[00:01.00]First\n[00:02.00]Second")

        assertEquals(listOf("First", "Second", "Third"), document.lines.map { it.text })
    }

    @Test
    fun ignoresInvalidTimestampsAndFindsCurrentLine() {
        val document = LrcParser.parse(
            "[00:60.00]Invalid\nnot a lyric\n[00:01.00]A\n[00:02.00]B\n[00:03.00]C"
        )

        assertEquals(3, document.lines.size)
        assertNull(document.lineAt(500L))
        assertEquals("B", document.lineAt(2_500L)?.text)
        assertEquals("C", document.lineAt(3_500L)?.text)
    }

    @Test
    fun clampsNegativeOffsetToZeroAndSupportsBlankInstrumentalLines() {
        val document = LrcParser.parse("[offset:-9000]\n[00:01.00]\n[00:02.00]Words")

        assertEquals(0L, document.lines.first().timeMs)
        assertEquals("", document.lines.first().text)
        assertEquals("Words", document.lines.last().text)
    }
}
