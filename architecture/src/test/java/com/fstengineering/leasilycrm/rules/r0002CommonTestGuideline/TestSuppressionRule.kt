package com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.sources.ExecutableCode
import com.fstengineering.leasilycrm.sources.TestSources

object TestSuppressionRule {
    private const val NAMES = "Suppress|SuppressWarnings|SuppressLint|SdkSuppress|RequiresDevice|" +
        """Ignore|Disabled\w*|Enabled\w*"""
    private const val QUALIFIER = """(?:\w+\s*\.\s*)*"""

    private val annotation = Regex(pattern = """@(?:\w+\s*:\s*)?$QUALIFIER($NAMES)\b""")
    private val annotationList =
        Regex(pattern = """@(?:\w+\s*:\s*)?\[((?:[^\[\]]|\[[^\[\]]*])*)]""")
    private val listItem = Regex(pattern = """(?<![\w.])$QUALIFIER($NAMES)\b""")
    private val alias = Regex(pattern = """\bimport\s+$QUALIFIER($NAMES)\s+as\b""")
    private val typeAlias = Regex(pattern = """\btypealias\s+\w+\s*=\s*$QUALIFIER($NAMES)\b""")
    private val assumption = Regex(pattern = """\b(Assume|Assumptions)\b""")
    private val backtickedName = Regex(pattern = """`($NAMES|Assume|Assumptions)`""")

    /**
     * Avalia os fontes Kotlin de teste em [files], um mapa <caminho → conteúdo>: eles não devem
     * suprimir aviso nem desligar ou pular teste. Comentário e texto que citam a API não contam.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files
        .filterKeys { TestSources.isTestPath(path = it) }
        .flatMap { (path, text) -> fileViolations(path, text) }
        .sorted()

    private fun fileViolations(path: String, text: String): List<String> {
        // Entre crases o nome é o mesmo identificador, e o `ExecutableCode` o descartaria
        val unquoted = text.replace(regex = backtickedName, transform = { it.groupValues[1] })
        val code = ExecutableCode.of(text = unquoted)
        val inLists = annotationList.findAll(input = code)
            .flatMap { listItem.findAll(input = it.groupValues[1]) }
        val annotated = annotation.findAll(input = code) + inLists + alias.findAll(input = code) +
            typeAlias.findAll(input = code)
        val assumed = assumption.findAll(input = code)

        return annotated.names().map { "$path: o teste não deve usar `$it`" } +
            assumed.names().map {
                "$path: o teste não deve pular por suposição do JUnit (`$it`)"
            }
    }

    private fun Sequence<MatchResult>.names() = map { it.groupValues[1] }.distinct().toList()
}
