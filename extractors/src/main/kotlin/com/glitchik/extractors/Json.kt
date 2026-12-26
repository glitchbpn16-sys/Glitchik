package com.glitchik.extractors

/**
 * Minimal, dependency-free JSON model + parser for the extractor module.
 *
 * The extractors module is pure Kotlin/JVM so it can be unit tested without
 * Android. Android's built-in org.json is available in the app module, but
 * sharing one parser keeps provider parsing identical in tests and in the APK.
 */
sealed interface JsonValue

data class JsonObjectValue(val entries: Map<String, JsonValue>) : JsonValue

data class JsonArrayValue(val items: List<JsonValue>) : JsonValue

data class JsonStringValue(val value: String) : JsonValue

data class JsonNumberValue(val value: Double) : JsonValue

data class JsonBooleanValue(val value: Boolean) : JsonValue

object JsonNullValue : JsonValue

fun JsonValue?.asObjectOrNull(): JsonObjectValue? = this as? JsonObjectValue

fun JsonObjectValue?.str(name: String): String? =
    (this?.entries?.get(name) as? JsonStringValue)?.value

fun JsonObjectValue?.long(name: String): Long? =
    (this?.entries?.get(name) as? JsonNumberValue)?.value?.toLong()

fun JsonObjectValue?.bool(name: String): Boolean? =
    (this?.entries?.get(name) as? JsonBooleanValue)?.value

fun JsonObjectValue?.child(name: String): JsonObjectValue? =
    this?.entries?.get(name) as? JsonObjectValue

fun JsonObjectValue?.arr(name: String): List<JsonValue> =
    (this?.entries?.get(name) as? JsonArrayValue)?.items.orEmpty()

object JsonParser {
    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue()
        parser.skipWhitespace()
        require(parser.isAtEnd()) { "Trailing characters after JSON value." }
        return value
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun isAtEnd(): Boolean = index >= text.length

        fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) index++
        }

        fun parseValue(): JsonValue {
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON.")
            return when (val ch = text[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonStringValue(parseString())
                't' -> parseLiteral("true", JsonBooleanValue(true))
                'f' -> parseLiteral("false", JsonBooleanValue(false))
                'n' -> parseLiteral("null", JsonNullValue)
                else -> {
                    if (ch == '-' || ch.isDigit()) parseNumber()
                    else throw IllegalArgumentException("Unexpected JSON character: $ch")
                }
            }
        }

        private fun parseLiteral(word: String, value: JsonValue): JsonValue {
            require(text.regionMatches(index, word, 0, word.length)) { "Invalid JSON literal." }
            index += word.length
            return value
        }

        private fun parseObject(): JsonObjectValue {
            expect('{')
            val entries = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (!isAtEnd() && text[index] == '}') {
                index++
                return JsonObjectValue(entries)
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                entries[key] = parseValue()
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON object.")
                when (text[index]) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return JsonObjectValue(entries)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' in JSON object.")
                }
            }
        }

        private fun parseArray(): JsonArrayValue {
            expect('[')
            val items = mutableListOf<JsonValue>()
            skipWhitespace()
            if (!isAtEnd() && text[index] == ']') {
                index++
                return JsonArrayValue(items)
            }
            while (true) {
                items += parseValue()
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON array.")
                when (text[index]) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return JsonArrayValue(items)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' in JSON array.")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val builder = StringBuilder()
            while (index < text.length) {
                val ch = text[index++]
                when (ch) {
                    '"' -> return builder.toString()
                    '\\' -> {
                        if (index >= text.length) break
                        when (val esc = text[index++]) {
                            '"' -> builder.append('"')
                            '\\' -> builder.append('\\')
                            '/' -> builder.append('/')
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                require(index + 4 <= text.length) { "Truncated unicode escape." }
                                val code = text.substring(index, index + 4).toInt(16)
                                index += 4
                                // Appending UTF-16 code units preserves surrogate pairs.
                                builder.append(code.toChar())
                            }
                            else -> throw IllegalArgumentException("Unknown JSON escape: \\$esc")
                        }
                    }
                    else -> builder.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string.")
        }

        private fun parseNumber(): JsonNumberValue {
            val start = index
            if (!isAtEnd() && text[index] == '-') index++
            while (index < text.length && text[index].isDigit()) index++
            if (index < text.length && text[index] == '.') {
                index++
                while (index < text.length && text[index].isDigit()) index++
            }
            if (index < text.length && (text[index] == 'e' || text[index] == 'E')) {
                index++
                if (index < text.length && (text[index] == '+' || text[index] == '-')) index++
                while (index < text.length && text[index].isDigit()) index++
            }
            val raw = text.substring(start, index)
            return JsonNumberValue(raw.toDoubleOrNull() ?: throw IllegalArgumentException("Bad JSON number: $raw"))
        }

        private fun expect(ch: Char) {
            skipWhitespace()
            require(index < text.length && text[index] == ch) { "Expected '$ch' in JSON." }
            index++
        }
    }
}
