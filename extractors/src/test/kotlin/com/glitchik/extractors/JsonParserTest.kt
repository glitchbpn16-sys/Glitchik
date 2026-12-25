package com.glitchik.extractors

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class JsonParserTest {
    @Test
    fun parsesNestedDocument() {
        val root = JsonParser.parse(
            """{"data":[{"id":"abc","duration":164,"ok":true,"x":null,"score":1.5e3}]}"""
        ).asObjectOrNull()

        val first = root.arr("data").single() as JsonObjectValue
        assertEquals("abc", first.str("id"))
        assertEquals(164L, first.long("duration"))
        assertEquals(true, first.bool("ok"))
        assertNull(first.str("x"))
        assertEquals(1500.0, (first.entries["score"] as JsonNumberValue).value, 0.001)
    }

    @Test
    fun decodesEscapesAndSurrogatePairs() {
        val root = JsonParser.parse("""{"t":"a\nb \"q\" \\ A 😀"}""").asObjectOrNull()
        assertEquals("a\nb \"q\" \\ A 😀", root.str("t"))
    }

    @Test
    fun helpersTolerateMissingAndWrongTypes() {
        val root = JsonParser.parse("""{"n":42,"s":"text"}""").asObjectOrNull()
        assertNull(root.str("n"))
        assertNull(root.long("s"))
        assertEquals(emptyList<JsonValue>(), root.arr("missing"))
        assertNull(root.child("n"))
    }

    @Test
    fun rejectsMalformedJson() {
        assertThrows<IllegalArgumentException> { JsonParser.parse("""{"a":}""") }
        assertThrows<IllegalArgumentException> { JsonParser.parse("""[1,2""") }
        assertThrows<IllegalArgumentException> { JsonParser.parse("""{"a":1} trailing""") }
    }

    @Test
    fun parsesEmptyContainers() {
        val root = JsonParser.parse("""{"o":{},"a":[]}""").asObjectOrNull()
        assertTrue(root.child("o") != null)
        assertEquals(emptyList<JsonValue>(), root.arr("a"))
    }
}
