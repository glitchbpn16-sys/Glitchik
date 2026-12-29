package com.glitchik.app

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FuzzySearchTest {
    private fun score(query: String, title: String) =
        FuzzySearch.score(FuzzySearch.words(query), FuzzySearch.words(title))

    @Test fun translit() = assertNotNull(score("zemfira", "Земфира"))
    @Test fun typo() = assertNotNull(score("metalica", "Metallica"))
    @Test fun unrelated() = assertNull(score("кино", "Metallica"))
    @Test fun emptyQuery() = assertNull(score("", "Metallica"))
}
