package com.glitchik.app

import java.util.Locale

/** Поиск, терпимый к транслиту и опечаткам. */
object FuzzySearch {
    private val cyrillic = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e",
        'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m",
        'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
        'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sch",
        'ъ' to "", 'ы' to "i", 'ь' to "", 'э' to "e", 'ю' to "iu", 'я' to "ia"
    )

    fun words(text: String): List<String> {
        val latin = buildString {
            text.lowercase(Locale.ROOT).forEach { append(cyrillic[it] ?: it.toString()) }
        }
            .replace("shch", "sch").replace("kh", "h").replace("ph", "f")
            .replace("x", "ks").replace('y', 'i').replace('j', 'i').replace('w', 'v')
        return latin.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
    }

    /** null: не совпало. Чем меньше число, тем точнее совпадение. */
    fun score(query: List<String>, target: List<String>): Int? {
        if (query.isEmpty()) return null
        val joined = target.joinToString("")
        var total = 0
        for (token in query) {
            if (joined.contains(token)) continue
            val allowed = when {
                token.length < 4 -> 0
                token.length < 8 -> 1
                else -> 2
            }
            val best = target.minOfOrNull { prefixDistance(token, it) } ?: return null
            if (best > allowed) return null
            total += best
        }
        return total
    }

    // Дамерау-Левенштейн до ближайшего начала слова: работает и при недопечатанном запросе.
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
}


