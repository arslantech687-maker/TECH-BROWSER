package com.example.browser

object JsFormatter {
    /**
     * Lightweight local JavaScript beautifier/formatter for inspecting minified snippets.
     */
    fun format(source: String): String {
        val input = source.trim()
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length + 128)
        var indent = 0
        var inSingle = false
        var inDouble = false
        var inTemplate = false
        var escaped = false

        fun appendIndent() {
            repeat(indent.coerceAtLeast(0)) { sb.append("  ") }
        }

        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (escaped) {
                sb.append(c)
                escaped = false
                i++
                continue
            }
            if ((inSingle || inDouble || inTemplate) && c == '\\') {
                sb.append(c)
                escaped = true
                i++
                continue
            }
            if (!inDouble && !inTemplate && c == '\'') {
                inSingle = !inSingle
                sb.append(c)
                i++
                continue
            }
            if (!inSingle && !inTemplate && c == '"') {
                inDouble = !inDouble
                sb.append(c)
                i++
                continue
            }
            if (!inSingle && !inDouble && c == '`') {
                inTemplate = !inTemplate
                sb.append(c)
                i++
                continue
            }
            if (inSingle || inDouble || inTemplate) {
                sb.append(c)
                i++
                continue
            }
            when (c) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    appendIndent()
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append('\n')
                    appendIndent()
                    sb.append('}')
                    if (i + 1 < input.length && input[i + 1] != ';' && input[i + 1] != ',' && input[i + 1] != ')') {
                        sb.append('\n')
                        appendIndent()
                    }
                }
                ';' -> {
                    sb.append(";\n")
                    appendIndent()
                }
                ',' -> {
                    sb.append(", ")
                }
                '\n', '\r' -> {
                    // collapse redundant newlines
                }
                else -> {
                    if (c.isWhitespace()) {
                        if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') {
                            sb.append(' ')
                        }
                    } else {
                        sb.append(c)
                    }
                }
            }
            i++
        }
        return sb.toString().lines().joinToString("\n") { it.trimEnd() }.trim()
    }
}
