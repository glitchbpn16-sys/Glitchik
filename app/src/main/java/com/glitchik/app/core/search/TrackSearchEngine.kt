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
 *  - кириллица и латиница сравниваются через транслит: «Земфира» и «zemfira»
 *    находят друг друга;
 *  - короткие опечатки и недопечатанные слова прощаются (до 2 правок
 *    для слов длиной от 8 символов, до 1 — от 4, короче 4 — только точное);
 *  - запрос из нескольких слов требует появления всех слов в любом порядке;
 *  - пустой или короткий запрос не возвращает результатов.
 */
object TrackSearchEngine {

    /** Минимальная длина запроса, при которой поиск имеет смысл. */
    const val MIN_QUERY_LENGTH = 2

    private val separatorRegex = Regex("[^\\p{L}\\p{N}]+")
    private val combiningMarks = Regex("\\p{Mn}+")

    private val cyrillic = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e",
        'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m",
        'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
        'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sch",
        'ъ' to "", 'ы' to "i", 'ь' to "", 'э' to "e", 'ю' to "iu", 'я' to "ia"
    )

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val lower = raw.lowercase(Locale.ROOT)
        val decomposed = java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD)
        val withoutMarks = decomposed.replace(combiningMarks, "")
        return withoutMarks.replace(separatorRegex, " ").trim()
    }

    /** Нормализует строку и переводит кириллицу в латиницу для сравнения. */
    fun transliterate(raw: String): String {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return ""
        val latin = buildString {
            normalized.forEach { append(cyrillic[it] ?: it.toString()) }
        }
        return latin
            .replace("shch", "sch").replace("kh", "h").replace("ph", "f")
            .replace("x", "ks").replace('y', 'i').replace('j', 'i').replace('w', 'v')
    }

    fun words(text: String): List<String> =
        transliterate(text).split(' ').filter { it.isNotBlank() }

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
        if (query.length < MIN_QUERY_LENGTH) return emptyList()
        val queryTokens = tokens(transliterate(rawQuery))
        if (queryTokens.isEmpty()) return emptyList()

        val hits = mutableListOf<SearchHit<T>>()
        for (item in items) {
            val fieldValues = fields(item).map { transliterate(it) }.filter { it.isNotBlank() }
            if (fieldValues.isEmpty()) continue
            val fieldTokens = fieldValues.flatMap { tokens(it) }
            var score = 0
            var allMatched = true
            for (token in queryTokens) {
                val tokenScore = scoreToken(token, fieldValues, fieldTokens) ?: run {
                    allMatched = false
                    0
                }
                score += tokenScore
            }
            if (allMatched) hits += SearchHit(item, score)
        }
        return hits.sortedByDescending { it.score }
    }

    private fun tokens(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotBlank() }

    /** Возвращает вес совпадения слова или null, если слова нет ни в одном поле. */
    private fun scoreToken(token: String, fieldValues: List<String>, fieldTokens: List<String>): Int? {
        var best: Int? = null
        for (field in fieldValues) {
            val value = when {
                field == token -> 100
                field.startsWith("$token ") || field.startsWith(token) -> 60
                field.contains(token) -> 40
                else -> continue
            }
            if (value > (best ?: -1)) best = value
        }
        if (best != null) return best

        val allowed = when {
            token.length < 4 -> 0
            token.length < 8 -> 1
            else -> 2
        }
        if (allowed == 0) return null
        val distance = fieldTokens.minOfOrNull { prefixDistance(token, it) } ?: return null
        if (distance > allowed) return null
        return 20 - distance * 5
    }

    /**
     * Расстояние Дамерау-Левенштейна до ближайшего начала слова:
     * прощает опечатки и недопечатанные слова.
     */
    private fun prefixDistance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
            }
        }
        return d[a.length].min()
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
