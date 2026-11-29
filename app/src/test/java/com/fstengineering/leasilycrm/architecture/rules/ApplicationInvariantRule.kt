package com.fstengineering.leasilycrm.architecture.rules

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ApplicationInvariantRule {
    private val validation = Regex(
        """\b(?:DomainError|ValidationErrors|throw)\b|""" +
            """(?<![.\w])(?<!fun )(?:require|check)(?:NotNull)?(?=\s*[({<])|""" +
            """(?<![.\w])(?<!fun )error(?=\s*\()""",
    )

    /**
     * `application/` não deve citar `DomainError` nem `ValidationErrors`, nem usar `throw`,
     * `require`, `check` ou `error`: a invariante é validada pela factory do domínio.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) && isApplication(it) }
        .flatMap { file ->
            validation.findAll(TestSources.code(file))
                .map { it.value }
                .distinct()
                .map {
                    "${file.nameWithExtension}: `application/` deve delegar a validação ao " +
                        "domínio, sem `$it`"
                }
                .toList()
        }
        .sorted()

    private fun isApplication(file: KoFileDeclaration) =
        "application" in ProductionSources.segmentsBelowRoot(file)
}
