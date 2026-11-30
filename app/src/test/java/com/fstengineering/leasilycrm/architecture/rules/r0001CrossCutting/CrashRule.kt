package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object CrashRule {
    private const val NOT_NULL = "!!"
    private const val NULL_CHECKS = "(?:require|check)NotNull"
    private const val APIS = "$NULL_CHECKS|require|check|error|TODO"
    private val crash = Regex(
        """\bthrow\b|""" +
            // chamada, direta ou por `kotlin.`
            """(?:(?<![.\w])(?<!fun )|(?<=\bkotlin\.))""" +
            """(?:$NULL_CHECKS(?=\s*[({<])|(?:require|check)(?=\s*[({])|""" +
            """(?:error|TODO)(?=\s*\())|""" +
            // referência sem receptor ou de `kotlin`
            """(?:(?<=(?<![\w)\]}?>])::)|(?<=\bkotlin::))(?:$APIS)\b|""" +
            // import, que permitiria usar a API por um alias
            """(?<=\bimport kotlin\.)(?:$APIS)\b""",
    )

    /**
     * Avalia o código de todos os source sets, inclusive a expressão interpolada em um texto:
     *
     * - `!!` não deve ser usado em lugar nenhum;
     * - `throw`, `require`, `check`, `requireNotNull`, `checkNotNull`, `error` e `TODO` crasham o
     *   app e só devem ficar na camada `infra/`;
     * - fora dela, essas APIs também não devem ser importadas nem referenciadas.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { "/src/" in it.path }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)

            notNullViolations(file, code) + crashViolations(file, code)
        }
        .sorted()

    private fun notNullViolations(file: KoFileDeclaration, code: String) =
        listOf("${file.nameWithExtension}: o nulo deve ser tratado, sem `$NOT_NULL`")
            .filter { NOT_NULL in code }

    private fun crashViolations(file: KoFileDeclaration, code: String): List<String> {
        val layer = ProductionSources.layerOf(ProductionSources.segmentsBelowRoot(file))
        if (layer == "infra") return emptyList()

        return crash.findAll(code)
            .map { it.value }
            .distinct()
            .map { "${file.nameWithExtension}: só `infra/` deve lançar crash, sem `$it`" }
            .toList()
    }
}
