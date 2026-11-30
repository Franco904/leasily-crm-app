package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ModifierRule {
    private val head = Regex("""\b[Mm]odifier\b""")
    private val call = Regex("""\G\s*\??\.\s*\w+""")
    private val blank = Regex("""\G[ \t]*""")
    private val argument = Regex("""(?<!\bval )(?<!\bvar )\bmodifier\s*=(?!=)""")

    /**
     * Avalia o uso de `Modifier` na produção:
     *
     * - o encadeamento com mais de uma chamada deve pôr cada uma na sua linha;
     * - o encadeamento multilinha não deve terminar com vírgula;
     * - na chamada, `modifier` deve ser o último argumento.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { chainViolations(it) + argumentViolations(it) }
        .sorted()

    private fun chainViolations(file: KoFileDeclaration): List<String> {
        val code = withLines(file)

        return head.findAll(code).flatMap { start ->
            val dots = mutableListOf<Int>()
            var end = start.range.last + 1
            while (true) {
                val next = call.matchAt(code, end) ?: break
                dots += code.indexOf('.', end)
                end = skipBlocks(code, next.range.last + 1)
            }
            if (dots.isEmpty()) return@flatMap emptyList()

            val isMultiline = '\n' in code.substring(start.range.first, dots.last())
            val sharesLine = dots.any {
                code.lastIndexOf('\n', it).let { line ->
                    code.substring(line + 1, it).isNotBlank()
                }
            }
            val after = end + (blank.matchAt(code, end)?.value?.length ?: 0)

            listOfNotNull(
                ("${at(file, code, dots.first())}: cada chamada do encadeamento de `Modifier` " +
                    "deve ficar na sua linha")
                    .takeIf { dots.size > 1 && sharesLine },
                ("${at(file, code, end - 1)}: o encadeamento multilinha de `Modifier` não deve " +
                    "terminar com vírgula")
                    .takeIf { isMultiline && code.getOrNull(after) == ',' },
            )
        }.toList()
    }

    /** Fim da chamada: pula os argumentos e a lambda que a seguem. */
    private fun skipBlocks(code: String, from: Int): Int {
        var end = from
        while (true) {
            val open = end + (blank.matchAt(code, end)?.value?.length ?: 0)
            if (code.getOrNull(open) != '(' && code.getOrNull(open) != '{') return end
            end = closing(code, open) + 1
        }
    }

    private fun closing(code: String, open: Int): Int {
        var depth = 0
        for (index in open..code.lastIndex) {
            if (code[index] in "([{") depth++
            if (code[index] in ")]}" && --depth == 0) return index
        }
        return code.lastIndex
    }

    private fun argumentViolations(file: KoFileDeclaration): List<String> {
        val code = withLines(file)

        return argument.findAll(code)
            .filter { isInsideCall(code, it.range.first) }
            .filter { hasNextArgument(code, it.range.last + 1) }
            .map { "${at(file, code, it.range.first)}: `modifier` deve ser o último argumento da chamada" }
            .toList()
    }

    private fun isInsideCall(code: String, position: Int): Boolean {
        var depth = 0
        for (index in position - 1 downTo 0) {
            if (code[index] in ")]}") depth++
            if (code[index] in "([{" && depth-- == 0) return code[index] == '('
        }
        return false
    }

    private fun hasNextArgument(code: String, from: Int): Boolean {
        var depth = 0
        for (index in from..code.lastIndex) {
            val char = code[index]
            when {
                char in "([{" -> depth++
                char in ")]}" && depth == 0 -> return false
                char in ")]}" -> depth--
                char == ',' && depth == 0 -> {
                    val rest = code.substring(index + 1).trimStart()
                    return !rest.startsWith(")")
                }
            }
        }
        return false
    }

    /** Código sem comentários nem literais, com as quebras de linha que eles ocupavam. */
    private fun withLines(file: KoFileDeclaration) = TestSources.codeKeepingLines(file.text)

    private fun at(file: KoFileDeclaration, code: String, position: Int) =
        "${file.nameWithExtension}:${code.take(position).count { it == '\n' } + 1}"
}
