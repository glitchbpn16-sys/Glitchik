package com.glitchik.app.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesMetadataOffsetsAndMultipleTimestamps() {
        val doc = LrcParser.parse(
            """
            [ti:Example]
            [ar:Artist]
            [offset:100]
            [00:01.20][00:02.5]Line one
            [00:04.000]Line two
            """.trimIndent()
        )
        assertEquals("Example", doc.title)
        assertEquals("Artist", doc.artist)
        assertEquals(1_300L, doc.lines[0].timeMs)
        assertEquals(2_600L, doc.lines[1].timeMs)
        assertEquals(4_100L, doc.lines[2].timeMs)
        assertEquals("Line one", doc.lines[0].text)
    }

    @Test
    fun findsCurrentLine() {
        val doc = LrcParser.parse("[00:01.00]A\n[00:02.00]B\n[00:03.00]C")
        assertEquals("B", doc.lineAt(2_500L)?.text)
        assertNull(doc.lineAt(500L))
        assertEquals("C", doc.lineAt(3_500L)?.text)
    }
}
