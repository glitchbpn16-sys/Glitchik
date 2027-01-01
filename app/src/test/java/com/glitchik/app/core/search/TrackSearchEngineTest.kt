package com.glitchik.app.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSearchEngineTest {

    private data class Item(val title: String, val artist: String, val album: String?)

    private val items = listOf(
        Item("Кино", "Виктор Цой", "Ночь"),
        Item("Night", " Viktor Tsoy ", "The Night"),
        Item("Песня без слов", "Инструментал", null)
    )

    private fun fields(item: Item) = listOf(item.title, item.artist, item.album.orEmpty())

    @Test
    fun cyrillicSearchIgnoresCase() {
        val hits = TrackSearchEngine.search("КИНО", items, ::fields)
        assertEquals(1, hits.size)
        assertEquals("Кино", hits.first().item.title)
    }

    @Test
    fun latinSearchIgnoresCase() {
        val hits = TrackSearchEngine.search("night", items, ::fields)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.any { it.item.album == "The Night" })
    }

    @Test
    fun searchByArtist() {
        val hits = TrackSearchEngine.search("Цой", items, ::fields)
        assertEquals(1, hits.size)
        assertEquals("Виктор Цой", hits.first().item.artist)
    }

    @Test
    fun multiWordQueryRequiresAllWords() {
        val hits = TrackSearchEngine.search("виктор цык", items, ::fields)
        assertTrue(hits.isEmpty())
    }

    @Test
    fun shortQueryReturnsNothing() {
        assertTrue(TrackSearchEngine.search("к", items, ::fields).isEmpty())
        assertTrue(TrackSearchEngine.search("", items, ::fields).isEmpty())
    }

    @Test
    fun normalizeStripsDiacriticsAndPunctuation() {
        assertEquals("песен без слов", TrackSearchEngine.normalize("Песен  без — слов!"))
        assertEquals("night", TrackSearchEngine.normalize("Night,"))
    }

    @Test
    fun emptyHintExplainsShortQuery() {
        assertTrue(TrackSearchEngine.emptyHint("к").contains("короткий", ignoreCase = true))
    }
}
