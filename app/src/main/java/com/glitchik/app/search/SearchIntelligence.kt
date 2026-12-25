package com.glitchik.app.search

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/** One searchable catalog entry (local file, favorite or history row). */
data class SearchableTrack(
    val title: String,
    val artist: String,
    val album: String? = null
)

/**
 * Forgiving local search.
 *
 * Normalizes case/ё/punctuation, understands a query typed in the wrong
 * keyboard layout (EN chars read as RU ЙЦУКЕН and back), transliteration in
 * both directions (RU→LAT and LAT→RU, including digraph variants such as
 * kh/h and sch/shch), partial words and small typos via an
 * optimal-string-alignment (Damerau–Levenshtein) distance, so adjacent
 * letter transpositions like "тпи" → "три" still match.
 *
 * Pure Kotlin: no Android types, fully unit-testable on the JVM.
 */
object SearchIntelligence {

    // EN keyboard row -> RU (ЙЦУКЕН) row, position by position.
    private const val EN_KEYS = "qwertyuiop[]asdfghjkl;'zxcvbnm,./`"
    private const val RU_KEYS = "йцукенгшщзхъфывапролджэячсмитьбю.ё"

    private val enToRuLayout: Map<Char, Char> = buildLayoutMap(EN_KEYS, RU_KEYS)
    private val ruToEnLayout: Map<Char, Char> = buildLayoutMap(RU_KEYS, EN_KEYS)

