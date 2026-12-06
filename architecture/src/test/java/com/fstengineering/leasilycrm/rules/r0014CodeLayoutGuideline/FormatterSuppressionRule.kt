package com.fstengineering.leasilycrm.rules.r0014CodeLayoutGuideline

import com.fstengineering.leasilycrm.sources.KotlinScanner

object FormatterSuppressionRule {
    // O ktlint também aceita estes nomes de inspeção da IDE como supressão de regra sua
    private val inspectionAliases = setOf("UnusedImport", "RemoveCurlyBracesFromTemplate")
    private val suppression = Regex(pattern = """(?<!\w)(?:Suppress|SuppressWarnings)`?\s*\(""")
    private val offTag = Regex(pattern = """@formatter:off""")
    private val backticked = Regex(pattern = """`[^`\n]*`""")

    /**
     * Avalia os fontes `.kt` em [files], um mapa <caminho → conteúdo>: nenhum deve
     * desligar o formatador, por anotação ou por comentário (entre crases, o comentário só
     * cita o marcador).
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia =
     * regra respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .filterKeys { it.endsWith(suffix = ".kt") }
        .flatMap { (path, text) -> fileViolations(path, text) }

    private fun fileViolations(path: String, text: String): List<String> {
        val scanner = KotlinScanner(text)

        return (annotations(text, scanner) + offTags(text, scanner))
            .sortedBy { it.line }
            .map { "$path:${it.line}: o código não deve suprimir o formatador (`${it.name}`)" }
    }

    private fun annotations(text: String, scanner: KotlinScanner): List<Suppression> {
        val code = blank(text, ranges = scanner.comments + scanner.literals)

        return suppression.findAll(input = code).toList().flatMap { match ->
            val arguments = match.range.last..closingParenthesis(code, opening = match.range.last)
            val line = lineOf(text, position = match.range.first)

            scanner.literals
                .filter { it.first in arguments }
                .map { text.substring(range = it).trim('"') }
                .filter { it.startsWith(prefix = "ktlint") || it in inspectionAliases }
                .map { Suppression(line, name = it) }
        }
    }

    private fun offTags(text: String, scanner: KotlinScanner) = scanner.comments.flatMap { range ->
        // O espaço no lugar do trecho entre crases mantém a posição de cada marcador
        val comment = text.substring(range)
            .replace(regex = backticked, transform = { " ".repeat(n = it.value.length) })

        offTag.findAll(input = comment)
            .map {
                val position = range.first + it.range.first

                Suppression(line = lineOf(text, position), name = it.value)
            }
            .toList()
    }

    private fun lineOf(text: String, position: Int) =
        1 + text.take(n = position).count { it == '\n' }

    private fun blank(text: String, ranges: List<IntRange>): String {
        // O trecho apagado vira espaço: posições e linhas continuam as de [text]
        val kept = StringBuilder(text)

        ranges.flatten()
            .filter { text[it] != '\n' }
            .forEach { kept.setCharAt(it, ' ') }

        return kept.toString()
    }

    private fun closingParenthesis(code: String, opening: Int): Int {
        var depth = 0

        for (index in opening until code.length) {
            if (code[index] == '(') depth++
            if (code[index] == ')') depth--

            if (depth == 0) return index
        }

        return code.lastIndex
    }

    private data class Suppression(val line: Int, val name: String)
}
