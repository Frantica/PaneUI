package io.github.frantica.paneui.catalog.gallery

import java.io.File

/** A parameter as the source declares it. */
internal class Param(val name: String, val type: String, val default: String?)

/** One public function: its KDoc paragraphs and its parameters. */
internal class Signature(val doc: List<String>, val params: List<Param>)

/**
 * Reads each component's KDoc and parameters from the library's source, so the website says what
 * the code says.
 */
internal class Api(sources: File) {
    private val files = sources.walk().filter { it.extension == "kt" }.map { it.readLines() }.toList()

    /** Every public overload of [call], such as "PaneSwitch" or "Modifier.panePlaceholder". */
    fun signatures(call: String): List<Signature> = files.flatMap { lines ->
        lines.indices.filter { lines[it].startsWith("public fun $call(") }.map { signature(lines, it) }
    }

    private fun signature(lines: List<String>, at: Int): Signature {
        // The KDoc ends right above the function and any annotations on it.
        var end = at - 1
        while (end >= 0 && lines[end].trimStart().startsWith("@")) end--
        val doc = mutableListOf<String>()
        if (end >= 0 && lines[end].trim() == "*/") {
            var start = end
            while (start > 0 && !lines[start].trim().startsWith("/**")) start--
            val text = lines.subList(start, end).joinToString("\n") {
                it.trim().removePrefix("/**").removePrefix("*").trim()
            }
            text.split(Regex("\n\\s*\n")).map { it.replace('\n', ' ').trim() }.filter { it.isNotEmpty() }.forEach { doc += it }
        }
        // The parameters run from the opening parenthesis to its partner.
        val source = lines.drop(at).joinToString("\n")
        val open = source.indexOf('(')
        var depth = 0
        var close = open
        for (i in open until source.length) {
            when (source[i]) {
                '(', '<', '{', '[' -> depth++
                ')', '>', '}', ']' -> if (source[i] != '>' || source[i - 1] != '-') depth--
            }
            if (depth == 0) { close = i; break }
        }
        val params = split(source.substring(open + 1, close)).mapNotNull { part ->
            val text = part.lines().filterNot { it.trim().startsWith("//") }.joinToString(" ").replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty()) return@mapNotNull null
            val colon = text.indexOf(':')
            val equals = topLevelEquals(text)
            Param(
                name = text.substring(0, colon).trim(),
                type = text.substring(colon + 1, if (equals < 0) text.length else equals).trim(),
                default = if (equals < 0) null else text.substring(equals + 1).trim(),
            )
        }
        return Signature(doc, params)
    }

    /** Splits on commas that aren't inside brackets. */
    private fun split(text: String): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        var from = 0
        text.forEachIndexed { i, c ->
            when (c) {
                '(', '<', '{', '[' -> depth++
                ')', '}', ']' -> depth--
                '>' -> if (i == 0 || text[i - 1] != '-') depth--
                ',' -> if (depth == 0) { parts += text.substring(from, i); from = i + 1 }
            }
        }
        parts += text.substring(from)
        return parts
    }

    private fun topLevelEquals(text: String): Int {
        var depth = 0
        text.forEachIndexed { i, c ->
            when (c) {
                '(', '<', '{', '[' -> depth++
                ')', '}', ']' -> depth--
                '>' -> if (text[i - 1] != '-') depth--
                '=' -> if (depth == 0 && text.getOrNull(i + 1) != '=' && text.getOrNull(i + 1) != '>' && text.getOrNull(i - 1) != '!') return i
            }
        }
        return -1
    }
}
