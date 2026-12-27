package io.github.guluevruslan.bybb.data.golden

/** Minimal JSON reader and writer for the golden files (objects, arrays, strings, integers, booleans and null). */
internal object Json {
    fun pretty(value: Any?): String {
        val out = StringBuilder()
        writePretty(out, value, 0)
        out.append('\n')
        return out.toString()
    }

    fun compact(value: Any?): String {
        val out = StringBuilder()
        writeCompact(out, value)
        return out.toString()
    }

    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        check(parser.atEnd()) { "Trailing text in JSON at ${parser.position}" }
        return value
    }

    private fun writePretty(out: StringBuilder, value: Any?, indent: Int) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(value)
            is Int, is Long -> out.append(value.toString())
            is String -> writeString(out, value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    out.append("{}")
                    return
                }
                out.append("{\n")
                val entries = value.entries.toList()
                entries.forEachIndexed { index, (key, item) ->
                    out.append("  ".repeat(indent + 1))
                    writeString(out, key.toString())
                    out.append(": ")
                    writePretty(out, item, indent + 1)
                    if (index != entries.lastIndex) out.append(',')
                    out.append('\n')
                }
                out.append("  ".repeat(indent)).append('}')
            }
            is List<*> -> {
                if (value.isEmpty()) {
                    out.append("[]")
                    return
                }
                out.append("[\n")
                value.forEachIndexed { index, item ->
                    out.append("  ".repeat(indent + 1))
                    writePretty(out, item, indent + 1)
                    if (index != value.lastIndex) out.append(',')
                    out.append('\n')
                }
                out.append("  ".repeat(indent)).append(']')
            }
            else -> error("Unsupported JSON value: ${value::class}")
        }
    }

    private fun writeCompact(out: StringBuilder, value: Any?) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(value)
            is Int, is Long -> out.append(value.toString())
            is String -> writeString(out, value)
            is Map<*, *> -> {
                out.append('{')
                var first = true
                for ((key, item) in value) {
                    if (!first) out.append(',')
                    first = false
                    writeString(out, key.toString())
                    out.append(':')
                    writeCompact(out, item)
                }
                out.append('}')
            }
            is List<*> -> {
                out.append('[')
                value.forEachIndexed { index, item ->
                    if (index > 0) out.append(',')
                    writeCompact(out, item)
                }
                out.append(']')
            }
            else -> error("Unsupported JSON value: ${value::class}")
        }
    }

    private fun writeString(out: StringBuilder, value: String) {
        out.append('"')
        for (c in value) {
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                else -> if (c < ' ') {
                    out.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                } else {
                    out.append(c)
                }
            }
        }
        out.append('"')
    }

    private class Parser(private val text: String) {
        var position = 0

        fun atEnd(): Boolean = position >= text.length

        fun skipWhitespace() {
            while (position < text.length && text[position].isWhitespace()) position++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            check(position < text.length) { "Unexpected end of JSON" }
            return when (val c = text[position]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> if (c == '-' || c in '0'..'9') parseNumber() else error("Unexpected '$c' at $position")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            position++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                position++
                return map
            }
            while (true) {
                skipWhitespace()
                check(peek() == '"') { "Expected key at $position" }
                val key = parseString()
                skipWhitespace()
                expect(':')
                map[key] = parseValue()
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    '}' -> return map
                    else -> error("Expected ',' or '}' at ${position - 1}")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            position++
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                position++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (next()) {
                    ',' -> continue
                    ']' -> return list
                    else -> error("Expected ',' or ']' at ${position - 1}")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (true) {
                val c = next()
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> {
                        when (val escaped = next()) {
                            '"' -> out.append('"')
                            '\\' -> out.append('\\')
                            '/' -> out.append('/')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                val hex = text.substring(position, position + 4)
                                position += 4
                                out.append(hex.toInt(16).toChar())
                            }
                            else -> error("Bad escape '$escaped' at $position")
                        }
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun parseNumber(): Long {
            val start = position
            if (peek() == '-') position++
            while (position < text.length && text[position] in '0'..'9') position++
            check(position > start) { "Bad number at $start" }
            check(position == text.length || text[position] !in ".eE") { "Only integers expected at $start" }
            return text.substring(start, position).toLong()
        }

        private fun parseLiteral(word: String, value: Any?): Any? {
            check(text.startsWith(word, position)) { "Expected $word at $position" }
            position += word.length
            return value
        }

        private fun peek(): Char? = if (position < text.length) text[position] else null

        private fun next(): Char {
            check(position < text.length) { "Unexpected end of JSON" }
            return text[position++]
        }

        private fun expect(c: Char) {
            check(next() == c) { "Expected '$c' at ${position - 1}" }
        }
    }
}
