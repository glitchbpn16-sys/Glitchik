package com.glitchik.app.core.search

import java.util.Locale

/**
 * Нормализованный результат локального поиска.
 *
 * score — относительный приоритет: точное совпадение названия выше,
 * чем совпадение по исполнителю или альбому.
 */
data class SearchHit<T>(val item: T, val score: Int)

/**
 * Локальный поиск по медиатеке без обращения к сети.
 *
 * Особенности:
 *  - регистр не важен (латиница и кириллица);
 *  - диакритика и пунктуация отбрасываются, поэтому «Ё» и «Е», «é» и «e»
 *    считаются одним и тем же символом;
 *  - запрос из нескольких слов требует появления всех слов в любом порядке;
 *  - пустой или короткий запрос не возвращает результатов.
 */
object TrackSearchEngine {

    /** Минимальная длина запроса, при которой поиск имеет смысл. */
    const val MIN_QUERY_LENGTH = 2

    private val separatorRegex = Regex("[^\\p{L}\\p{N}]+")
    private val combiningMarks = Regex("\\p{Mn}+")

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val lower = raw.lowercase(Locale.ROOT)
        val decomposed = java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD)
        val withoutMarks = decomposed.replace(combiningMarks, "")
        return withoutMarks.replace(separatorRegex, " ").trim()
    }

    private fun tokens(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotBlank() }

    /**
     * Ищет элементы, у которых хотя бы одно поле содержит все слова запроса.
     * fields — проекция объекта на проверяемые строки (название, исполнитель, альбом).
     */
    fun <T> search(
        rawQuery: String,
        items: List<T>,
        fields: (T) -> List<String>
    ): List<SearchHit<T>> {
        val query = normalize(rawQuery)
        val queryTokens = tokens(query)
        if (queryTokens.isEmpty() || query.length < MIN_QUERY_LENGTH) return emptyList()

        val hits = mutableListOf<SearchHit<T>>()
        for (item in items) {
            val fieldTokens = fields(item).map { normalize(it) }.filter { it.isNotBlank() }
            if (fieldTokens.isEmpty()) continue
            var score = 0
            var allMatched = true
            for (token in queryTokens) {
                val tokenScore = scoreToken(token, fieldTokens) ?: run {
                    allMatched = false
                    0
                }
                score += tokenScore
            }
            if (allMatched) hits += SearchHit(item, score)
        }
        return hits.sortedByDescending { it.score }
    }

    /** Возвращает вес совпадения слова или null, если слова нет ни в одном поле. */
    private fun scoreToken(token: String, fieldTokens: List<String>): Int? {
        var best: Int? = null
        for (field in fieldTokens) {
            val value = when {
                field == token -> 100
                field.startsWith("$token ") || field.startsWith(token) -> 60
                field.contains(token) -> 40
                else -> continue
            }
            if (value > (best ?: -1)) best = value
        }
        return best
    }

    /** Человекочитаемая причина, по которой поиск ничего не нашёл. */
    fun emptyHint(rawQuery: String): String {
        val query = normalize(rawQuery)
        return when {
            query.isEmpty() -> "Введи название трека, исполнителя или альбома."
            query.length < MIN_QUERY_LENGTH -> "Запрос слишком короткий — добавь ещё символ."
            else -> "По запросу «$query» в локальной медиатеке ничего нет."
        }
    }
}
