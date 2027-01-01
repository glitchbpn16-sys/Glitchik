package com.glitchik.app.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSearchEngineTest {

    private data class Item(val title: String, val artist: String, val album: String?)

    private val items = listOf(
        Item("Кино", "Виктор Цой", "Ночь"),
        Item("Night", " Viktor Tsoy ", "The Night"),
        Item("Песня без слов", "Инструментал", null),
        Item("Земфира", "Земфира", "Прогулка"),
        Item("Metallica", "Metallica", "Master of Puppets")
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
        assertEquals(2, hits.size)
        assertTrue(hits.any { it.item.artist == "Виктор Цой" })
        assertTrue(hits.any { it.item.artist == " Viktor Tsoy " })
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

    @Test
    fun translitMatchesCyrillicAndLatin() {
        val hits = TrackSearchEngine.search("zemfira", items, ::fields)
        assertTrue(hits.any { it.item.title == "Земфира" })
        assertTrue(TrackSearchEngine.search("земфира", items, ::fields).any { it.item.title == "Земфира" })
        assertTrue(TrackSearchEngine.search("tsoy", items, ::fields).any { it.item.artist == " Viktor Tsoy " })
    }

    @Test
    fun wordsNormalizeCaseAndTranslit() {
        // Транслит однозначный: к→k, поэтому «металлика» ищется как metallika.
        assertEquals(TrackSearchEngine.words("Земфира"), TrackSearchEngine.words("zemfira"))
        assertEquals(listOf("metallika"), TrackSearchEngine.words("металлика"))
        assertFalse(TrackSearchEngine.words("Земфира").isEmpty())
    }

    @Test
    fun typoMatchesTitle() {
        val hits = TrackSearchEngine.search("metalica", items, ::fields)
        assertTrue(hits.any { it.item.title == "Metallica" })
    }

    @Test
    fun unrelatedQueryReturnsNothing() {
        assertTrue(TrackSearchEngine.search("кино", listOf(Item("Metallica", "Metallica", null)), ::fields).isEmpty())
    }

    @Test
    fun exactMatchScoresHigherThanTypo() {
        val exact = TrackSearchEngine.search("metallica", items, ::fields).first().score
        val typo = TrackSearchEngine.search("metalica", items, ::fields).first().score
        assertTrue("точное совпадение должно быть выше: $exact vs $typo", exact > typo)
    }

    @Test
    fun shortTokensRequireExactMatch() {
        // Токены до 4 символов не прощают опечаток вовсе,
        // токены от 4 символов допускают одну опечатку: «киноа» найдёт «Кино».
        val single = listOf(Item("Кино", "Кино", null))
        assertTrue(TrackSearchEngine.search("киноа", single, ::fields).isNotEmpty())
        assertTrue(TrackSearchEngine.search("кио", single, ::fields).isEmpty())
    }
}
