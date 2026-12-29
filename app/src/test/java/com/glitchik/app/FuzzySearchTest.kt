package com.glitchik.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchTest {
    private fun score(query: String, title: String) =
        FuzzySearch.score(FuzzySearch.words(query), FuzzySearch.words(title))

    @Test fun translit() = assertNotNull(score("zemfira", "Земфира"))
    @Test fun typo() = assertNotNull(score("metalica", "Metallica"))
    @Test fun unrelated() = assertNull(score("кино", "Metallica"))
    @Test fun emptyQuery() = assertNull(score("", "Metallica"))
    @Test fun emptyTargetWords() = assertNull(score("кино", "  "))
    @Test fun exactMatchIsTolerantAndCheap() {
        val value = score("Земфира — Прогулка", "Земфира · Прогулка")
        assertNotNull(value)
        assertTrue("точное совпадение должно быть дешёвым: $value", value!! <= 2)
    }
    @Test fun wordsNormalizeCaseAndTranslit() {
        assertEquals(FuzzySearch.words("Metallica"), FuzzySearch.words("металлика"))
        assertFalse(FuzzySearch.words("Земфира").isEmpty())
    }
    @Test fun shortTokensRequireExactMatch() {
        // Короткие токены не прощают опечаток — иначе «кино» найдёт слишком много.
        assertNull(score("киноа", "Кино"))
    }
}
