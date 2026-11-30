package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object DomainErrorRule {
    private const val ENTRY = """DomainError\s*\.\s*\w+\s*\.\s*\w+"""
    private const val OTHER_CONDITION = """!?\b(?:is|in)\s+[\w.]+"""
    private val comparison = Regex("""(?:==|!=)\s*$ENTRY|\b$ENTRY\s*(?:==|!=)""")

    /** Condições de um ramo de `when`, até a seta: fora dele, o caso não antecede `->`. */
    private val whenCondition = Regex(
        """\b$ENTRY(?:\s*,\s*(?:$ENTRY|$OTHER_CONDITION))*\s*,?(?:\s*\bif\b[^\n]*?)?\s*->""",
    )

    /** Casos e atalhos que produzem um caso sem escrevê-lo. */
    private val production = Regex(
        """\b$ENTRY|\bDomainError\.\w+\s*::|\benum(?:Values|ValueOf|Entries)\s*<\s*DomainError|""" +
            """\btypealias\s+\w+(?=\s*=\s*(?:\w+\.)*DomainError\b)""",
    )
    private val spaces = Regex("""\s*(\.|::|<)\s*""")
    private val entryImport = Regex("""\bimport\s+[\w.]*\b(DomainError(?:\.[\w.*]+|\s+as\b))""")

    /**
     * Avalia o código de produção fora de `domain/`, o único que deve produzir um `DomainError`:
     *
     * - o caso só deve ser lido: condição de ramo de `when` ou operando de `==` e `!=`;
     * - o caso não deve ser importado;
     * - `DomainError` não deve ser renomeado por alias de import nem por `typealias`;
     * - os casos não devem ser listados (`enumValues`, `enumValueOf`, `enumEntries`) nem
     *   referenciados por `::`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filterNot { "domain" in ProductionSources.segmentsBelowRoot(it) }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)
            val imports =
                entryImport.findAll(code).map { violation(file, "import `${it.groupValues[1]}`") }
            val body = code.lineSequence()
                .filterNot { it.startsWith("import ") }
                .joinToString("\n")
                .replace(comparison, " ")
                .replace(whenCondition, " ")
            val produced = production.findAll(body)
                .map { violation(file, "`${it.value.replace(spaces, "$1")}`") }

            (imports + produced).distinct().toList()
        }
        .sorted()

    private fun violation(file: KoFileDeclaration, usage: String) =
        "${file.nameWithExtension}: só `domain/` deve produzir `DomainError`, sem $usage"
}
