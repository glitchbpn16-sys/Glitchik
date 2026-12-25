package com.glitchik.app.search

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SearchIntelligenceTest {
    private val rainBand = SearchableTrack(title = "Дождь", artist = "Три дня дождя")
    private val cryptonite = SearchableTrack(title = "Cryptonite", artist = "Crystal Lake")
    private val christmasTree = SearchableTrack(title = "Ёлка новогодняя", artist = "Хор")
    private val library = listOf(rainBand, cryptonite, christmasTree)

    // The four verification queries from the product requirements.

    @Test
    fun exactCyrillicQuery() {
        val results = SearchIntelligence.filterAndRank("три дня дождя", library)
        assertEquals(rainBand, results.firstOrNull())
        assertEquals(100f, SearchIntelligence.scoreTrack("три дня дождя", rainBand), 0.01f)
    }

    @Test
    fun typoQueryStillMatches() {
        val results = SearchIntelligence.filterAndRank("тпи дня дожля", library)
        assertTrue(results.contains(rainBand), "expected fuzzy match, got $results")
        assertTrue(SearchIntelligence.scoreTrack("тпи дня дожля", rainBand) > 0f)
    }

    @Test
    fun latinQuery() {
        val results = SearchIntelligence.filterAndRank("cryptonite", library)
        assertEquals(cryptonite, results.firstOrNull())
    }

    @Test
    fun wrongKeyboardLayoutQuery() {
        // Typed in EN layout while meaning RU ЙЦУКЕН.
        assertEquals("три дня дождя", SearchIntelligence.layoutEnToRu("nhb lyz lj;lz"))
        val results = SearchIntelligence.filterAndRank("nhb lyz lj;lz", library)
        assertEquals(rainBand, results.firstOrNull())
    }

    @Test
    fun reverseLayoutAndTransliteration() {
        assertEquals("nhb", SearchIntelligence.layoutRuToEn("три"))
        val results = SearchIntelligence.filterAndRank("tri dnya dozhdya", library)
        assertTrue(results.contains(rainBand), "transliterated query should match, got $results")
    }

    @Test
    fun yoNormalization() {
        val results = SearchIntelligence.filterAndRank("елка", library)
        assertEquals(christmasTree, results.firstOrNull())
    }

    @Test
    fun suggestionOfferedForLayoutMistakes() {
        val suggestion = SearchIntelligence.suggestion("nhb lyz lj;lz")
        assertNotNull(suggestion)
        assertEquals("три дня дождя", suggestion)
    }

    @Test
    fun exactMatchOutranksFuzzyMatch() {
        val fuzzyTwin = SearchableTrack(title = "Три дня дождя (cover)", artist = "Кавер")
        val ranked = SearchIntelligence.filterAndRank("три дня дождя", listOf(fuzzyTwin, rainBand))
        assertEquals(rainBand, ranked.first())
    }

    @Test
    fun damerauLevenshteinDistances() {
        val search = SearchIntelligence
        assertEquals(1, search.damerauLevenshtein("тпи", "три"))
        assertEquals(1, search.damerauLevenshtein("дожля", "дождя"))
        assertEquals(1, search.damerauLevenshtein("abc", "acb"))
        assertEquals(0, search.damerauLevenshtein("cryptonite", "cryptonite"))
        assertEquals(3, search.damerauLevenshtein("", "abc"))
        assertEquals(3, search.damerauLevenshtein("kitten", "sitting"))
    }

    @Test
    fun unrelatedQueryReturnsNothing() {
        val results = SearchIntelligence.filterAndRank("zzqqxx nonexistent", library)
        assertTrue(results.isEmpty())
    }

    @Test
    fun partialWordQueryMatches() {
        val results = SearchIntelligence.filterAndRank("crypto", library)
        assertEquals(cryptonite, results.firstOrNull())
    }
}