    private val ruToLat: Map<Char, String> = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e",
        'ё' to "yo", 'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k",
        'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r",
        'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "ts",
        'ч' to "ch", 'ш' to "sh", 'щ' to "sch", 'ъ' to "", 'ы' to "y", 'ь' to "",
        'э' to "e", 'ю' to "yu", 'я' to "ya"
    )

    // Longest-first so greedy matching prefers digraphs over single letters.
    private val latDigraphs: List<Pair<String, Char>> = listOf(
        "shch" to 'щ', "sch" to 'щ',
        "zh" to 'ж', "kh" to 'х', "ts" to 'ц', "ch" to 'ч', "sh" to 'ш',
        "yu" to 'ю', "ya" to 'я', "yo" to 'ё'
    )

    private val latToRuSingle: Map<Char, String> = mapOf(
        'a' to "а", 'b' to "б", 'c' to "к", 'd' to "д", 'e' to "е", 'f' to "ф",
        'g' to "г", 'h' to "х", 'i' to "и", 'j' to "й", 'k' to "к", 'l' to "л",
        'm' to "м", 'n' to "н", 'o' to "о", 'p' to "п", 'q' to "к", 'r' to "р",
        's' to "с", 't' to "т", 'u' to "у", 'v' to "в", 'w' to "в", 'x' to "кс",
        'y' to "ы", 'z' to "з"
    )

    private fun buildLayoutMap(from: String, to: String): Map<Char, Char> =
        from.zip(to).toMap()

    /** Lowercases, maps ё→е and replaces every non-letter/digit with a space. */
    fun normalize(text: String): String {
        val lower = text.lowercase(Locale.ROOT).replace('ё', 'е')
        val builder = StringBuilder(lower.length)
        for (ch in lower) {
            builder.append(if (ch.isLetterOrDigit()) ch else ' ')
        }
        return builder.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun tokenize(text: String): List<String> =
        normalize(text).split(' ').filter { it.isNotEmpty() }

    /** Converts text typed in the EN layout but meant in RU (and vice versa below). */
    fun layoutEnToRu(text: String): String = convertLayout(text, enToRuLayout)

    fun layoutRuToEn(text: String): String = convertLayout(text, ruToEnLayout)

    private fun convertLayout(text: String, map: Map<Char, Char>): String {
        val lower = text.lowercase(Locale.ROOT)
        return lower.map { ch -> map[ch] ?: ch }.joinToString("")
    }

    fun translitRuToLat(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        val builder = StringBuilder(lower.length * 2)
        for (ch in lower) {
            val mapped = ruToLat[ch]
            if (mapped != null) builder.append(mapped) else builder.append(ch)
        }
        return builder.toString()
    }

    fun translitLatToRu(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        val builder = StringBuilder(lower.length)
        var index = 0
        while (index < lower.length) {
            val digraph = latDigraphs.firstOrNull { (latin, _) ->
                lower.regionMatches(index, latin, 0, latin.length)
            }
            if (digraph != null) {
                builder.append(digraph.second)
                index += digraph.first.length
                continue
            }
            val ch = lower[index]
            val mapped = latToRuSingle[ch]
            if (mapped != null) {
                builder.append(mapped)
            } else {
                builder.append(ch)
            }
            index++
        }
        return builder.toString()
    }

    /**
     * Collapses common transliteration style differences (kh/h, sch/shch,
     * yu/iu, ya/ia, j/y) to one canonical form. Applied to both query and
     * document latin tokens so either spelling matches.
     */
    fun canonicalLatin(token: String): String {
        if (token.any { it in 'а'..'я' }) return token
        return token
            .replace("shch", "sch")
            .replace("kh", "h")
            .replace("iu", "yu")
            .replace("ia", "ya")
            .replace('j', 'y')
    }

    /**
     * All interpretations of a raw query worth trying, best original first.
     * Every variant is normalized; duplicates are removed.
     */
    fun queryVariants(rawQuery: String): List<String> {
        val normalized = normalize(rawQuery)
        if (normalized.isEmpty()) return emptyList()
        val variants = LinkedHashSet<String>()
        variants += normalized
        val hasLatin = normalized.any { it in 'a'..'z' }
        val hasCyrillic = normalized.any { it in 'а'..'я' }
        // Convert from the RAW query: normalize() erases punctuation such as
        // ';', but ';' is exactly the key that means 'ж' in the EN layout,
        // so converting after normalization would lose it ("lj;lz" -> "додя").
        if (hasLatin) {
            variants += normalize(layoutEnToRu(rawQuery))
            variants += normalize(translitLatToRu(rawQuery))
        }
        if (hasCyrillic) {
            variants += normalize(layoutRuToEn(rawQuery))
            variants += normalize(translitRuToLat(rawQuery))
        }
        return variants.toList()
    }

    /** First alternative interpretation different from the typed query, for "did you mean" UI. */
    fun suggestion(rawQuery: String): String? {
        val normalized = normalize(rawQuery)
        return queryVariants(rawQuery).firstOrNull { it != normalized && it.isNotBlank() }
    }

    /** 0 means "no match". Higher is better; an exact full match scores 100. */
    fun scoreTrack(rawQuery: String, track: SearchableTrack): Float {
        val variants = queryVariants(rawQuery)
        if (variants.isEmpty()) return 0f
        val docTokens = documentTokens(track)
        if (docTokens.isEmpty()) return 0f

        var best = 0f
        for (variant in variants) {
            val queryTokens = tokenize(variant).map(::canonicalLatin)
            if (queryTokens.isEmpty()) continue
            var sum = 0f
            var allMatched = true
            for (queryToken in queryTokens) {
                val tokenBest = docTokens.maxOfOrNull { tokenScore(queryToken, it) } ?: 0f
                if (tokenBest <= 0f) allMatched = false
                sum += tokenBest
            }
            val score = (sum / queryTokens.size) * if (allMatched) 1f else 0.45f
            if (score > best) best = score
        }
        return best
    }

    fun filterAndRank(rawQuery: String, tracks: List<SearchableTrack>): List<SearchableTrack> {
        if (normalize(rawQuery).isEmpty()) return tracks
        val variants = queryVariants(rawQuery)
        return tracks
            .map { track -> track to scoreTrack(rawQuery, track) }
            .filter { (_, score) -> score > 0f }
            .sortedWith(
                compareByDescending<Pair<SearchableTrack, Float>> { it.second }
                    .thenBy { fieldCloseness(variants, it.first) }
            )
            .map { (track, _) -> track }
    }

    /**
     * Tie-breaker for equal scores: 0 when some field equals a query variant
     * exactly, otherwise the smallest normalized length difference. This makes
     * an exact artist match ("Три дня дождя") outrank a longer title that
     * merely contains the query ("Три дня дождя (cover)"), also at score 100.
     */
    private fun fieldCloseness(variants: List<String>, track: SearchableTrack): Int {
        val fields = listOfNotNull(track.title, track.artist, track.album).map { normalize(it) }
        var best = Int.MAX_VALUE
        for (variant in variants) {
            for (field in fields) {
                if (field == variant) return 0
                val diff = abs(field.length - variant.length)
                if (diff < best) best = diff
            }
        }
        return best
    }

    private fun documentTokens(track: SearchableTrack): Set<String> {
        val raw = listOfNotNull(track.title, track.artist, track.album).joinToString(" ")
        val tokens = LinkedHashSet<String>()
        for (token in tokenize(raw)) {
            tokens += token
            tokens += canonicalLatin(token)
            if (token.any { it in 'а'..'я' }) {
                tokens += canonicalLatin(translitRuToLat(token))
            }
            if (token.any { it in 'a'..'z' }) {
                tokens += translitLatToRu(token)
            }
        }
        return tokens
    }

    private fun tokenScore(queryToken: String, docToken: String): Float {
        if (queryToken == docToken) return 100f
        if (queryToken.length >= 2 && docToken.startsWith(queryToken)) return 78f
        if (queryToken.length >= 3 && docToken.contains(queryToken)) return 66f
        val maxLength = maxOf(queryToken.length, docToken.length)
        val allowed = allowedDistance(maxLength)
        if (allowed > 0 && abs(queryToken.length - docToken.length) <= allowed) {
            val distance = damerauLevenshtein(queryToken, docToken)
            if (distance in 1..allowed) return if (distance == 1) 52f else 34f
        }
        return 0f
    }

    private fun allowedDistance(maxLength: Int): Int = when {
        maxLength <= 2 -> 0
        maxLength <= 6 -> 1
        else -> 2
    }

    /**
     * True Damerau–Levenshtein distance (adjacent transposition costs 1),
     * so "тпи"→"три" is 1, not 2.
     */
    fun damerauLevenshtein(a: String, b: String): Int {
        val n = a.length
        val m = b.length
        if (n == 0) return m
        if (m == 0) return n
        if (a == b) return 0

        val maxDistance = n + m
        val d = Array(n + 2) { IntArray(m + 2) }
        d[0][0] = maxDistance
        for (i in 0..n) {
            d[i + 1][0] = maxDistance
            d[i + 1][1] = i
        }
        for (j in 0..m) {
            d[0][j + 1] = maxDistance
            d[1][j + 1] = j
        }
        val lastRowForChar = HashMap<Char, Int>()
        for (i in 1..n) {
            var lastCol = 0
            for (j in 1..m) {
                val i1 = lastRowForChar[b[j - 1]] ?: 0
                val j1 = lastCol
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                if (cost == 0) lastCol = j
                val substitution = d[i][j] + cost
                val insertion = d[i + 1][j] + 1
                val deletion = d[i][j + 1] + 1
                val transposition = d[i1][j1] + (i - i1 - 1) + 1 + (j - j1 - 1)
                d[i + 1][j + 1] = minOf(minOf(substitution, insertion), minOf(deletion, transposition))
            }
            lastRowForChar[a[i - 1]] = i
        }
        return d[n + 1][m + 1]
    }
}
